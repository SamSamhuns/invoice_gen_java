package com.ssdgen.generator.job.handler;

import com.ssdgen.generator.documents.PageImage.Renderer;
import com.ssdgen.generator.job.DocumentPool;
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
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutorCompletionService;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generates {@code qty} documents of one type in the workspace folder. The three handlers had the same loop. This
 * class has that loop one time.
 * <ul>
 * <li>The threads of the {@link DocumentPool} generate the documents at the same time (PERF-2). The job thread starts
 * the documents, counts the documents that end and records the progress.</li>
 * <li>When one document fails, the job continues with the next document (STAB-3). The files of the failed document
 * are deleted, thus the folder has only complete documents (STAB-6).</li>
 * <li>The job always ends DONE or FAILED, with a summary in the job message. This is also true when an
 * {@link Error} occurs. A job that stays active prevents all new jobs of its owner.</li>
 * <li>File names are {@code <type>[_<layout>]_<number>.<extension>}. The numbers continue after the highest number
 * of the same type in the folder, so a job does not overwrite the files of an earlier job (WEB-1). The job starts the
 * documents in the sequence of their numbers, but they can end in a different sequence.</li>
 * </ul>
 */
public abstract class GenerationJobHandler implements JobHandler {

    private static final Logger LOGGER = Logger.getLogger(GenerationJobHandler.class.getName());

    private static final String PARAM_QTY = "qty";
    private static final String PARAM_RENDERER = "renderer";

    /**
     * The job stops when this number of documents fail one after the other, in the sequence in which they end. Then
     * all documents fail, for example because a font file is missing, and it is not necessary to try the remaining
     * documents. The documents that are in progress at that time end, and the summary counts them.
     */
    static final int MAX_CONSECUTIVE_FAILURES = 10;

    /** The summary of a failed job gives the cause of this number of failed documents. */
    static final int LISTED_FAILURES = 5;

    @Inject
    JobManager manager;

    @Inject
    DocumentPool pool;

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

    /**
     * Writes one document to {@code dir}, in files with the name {@code <stem>.<extension>}. Threads of the pool call
     * this method at the same time for different documents.
     */
    protected abstract void generate(Path dir, String stem, int number) throws Exception;

    /** The renderer of the page images, from the job parameter. WorkspaceResource makes sure that it is valid. */
    protected Renderer renderer() {
        return Renderer.valueOf(params.get(PARAM_RENDERER).toUpperCase(Locale.ROOT));
    }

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
            // A failure of the job thread, not of one document (for example in the database). Keep the cause, so
            // that the job ends FAILED and not DONE.
            LOGGER.log(Level.SEVERE, "Job " + jobId + " stopped", t);
            report.stop("Stopped by an internal error: " + describe(t) + ".");
        } finally {
            finish(report);
        }
    }

    private void generateAll(Report report) throws Exception {
        report.requested = Integer.parseInt(params.get(PARAM_QTY)); // WorkspaceResource makes sure that it is valid
        prepare();
        Path dir = Paths.get(root);
        report.firstNumber = nextNumber(dir);
        CompletionService<Outcome> documents = new ExecutorCompletionService<>(pool);
        int running = startDocuments(documents, dir, report, 0);
        while (running > 0) {
            record(report, documents.take().get());
            running = startDocuments(documents, dir, report, running - 1);
            manager.progress(jobId, (report.ended() * 100L) / report.requested);
        }
    }

    /**
     * Starts the next documents until the job has one document in progress for each thread of the pool, and returns
     * the number of documents in progress. Thus, the pool generates the documents of all jobs in turn.
     */
    private int startDocuments(CompletionService<Outcome> documents, Path dir, Report report, int running) {
        while (running < pool.size() && report.started < report.requested && !report.stopped()) {
            int number = report.firstNumber + report.started++;
            documents.submit(() -> generateDocument(dir, number));
            running++;
        }
        return running;
    }

    /** Generates one document on a thread of the pool. When it fails, it deletes the files of the document. */
    private Outcome generateDocument(Path dir, int number) {
        String stem = stem(number);
        try {
            generate(dir, stem, number);
            return new Outcome(number, stem, null);
        } catch (Throwable t) {
            try {
                deleteFiles(dir, stem);
            } catch (IOException e) {
                t.addSuppressed(e);
            }
            return new Outcome(number, stem, t);
        }
    }

    /** Counts a document that ended. A failed document stops the job when it has an {@link Error}. */
    private void record(Report report, Outcome outcome) {
        if (outcome.failure() == null) {
            report.generated();
            return;
        }
        report.failed(outcome.number(), outcome.failure());
        if (outcome.failure() instanceof Error) {
            // For example OutOfMemoryError: the next documents can fail in the same way, and the job ends FAILED
            LOGGER.log(Level.SEVERE, "Job " + jobId + " stopped: document " + outcome.stem() + " failed",
                    outcome.failure());
            report.stop("Stopped by an internal error: " + describe(outcome.failure()) + ".");
            return;
        }
        // One document can fail alone, for example when a resource file is missing. The job continues.
        LOGGER.log(Level.WARNING, "Job " + jobId + ": document " + outcome.stem() + " failed", outcome.failure());
        if (report.consecutiveFailures == MAX_CONSECUTIVE_FAILURES) {
            report.stop("Stopped after " + MAX_CONSECUTIVE_FAILURES + " consecutive failures.");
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

    /** Deletes the files {@code <stem>.<extension>} of one document. */
    private static void deleteFiles(Path dir, String stem) throws IOException {
        String prefix = stem + ".";
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir,
                file -> file.getFileName().toString().startsWith(prefix))) {
            for (Path file : files) {
                Files.delete(file);
            }
        }
    }

    private static String describe(Throwable t) {
        return t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + t.getMessage());
    }

    /** The end of one document. The failure is null when the document is complete. */
    private record Outcome(int number, String stem, Throwable failure) {
    }

    /** Counts the documents of one job and writes the summary of the job. Only the job thread uses it. */
    static class Report {
        final String documents;
        final List<String> failures = new ArrayList<>();
        int requested;
        int firstNumber;
        int started;
        int generated;
        int failed;
        int consecutiveFailures;
        String stopReason;

        Report(String documents) {
            this.documents = documents;
        }

        void generated() {
            generated++;
            consecutiveFailures = 0;
        }

        void failed(int number, Throwable cause) {
            failed++;
            consecutiveFailures++;
            if (failures.size() < LISTED_FAILURES) {
                failures.add("#" + number + " " + describe(cause));
            }
        }

        /** The documents that ended: complete or failed. */
        int ended() {
            return generated + failed;
        }

        /** Keeps the first reason only. A job with a reason starts no more documents and ends FAILED. */
        void stop(String reason) {
            if (stopReason == null) {
                stopReason = reason;
            }
        }

        boolean stopped() {
            return stopReason != null;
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
            if (started > 0) {
                summary.append(" (numbers ").append(firstNumber).append(" to ").append(firstNumber + started - 1)
                        .append(')');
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
    }
}
