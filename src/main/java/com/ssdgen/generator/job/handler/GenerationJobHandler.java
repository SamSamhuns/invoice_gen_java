package com.ssdgen.generator.job.handler;

import com.ssdgen.generator.job.JobManager;
import com.ssdgen.generator.job.entity.Job;

import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generates {@code qty} documents of one type in the workspace folder. The three handlers had the same loop. This
 * class has that loop one time.
 * <ul>
 * <li>When one document fails, the job continues with the next document (STAB-3).</li>
 * <li>The job always ends DONE or FAILED, with a summary in the job message. This is also true when an
 * {@link Error} occurs. A job that stays active prevents all new jobs of its owner.</li>
 * <li>File names are {@code <type>[_<layout>]_<number>.<extension>}. The numbers continue after the highest number
 * of the same type in the folder, so a job does not overwrite the files of an earlier job (WEB-1).</li>
 * </ul>
 */
public abstract class GenerationJobHandler implements JobHandler {

    private static final Logger LOGGER = Logger.getLogger(GenerationJobHandler.class.getName());

    private static final String PARAM_QTY = "qty";

    /**
     * The job stops after this number of failed documents in sequence. Then all documents fail, for example because
     * a font file is missing, and it is not necessary to try the remaining documents.
     */
    static final int MAX_CONSECUTIVE_FAILURES = 10;

    /** The summary of a failed job gives the cause of this number of failed documents. */
    static final int LISTED_FAILURES = 5;

    @Inject
    JobManager manager;

    protected Long jobId;
    protected String root;
    protected Map<String, String> params;

    /** The job type of this handler, for example "invoice.generate". */
    protected abstract String jobType();

    /** The first part of the file names, for example "invoice". */
    protected abstract String documentType();

    /** The plural name in the summary, for example "invoices". */
    protected abstract String documentsLabel();

    /** Runs one time before the first document, for example to select the layouts. */
    protected void prepare() {
    }

    /** The file name of document {@code number} without the extension. It starts with the document type and "_". */
    protected abstract String stem(int number);

    /** Writes one document to {@code dir}, in files with the name {@code <stem>.<extension>}. */
    protected abstract void generate(Path dir, String stem, int number) throws Exception;

    @Override
    public boolean canHandle(Job job) {
        return jobType().equals(job.type);
    }

    @Override
    public void setJobId(Long jobId) {
        this.jobId = jobId;
    }

    @Override
    public void setJobRoot(String root) {
        this.root = root;
    }

    @Override
    public void setJobParams(Map<String, String> params) {
        this.params = params;
    }

    @Override
    @ActivateRequestContext // runs on a job thread, after the submitting request has ended
    public void run() {
        Report report = new Report(documentsLabel());
        try {
            manager.start(jobId);
            generateAll(report);
        } catch (Throwable t) {
            // An Error (for example OutOfMemoryError), or a failure that is not in one document (for example in the
            // database). Keep the cause, so that the job ends FAILED and not DONE.
            LOGGER.log(Level.SEVERE, "Job " + jobId + " stopped", t);
            report.stop("Stopped by an internal error: " + describe(t) + ".");
        } finally {
            finish(report);
        }
    }

    private void generateAll(Report report) throws Exception {
        int qty = Integer.parseInt(params.get(PARAM_QTY)); // WorkspaceResource makes sure that it is valid
        report.requested = qty;
        prepare();
        Path dir = Paths.get(root);
        int number = nextNumber(dir);
        for (int k = 0; k < qty; k++, number++) {
            String stem = stem(number);
            try {
                generate(dir, stem, number);
                report.generated(number);
            } catch (Exception e) {
                // One document can fail alone, for example when a resource file is missing. Count the failure and
                // continue with the next document.
                LOGGER.log(Level.WARNING, "Job " + jobId + ": document " + stem + " failed", e);
                report.failed(number, e);
                if (report.consecutiveFailures == MAX_CONSECUTIVE_FAILURES) {
                    report.stop("Stopped after " + MAX_CONSECUTIVE_FAILURES + " consecutive failures.");
                    return;
                }
            }
            manager.progress(jobId, ((k + 1) * 100L) / qty);
        }
    }

    private void finish(Report report) {
        String summary = report.summary();
        LOGGER.log(Level.INFO, "Job " + jobId + ": " + summary);
        try {
            if (report.succeeded()) {
                manager.complete(jobId, summary);
            } else {
                manager.fail(jobId, summary);
            }
        } catch (Throwable t) {
            // The executor discards an exception from run(), so log it here. JobRecovery marks the job FAILED at
            // the next start.
            LOGGER.log(Level.SEVERE, "Unable to record the end of job " + jobId, t);
        }
    }

    /** The number after the highest number of a file of this document type in the folder, or 1. */
    private int nextNumber(Path dir) throws IOException {
        // names from earlier versions count too, for example invoice_Nature&Decouvertes_4.pdf
        Pattern pattern = Pattern.compile("^" + Pattern.quote(documentType()) + "_(?:.*_)?(\\d+)\\.[^.]+$");
        int max = 0;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir)) {
            for (Path file : files) {
                Matcher matcher = pattern.matcher(file.getFileName().toString());
                if (matcher.matches()) {
                    max = Math.max(max, Integer.parseInt(matcher.group(1)));
                }
            }
        }
        return max + 1;
    }

    private static String describe(Throwable t) {
        return t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + t.getMessage());
    }

    /** Counts the documents of one job and writes the summary of the job. */
    static class Report {
        final String documents;
        final List<String> failures = new ArrayList<>();
        int requested;
        int generated;
        int failed;
        int consecutiveFailures;
        int firstNumber;
        int lastNumber;
        String stopReason;

        Report(String documents) {
            this.documents = documents;
        }

        void generated(int number) {
            generated++;
            consecutiveFailures = 0;
            track(number);
        }

        void failed(int number, Exception cause) {
            failed++;
            consecutiveFailures++;
            track(number);
            if (failures.size() < LISTED_FAILURES) {
                failures.add("#" + number + " " + describe(cause));
            }
        }

        /** Keeps the first reason only. A job with a reason ends FAILED. */
        void stop(String reason) {
            if (stopReason == null) {
                stopReason = reason;
            }
        }

        /** The job ends DONE if it ran to the end and generated one or more documents. */
        boolean succeeded() {
            return stopReason == null && generated > 0;
        }

        /** For example "Generated 57 of 60 invoices (numbers 1 to 60). 3 failed: #7 ...; #19 ...; #33 ...". */
        String summary() {
            StringBuilder summary = new StringBuilder();
            if (stopReason != null) {
                summary.append(stopReason).append(' ');
            }
            summary.append("Generated ").append(generated).append(" of ").append(requested).append(' ')
                    .append(documents);
            if (firstNumber > 0) {
                summary.append(" (numbers ").append(firstNumber).append(" to ").append(lastNumber).append(')');
            }
            summary.append('.');
            if (failed > 0) {
                summary.append(' ').append(failed).append(" failed: ").append(String.join("; ", failures));
                if (failed > failures.size()) {
                    summary.append("; and ").append(failed - failures.size()).append(" more");
                }
                summary.append('.');
            }
            return summary.toString();
        }

        private void track(int number) {
            if (firstNumber == 0) {
                firstNumber = number;
            }
            lastNumber = number;
        }
    }
}
