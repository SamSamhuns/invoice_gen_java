package com.ssdgen.generator.support;

import com.ssdgen.generator.job.JobManager;
import com.ssdgen.generator.job.entity.Job;
import com.ssdgen.generator.workspace.WorkspaceManager;
import com.ssdgen.generator.workspace.entity.Workspace;
import io.quarkus.panache.common.Sort;
import io.restassured.specification.RequestSpecification;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;

/** Database, workspace and HTTP helpers for the API and job tests. */
@ApplicationScoped
public class Fixtures {

    @Inject
    JobManager jobManager;

    @Inject
    EntityManager entityManager;

    @ConfigProperty(name = "fs.generator.home")
    String home;

    /** A request as one of the seeded demo users. Their password is the user name. */
    public static RequestSpecification as(String user) {
        return given().auth().preemptive().basic(user, user);
    }

    /** Opens the workspace of the user (the first call makes it) and returns its id. */
    public static long workspaceId(String user) {
        String location = as(user).redirects().follow(false).get("/api/ws")
                .then().statusCode(303).extract().header("Location");
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    public Path workspaceDir(String user) {
        return Paths.get(home, WorkspaceManager.WORKSPACES_HOME, user);
    }

    /** Deletes all the contents of the workspace folder of the user and returns the folder. */
    public Path emptyWorkspace(String user) throws IOException {
        Path dir = workspaceDir(user);
        Files.createDirectories(dir);
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) {
                if (!p.equals(dir)) {
                    Files.delete(p);
                }
            }
        }
        return dir;
    }

    /** The names of the files in the folder, sorted. */
    public static List<String> fileNames(Path dir) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(f -> f.getFileName().toString()).sorted().collect(Collectors.toList());
        }
    }

    /** Submits a job through JobManager, as the API does. */
    @ActivateRequestContext
    public Long submit(String owner, String type, Map<String, String> params) throws Exception {
        Workspace ws = new Workspace();
        ws.owner = owner;
        ws.root = workspaceDir(owner).toString();
        return jobManager.submit(ws, type, params).id;
    }

    @Transactional
    public Job job(Long id) {
        return Job.findById(id);
    }

    @Transactional
    public Job latestJob(String owner) {
        return Job.find("owner", Sort.descending("id"), owner).firstResult();
    }

    @Transactional
    public long jobCount(String owner) {
        return Job.count("owner", owner);
    }

    /** Waits until the job ends, for a maximum of {@code seconds}, and returns it. */
    public Job awaitEnd(Long id, int seconds) throws InterruptedException {
        long deadline = System.currentTimeMillis() + seconds * 1000L;
        Job job = job(id);
        while (job.status != Job.Status.DONE && job.status != Job.Status.FAILED) {
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("job " + id + " did not end in " + seconds + " s, status " + job.status);
            }
            Thread.sleep(100);
            job = job(id);
        }
        return job;
    }

    @Transactional
    public Long insertJob(String owner, Job.Status status, String message) {
        return insertJob(owner, status, message, Map.of());
    }

    @Transactional
    public Long insertJob(String owner, Job.Status status, String message, Map<String, String> params) {
        Job job = new Job();
        job.owner = owner;
        job.type = "test.generate";
        job.status = status;
        job.message = message;
        job.params.putAll(params);
        job.persist();
        return job.id;
    }

    /** A copy of the parameters that the database keeps for the job. */
    @Transactional
    public Map<String, String> jobParams(Long id) {
        return new HashMap<>(Job.<Job>findById(id).params);
    }

    @Transactional
    public void setStatus(Long id, Job.Status status) {
        Job.<Job>findById(id).status = status;
    }

    /** The user name and the stored password of each account. */
    @Transactional
    @SuppressWarnings("unchecked")
    public List<Object[]> storedPasswords() {
        return entityManager.createNativeQuery("SELECT USERNAME, PASSWORD FROM BUILTIN_USERS").getResultList();
    }
}
