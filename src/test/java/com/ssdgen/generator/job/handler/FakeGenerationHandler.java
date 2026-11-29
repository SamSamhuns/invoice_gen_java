package com.ssdgen.generator.job.handler;

import jakarta.enterprise.context.Dependent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * The test hook for STAB-3: a job of type {@value #JOB_TYPE} that writes files testdoc_<number>.txt. The parameter
 * "fail" gives the documents (1, 2, ... in the job) that throw an exception. The parameter "error-at" gives the
 * document that throws an {@link Error}.
 */
@Dependent
public class FakeGenerationHandler extends GenerationJobHandler {

    public static final String JOB_TYPE = "test.generate";

    private int position;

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
    protected String stem(int number) {
        return "testdoc_" + number;
    }

    @Override
    protected void generate(Path dir, String stem, int number) throws Exception {
        position++;
        String current = Integer.toString(position);
        if (current.equals(params.get("error-at"))) {
            throw new Error("simulated error in document " + position);
        }
        List<String> failing = Arrays.asList(params.getOrDefault("fail", "").split(","));
        if (failing.contains(current)) {
            throw new IllegalStateException("simulated failure of document " + position);
        }
        Files.writeString(dir.resolve(stem + ".txt"), "document " + number);
    }
}
