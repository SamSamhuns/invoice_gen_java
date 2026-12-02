package com.ssdgen.generator.job.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import io.quarkus.panache.common.Sort;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Lob;
import jakarta.persistence.Version;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Entity
public class Job extends PanacheEntity {

    @Version
    public long version;
    public String owner;
    public String type;
    public long creationDate;
    public long dueDate;
    public long startDate;
    public long stopDate;
    @Enumerated(EnumType.STRING)
    public Status status;
    public long progression;
    @Lob
    public String message;
    @ElementCollection
    public Map<String, String> params;

    public Job() {
        this.params = new HashMap<>();
        progression = 0;
    }

    /** The jobs of the owner, the newest job first. The workspace page shows them in this order. */
    public static List<Job> findForOwner(String owner) {
        return find("owner", Sort.descending("id"), owner).list();
    }

    public static long countActiveForOwner(String owner) {
        return find("owner = ?1 and (status = ?2 or status = ?3)", owner, Status.PENDING, Status.RUNNING).count();
    }

    @Override
    public String toString() {
        return "Job{" +
                "id='" + id + '\'' +
                ", version=" + version +
                ", owner='" + owner + '\'' +
                ", type='" + type + '\'' +
                ", creationDate=" + creationDate +
                ", dueDate=" + dueDate +
                ", startDate=" + startDate +
                ", stopDate=" + stopDate +
                ", status=" + status +
                ", progression=" + progression +
                ", message='" + message + '\'' +
                ", params=" + params +
                '}';
    }

    public enum Status {
        PENDING,
        RUNNING,
        DONE,
        FAILED
    }

}
