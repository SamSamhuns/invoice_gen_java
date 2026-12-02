package com.ssdgen.generator.job.handler;

import jakarta.enterprise.context.Dependent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;

/**
 * The test hook for failed documents, their files and the documents in parallel: a job of type {@value #JOB_TYPE}
 * that writes files testdoc_<number>.txt. The parameters give the numbers of the documents that fail:
 * <ul>
 * <li>"fail": these documents write a part of their file and then throw an exception.</li>
 * <li>"error-at": this document writes a part of its file and then throws an {@link Error}.</li>
 * <li>"meet": each document waits until this number of documents are in progress, for a maximum of 30 s. If they
 * are not, the document fails.</li>
 * </ul>
 */
@Dependent
public class FakeGenerationHandler extends GenerationJobHandler {

    public static final String JOB_TYPE = "test.generate";

    private CyclicBarrier meeting;

    @Override
    protected String jobType() {
        return JOB_TYPE;
    }

    @Override
    protected String documentType() {
        return "testdoc";
    }

    @Override
    protected String documentsLabel() {
        return "test documents";
    }

    @Override
    protected void prepare() {
        if (params.containsKey("meet")) {
            meeting = new CyclicBarrier(Integer.parseInt(params.get("meet")));
        }
    }

    @Override
    protected String stem(int number) {
        return "testdoc_" + number;
    }

    @Override
    protected void generate(Path dir, String stem, int number) throws Exception {
        if (meeting != null) {
            meeting.await(30, TimeUnit.SECONDS);
        }
        String current = Integer.toString(number);
        Path file = dir.resolve(stem + ".txt");
        if (current.equals(params.get("error-at"))) {
            Files.writeString(file, "part of document " + number);
            throw new Error("simulated error in document " + number);
        }
        List<String> failing = Arrays.asList(params.getOrDefault("fail", "").split(","));
        if (failing.contains(current)) {
            Files.writeString(file, "part of document " + number);
            throw new IllegalStateException("simulated failure of document " + number);
        }
        Files.writeString(file, "document " + number);
    }
}
