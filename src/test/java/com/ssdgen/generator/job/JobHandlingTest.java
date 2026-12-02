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
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.ssdgen.generator.support.Fixtures.as;
import static com.ssdgen.generator.support.Fixtures.fileNames;
import static com.ssdgen.generator.support.Fixtures.workspaceId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The jobs: failed documents, the end state of a job and the startup sweep, the files of failed documents, documents
 * in parallel and the size of the pool, the file names, and the order of the jobs on the workspace page.
 */
@QuarkusTest
class JobHandlingTest {

    @Inject
    Fixtures fixtures;

    @Inject
    JobRecovery recovery;

    @Inject
    DocumentPool pool;

    @Inject
    JobManager jobs;

    @Test
    void failedDocumentsAreCountedAndTenFailuresInSequenceStopTheJob() throws Exception {
        workspaceId("sheldon");
        Path dir = fixtures.emptyWorkspace("sheldon");

        Long id = fixtures.submit("sheldon", FakeGenerationHandler.JOB_TYPE, Map.of("qty", "6", "fail", "2,5"));
        Job job = fixtures.awaitEnd(id, 30);
        assertEquals(Job.Status.DONE, job.status, job.message);
        // The documents end in any sequence, and the summary lists the failures in the sequence in which they end
        assertTrue(job.message.startsWith("Generated 4 of 6 test documents (numbers 1 to 6). 2 failed: "),
                job.message);
        assertTrue(job.message.contains("#2 IllegalStateException: simulated failure of document 2"), job.message);
        assertTrue(job.message.contains("#5 IllegalStateException: simulated failure of document 5"), job.message);
        // Documents 2 and 5 wrote a part of their file before they failed. The job deleted these files.
        assertEquals(List.of("testdoc_1.txt", "testdoc_3.txt", "testdoc_4.txt", "testdoc_6.txt"), fileNames(dir));

        // All documents fail. After the tenth failure, the job starts no document, and the documents in progress
        // end: one on each other thread of the pool.
        String all = IntStream.rangeClosed(7, 36).mapToObj(Integer::toString).collect(Collectors.joining(","));
        id = fixtures.submit("sheldon", FakeGenerationHandler.JOB_TYPE, Map.of("qty", "30", "fail", all));
        job = fixtures.awaitEnd(id, 30);
        int started = 10 + pool.size() - 1;
        assertEquals(Job.Status.FAILED, job.status, job.message);
        assertTrue(job.message.startsWith("Stopped after 10 consecutive failures. Generated 0 of 30 test documents "
                + "(numbers 7 to " + (6 + started) + "). " + started + " failed: #"), job.message);
        assertTrue(job.message.endsWith("; and " + (started - 5) + " more."), job.message);
        assertEquals(List.of("testdoc_1.txt", "testdoc_3.txt", "testdoc_4.txt", "testdoc_6.txt"), fileNames(dir));
    }

    @Test
    void anErrorEndsTheJobFailedAndTheUserCanSubmitAgain() throws Exception {
        long wsid = workspaceId("sheldon");
        Path dir = fixtures.emptyWorkspace("sheldon");

        Long id = fixtures.submit("sheldon", FakeGenerationHandler.JOB_TYPE, Map.of("qty", "5", "error-at", "3"));
        Job job = fixtures.awaitEnd(id, 30);
        assertEquals(Job.Status.FAILED, job.status, job.message);
        // The other documents end before or after document 3, thus their number in the summary can change
        assertTrue(job.message.startsWith("Stopped by an internal error: Error: simulated error in document 3. "
                + "Generated "), job.message);
        assertTrue(job.message.endsWith(" 1 failed: #3 Error: simulated error in document 3."), job.message);
        assertFalse(fileNames(dir).contains("testdoc_3.txt"));

        // the failed job is not active: the API accepts a new job (303, not 409)
        as("sheldon").formParam("qty", "1").redirects().follow(false).post("/api/ws/" + wsid + "/receipt/jobs")
                .then().statusCode(303);
        fixtures.awaitEnd(fixtures.latestJob("sheldon").id, 120);
    }

    /** The documents of a job are made in parallel: each document waits until all threads of the pool have a
     * document of the job. */
    @Test
    void theThreadsOfThePoolGenerateTheDocumentsOfOneJobAtTheSameTime() throws Exception {
        workspaceId("sheldon");
        Path dir = fixtures.emptyWorkspace("sheldon");
        int threads = pool.size();
        assertTrue(threads > 1, "the test profile sets " + threads + " thread(s)");

        Long id = fixtures.submit("sheldon", FakeGenerationHandler.JOB_TYPE,
                Map.of("qty", Integer.toString(2 * threads), "meet", Integer.toString(threads)));
        Job job = fixtures.awaitEnd(id, 120);
        assertEquals("Generated " + 2 * threads + " of " + 2 * threads + " test documents (numbers 1 to "
                + 2 * threads + ").", job.message);
        assertEquals(Job.Status.DONE, job.status);
        assertEquals(2 * threads, fileNames(dir).size());
    }

    @Test
    void thePoolHasOneThreadForEachProcessorAndForEachDocumentThatTheHeapCanHold() {
        long gb = 1L << 30;
        assertEquals(4, DocumentPool.defaultSize(16 * gb, 4)); // the processors limit the size
        assertEquals((int) ((2 * gb - DocumentPool.BASE_HEAP) / DocumentPool.HEAP_PER_DOCUMENT),
                DocumentPool.defaultSize(2 * gb, 64)); // the heap limits the size
        assertEquals(1, DocumentPool.defaultSize(DocumentPool.BASE_HEAP, 8)); // always one thread or more
    }

    @Test
    void theJobsOfAnOwnerAreNewestFirst() {
        List<Long> ids = List.of(fixtures.insertJob("order-user", Job.Status.DONE, "first"),
                fixtures.insertJob("order-user", Job.Status.DONE, "second"),
                fixtures.insertJob("order-user", Job.Status.FAILED, "third"));
        // The workspace page shows the jobs in this order. Before the fix, the order was not set.
        assertEquals(List.of(ids.get(2), ids.get(1), ids.get(0)),
                jobs.findForOwner("order-user").stream().map(job -> job.id).toList());
    }

    @Test
    void interruptedJobsAreMarkedFailedAtStartup() {
        Map<String, String> params = Map.of("qty", "3", "renderer", "pdfium");
        Long pending = fixtures.insertJob("stale-user", Job.Status.PENDING, null, params);
        Long running = fixtures.insertJob("stale-user", Job.Status.RUNNING, null, params);
        Long done = fixtures.insertJob("stale-user", Job.Status.DONE, "Generated 1 of 1 invoices (numbers 1 to 1).");

        assertEquals(2, recovery.failStaleJobs()); // the StartupEvent observer calls this method

        for (Long id : List.of(pending, running)) {
            Job job = fixtures.job(id);
            assertEquals(Job.Status.FAILED, job.status);
            assertEquals(JobRecovery.INTERRUPTED_MESSAGE, job.message);
            // The job keeps its parameters, for example the renderer of the page images
            assertEquals(params, fixtures.jobParams(id));
        }
        assertEquals(Job.Status.DONE, fixtures.job(done).status);
    }

    /**
     * The file names of two jobs and of each layout, with the real invoice generator. Some documents can fail, for
     * example on a file with an NFD name or on a table row that is too wide. The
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
