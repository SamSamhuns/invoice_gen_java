package com.ssdgen.generator.job;

import com.ssdgen.generator.job.entity.Job;
import com.ssdgen.generator.job.handler.FakeGenerationHandler;
import com.ssdgen.generator.support.Fixtures;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import jakarta.inject.Inject;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.ssdgen.generator.support.Fixtures.as;
import static com.ssdgen.generator.support.Fixtures.fileNames;
import static com.ssdgen.generator.support.Fixtures.workspaceId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** STAB-3 (failed documents, the end state of a job, the startup sweep) and WEB-1 and WEB-5 (file names). */
@QuarkusTest
class JobHandlingTest {

    @Inject
    Fixtures fixtures;

    @Inject
    JobRecovery recovery;

    @Test
    void failedDocumentsAreCountedAndTenFailuresInSequenceStopTheJob() throws Exception {
        workspaceId("sheldon");
        Path dir = fixtures.emptyWorkspace("sheldon");

        Long id = fixtures.submit("sheldon", FakeGenerationHandler.JOB_TYPE, Map.of("qty", "6", "fail", "2,5"));
        Job job = fixtures.awaitEnd(id, 30);
        assertEquals(Job.Status.DONE, job.status, job.message);
        assertEquals("Generated 4 of 6 test documents (numbers 1 to 6). 2 failed: "
                + "#2 IllegalStateException: simulated failure of document 2; "
                + "#5 IllegalStateException: simulated failure of document 5.", job.message);
        assertEquals(List.of("testdoc_1.txt", "testdoc_3.txt", "testdoc_4.txt", "testdoc_6.txt"), fileNames(dir));

        id = fixtures.submit("sheldon", FakeGenerationHandler.JOB_TYPE,
                Map.of("qty", "15", "fail", "1,2,3,4,5,6,7,8,9,10,11,12,13,14,15"));
        job = fixtures.awaitEnd(id, 30);
        assertEquals(Job.Status.FAILED, job.status, job.message);
        assertTrue(job.message.startsWith("Stopped after 10 consecutive failures. Generated 0 of 15 test documents "
                + "(numbers 7 to 16). 10 failed: #7 IllegalStateException"), job.message);
        assertTrue(job.message.endsWith("; and 5 more."), job.message);
    }

    @Test
    void anErrorEndsTheJobFailedAndTheUserCanSubmitAgain() throws Exception {
        long wsid = workspaceId("sheldon");
        fixtures.emptyWorkspace("sheldon");

        Long id = fixtures.submit("sheldon", FakeGenerationHandler.JOB_TYPE, Map.of("qty", "5", "error-at", "3"));
        Job job = fixtures.awaitEnd(id, 30);
        assertEquals(Job.Status.FAILED, job.status, job.message);
        assertEquals("Stopped by an internal error: Error: simulated error in document 3. "
                + "Generated 2 of 5 test documents (numbers 1 to 2).", job.message);

        // the failed job is not active: the API accepts a new job (303, not 409)
        as("sheldon").formParam("qty", "1").redirects().follow(false).post("/api/ws/" + wsid + "/receipt/jobs")
                .then().statusCode(303);
        fixtures.awaitEnd(fixtures.latestJob("sheldon").id, 120);
    }

    @Test
    void interruptedJobsAreMarkedFailedAtStartup() {
        Long pending = fixtures.insertJob("stale-user", Job.Status.PENDING, null);
        Long running = fixtures.insertJob("stale-user", Job.Status.RUNNING, null);
        Long done = fixtures.insertJob("stale-user", Job.Status.DONE, "Generated 1 of 1 invoices (numbers 1 to 1).");

        assertEquals(2, recovery.failStaleJobs()); // the StartupEvent observer calls this method

        for (Long id : List.of(pending, running)) {
            Job job = fixtures.job(id);
            assertEquals(Job.Status.FAILED, job.status);
            assertEquals(JobRecovery.INTERRUPTED_MESSAGE, job.message);
        }
        assertEquals(Job.Status.DONE, fixtures.job(done).status);
    }

    /**
     * WEB-1 and WEB-5, with the real invoice generator. Some documents can fail because of STAB-4 or STAB-5. The
     * job uses their numbers but writes no complete document, so the test counts the documents from the messages.
     */
    @Test
    void twoInvoiceJobsOfFiveLeaveTenDocumentsWithSafeNames() throws Exception {
        long wsid = workspaceId("admin");
        Path dir = fixtures.emptyWorkspace("admin");
        int generated = 0;
        for (int run = 1; run <= 2; run++) {
            as("admin").formParam("qty", "5").redirects().follow(false).post("/api/ws/" + wsid + "/jobs")
                    .then().statusCode(303);
            Job job = fixtures.awaitEnd(fixtures.latestJob("admin").id, 300);
            assertEquals(Job.Status.DONE, job.status, job.message);
            Matcher summary = Pattern.compile("Generated (\\d) of 5 invoices \\(numbers \\d+ to \\d+\\)\\.( \\d failed: .*)?")
                    .matcher(job.message);
            assertTrue(summary.matches(), job.message);
            generated += Integer.parseInt(summary.group(1));
        }

        Map<String, Set<String>> extensionsByStem = new TreeMap<>();
        for (String name : fileNames(dir)) {
            assertTrue(name.matches("invoice_[A-Za-z0-9_.-]+"), name);
            int dot = name.lastIndexOf('.');
            extensionsByStem.computeIfAbsent(name.substring(0, dot), k -> new TreeSet<>()).add(name.substring(dot + 1));
        }
        extensionsByStem.values().removeIf(extensions -> !extensions.contains("jpg")); // incomplete documents
        assertEquals(generated, extensionsByStem.size(), extensionsByStem.toString());
        assertTrue(generated >= 8, "too many failed documents: " + extensionsByStem);
        for (Map.Entry<String, Set<String>> document : extensionsByStem.entrySet()) {
            assertEquals(Set.of("jpg", "json", "pdf", "xml"), document.getValue(), document.getKey());
            assertTrue(document.getKey().matches("invoice_(Amazon|BDMobilier|Cdiscount|NatureDecouvertes)_([1-9]|10)"),
                    document.getKey());
        }
    }
}
