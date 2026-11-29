package com.ssdgen.generator.job;

import com.ssdgen.generator.job.entity.Job;
import io.quarkus.runtime.StartupEvent;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Marks the interrupted jobs FAILED at startup (STAB-3). At startup, no job runs. Thus, a job that is PENDING or
 * RUNNING stopped because the server stopped or failed. When the database is persistent (local runs), such a job
 * prevents all new jobs of its owner. JobManager is request-scoped and cannot observe the startup event, so this
 * application-scoped bean does it.
 */
@ApplicationScoped
public class JobRecovery {

    private static final Logger LOGGER = Logger.getLogger(JobRecovery.class.getName());

    public static final String INTERRUPTED_MESSAGE = "Interrupted: the server stopped before this job finished.";

    @Transactional
    public void onStart(@Observes StartupEvent event) {
        int count = failStaleJobs();
        if (count > 0) {
            LOGGER.log(Level.INFO, "Marked " + count + " interrupted job(s) as FAILED");
        }
    }

    /** Marks all PENDING and RUNNING jobs FAILED and returns their number. Use it only when no job runs. */
    @Transactional
    public int failStaleJobs() {
        return Job.update("status = ?1, stopDate = ?2, message = ?3 where status = ?4 or status = ?5",
                Job.Status.FAILED, System.currentTimeMillis(), INTERRUPTED_MESSAGE, Job.Status.PENDING,
                Job.Status.RUNNING);
    }
}
