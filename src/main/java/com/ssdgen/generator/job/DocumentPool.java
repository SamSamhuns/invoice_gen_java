package com.ssdgen.generator.job;

import io.quarkus.runtime.Startup;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.OptionalInt;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The threads that generate the documents of all jobs (PERF-2). The documents in progress use the heap together:
 * each one has a page image of 300 DPI (35 MB for an A4 page) and its PDF data. Thus, one pool for all jobs keeps
 * the number of documents in progress below the limit of the heap, also when several users have a job.
 * <p>
 * The property {@value #THREADS} sets the number of threads. Without it, the number comes from the maximum heap and
 * the number of processors (see {@link #defaultSize}).
 */
@Startup
@ApplicationScoped
public class DocumentPool implements Executor {

    private static final Logger LOGGER = Logger.getLogger(DocumentPool.class.getName());

    static final String THREADS = "fs.generator.threads";

    /**
     * The heap that the app uses without a document in progress: the reference data, the fonts and the server (80 MB
     * live, measured), and room for the garbage collector.
     */
    static final long BASE_HEAP = 300L << 20;

    /**
     * The heap for each document in progress. Measured in the Docker image with jobs of 400 invoices on 1 to 12
     * threads: each invoice in progress keeps 55 MB live on average and 70 MB at the peak. The garbage collector needs
     * the other part: with 150 MB (11 threads in a heap of 1,984 MB), it did full collections; with 250 MB (6
     * threads), it did not (README, "Speed and memory").
     */
    static final long HEAP_PER_DOCUMENT = 250L << 20;

    @ConfigProperty(name = THREADS)
    OptionalInt threads;

    private ExecutorService executor;
    private int size;

    @PostConstruct
    void start() {
        Runtime runtime = Runtime.getRuntime();
        size = threads.orElseGet(() -> defaultSize(runtime.maxMemory(), runtime.availableProcessors()));
        if (size < 1) {
            throw new IllegalArgumentException(THREADS + " must be 1 or more, not " + size);
        }
        executor = Executors.newFixedThreadPool(size, Thread.ofPlatform().name("document-", 1).factory());
        LOGGER.log(Level.INFO, "Documents are generated on " + size + " thread(s)" + (threads.isPresent()
                ? " (" + THREADS + ")"
                : " (maximum heap " + (runtime.maxMemory() >> 20) + " MB, " + runtime.availableProcessors()
                        + " processors)"));
    }

    @PreDestroy
    void stop() {
        executor.shutdownNow();
    }

    /** The number of threads. Each job has at most this number of documents in progress. */
    public int size() {
        return size;
    }

    @Override
    public void execute(Runnable task) {
        executor.execute(task);
    }

    /**
     * One thread for each processor, but only as many threads as the heap can supply: (maximum heap - BASE_HEAP) /
     * HEAP_PER_DOCUMENT. Always one thread or more.
     */
    static int defaultSize(long maxHeap, int processors) {
        long byHeap = (maxHeap - BASE_HEAP) / HEAP_PER_DOCUMENT;
        return (int) Math.max(1, Math.min(processors, byHeap));
    }
}
