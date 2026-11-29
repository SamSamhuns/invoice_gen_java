package com.ssdgen.generator.workspace.entity;

import com.ssdgen.generator.job.entity.Job;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

import jakarta.persistence.Entity;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import java.util.List;

@Entity
public class Workspace extends PanacheEntity {

    @Version
    public long version;
    public String owner;
    @Transient
    public String root;
    @Transient
    public long size;
    @Transient
    public List<FileItem> content;
    @Transient
    public long activeJobs;
    @Transient
    public List<Job> jobs;
    // The workspace page shows one page of the files, see WorkspaceManager.load. 0 means no previous or next page.
    @Transient
    public int fileCount;
    @Transient
    public int page;
    @Transient
    public int pageCount;
    @Transient
    public int previousPage;
    @Transient
    public int nextPage;

    public static Workspace findByOwner(String owner){
        return find("owner", owner).firstResult();
    }

    @Override
    public String toString() {
        return "Workspace{" +
                "id=" + id +
                ", version=" + version +
                ", owner='" + owner + '\'' +
                ", root='" + root + '\'' +
                ", size=" + size +
                ", content=" + content.size() + " items" +
                ", jobs=" + jobs.size() + " jobs" +
                '}';
    }
}
