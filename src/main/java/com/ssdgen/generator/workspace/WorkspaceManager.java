package com.ssdgen.generator.workspace;

import com.ssdgen.generator.job.JobManager;
import com.ssdgen.generator.security.AccessDeniedException;
import com.ssdgen.generator.security.AuthenticationService;
import com.ssdgen.generator.workspace.entity.FileItem;
import com.ssdgen.generator.workspace.entity.Workspace;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Singleton
public class WorkspaceManager {

    private static final Logger LOGGER = Logger.getLogger(WorkspaceManager.class.getName());
    public static final String WORKSPACES_HOME = "workspaces";

    @ConfigProperty(name = "fs.generator.home")
    public String home;

    @ConfigProperty(name = "fs.generator.page.size")
    public long limit;

    @Inject
    AuthenticationService auth;

    @Inject
    JobManager jobs;

    private static Path root;

    @PostConstruct
    protected void init() {
        LOGGER.log(Level.INFO, "Initialising Workspace Service");
        if (home.startsWith("~")) {
            home = home.replaceFirst("\\~", Paths.get(System.getProperty("user.home")).toString());
        }
        root = Paths.get(home, WORKSPACES_HOME);
        LOGGER.log(Level.INFO, "Initializing service with root folder: " + root);
        try {
            Files.createDirectories(root);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "unable to initialize workspace service", e);
        }
    }

    @Transactional
    public Long findIdForConnectedUser() throws WorkspaceManagerException {
        Workspace workspace = Workspace.findByOwner(auth.getConnectedUser());
        if (workspace == null) {
            workspace = this.bootstrap(auth.getConnectedUser());
        }
        return workspace.id;
    }

    /** Returns the workspace with its root folder, if it belongs to the connected user. Admin is not an exception. */
    @Transactional
    public Workspace get(Long id) throws WorkspaceNotFoundException, AccessDeniedException {
        LOGGER.log(Level.INFO, "Loading workspace for id: " + id);
        Workspace workspace = Workspace.findById(id);
        if (workspace == null) {
            throw new WorkspaceNotFoundException("Unable to find workspace for id: " + id);
        }
        if (!auth.getConnectedUser().equals(workspace.owner)) {
            throw new AccessDeniedException(
                    "Access Denied for user [" + auth.getConnectedUser() + "] on workspace with id: " + id);
        }
        workspace.root = Paths.get(root.toString(), workspace.owner).toString();
        return workspace;
    }

    /**
     * Returns the workspace with its jobs and one page of its files. The page number starts at 1. A number out of
     * range gives the nearest page. The method reads the attributes of the files on the page only.
     */
    @Transactional
    public Workspace load(Long id, int page)
            throws WorkspaceNotFoundException, WorkspaceManagerException, AccessDeniedException {
        Workspace workspace = get(id);
        Path wsroot = Paths.get(workspace.root);
        try {
            List<String> names;
            try (Stream<Path> files = Files.list(wsroot)) {
                names = files.map(f -> f.getFileName().toString()).sorted().collect(Collectors.toList());
            }
            int size = (int) Math.max(1, limit);
            workspace.fileCount = names.size();
            workspace.pageCount = Math.max(1, (names.size() + size - 1) / size);
            workspace.page = Math.min(Math.max(page, 1), workspace.pageCount);
            workspace.previousPage = workspace.page - 1;
            workspace.nextPage = workspace.page < workspace.pageCount ? workspace.page + 1 : 0;
            int from = (workspace.page - 1) * size;
            workspace.size = Files.size(wsroot);
            workspace.content = names.subList(from, Math.min(names.size(), from + size)).stream()
                    .map(name -> toFileItem(wsroot.resolve(name))).collect(Collectors.toList());
            workspace.activeJobs = jobs.countActiveForOwner(workspace.owner);
            workspace.jobs = jobs.findForOwner(workspace.owner);
            LOGGER.log(Level.INFO, "Workspace: " + workspace);
            return workspace;
        } catch (IOException e) {
            throw new WorkspaceManagerException("Error while accessing workspace folder", e);
        }
    }

    public void purge(Long id) throws WorkspaceNotFoundException, WorkspaceManagerException, AccessDeniedException {
        LOGGER.log(Level.INFO, "Purge workspace for id: " + id);
        Workspace workspace = get(id);
        try (Stream<Path> files = Files.list(Paths.get(workspace.root))) {
            files.forEach(this::deletePath);
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Error while purging workspace", e);
            throw new WorkspaceManagerException("Error while purging workspace folder", e);
        }
    }

    /**
     * Returns the file that the client names, if it is a regular file directly in the workspace. After
     * normalisation, the parent folder must be the real path of the workspace. Thus, the method refuses names with
     * separators, "..", absolute paths and symbolic links (SEC-1).
     */
    public Path resolveFile(Workspace workspace, String filename) throws WorkspaceNotFoundException, IOException {
        WorkspaceNotFoundException notFound = new WorkspaceNotFoundException(
                "No file [" + filename + "] in workspace with id: " + workspace.id);
        if (filename.indexOf('\0') >= 0) { // a NUL character is not valid in a path
            throw notFound;
        }
        Path wsroot = Paths.get(workspace.root).toRealPath();
        Path file = wsroot.resolve(filename).normalize();
        if (!wsroot.equals(file.getParent()) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw notFound;
        }
        return file;
    }

    /** Returns the regular files directly in the workspace, sorted by name. */
    public List<Path> listFiles(Workspace workspace) throws IOException {
        try (Stream<Path> files = Files.list(Paths.get(workspace.root))) {
            return files.filter(f -> Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS)).sorted()
                    .collect(Collectors.toList());
        }
    }

    private Workspace bootstrap(String owner) throws WorkspaceManagerException {
        LOGGER.log(Level.INFO, "Bootstraping workspace for owner: " + owner);
        try {
            Path wsroot = Paths.get(root.toString(), owner);
            try {
                Files.createDirectory(wsroot);
            } catch (FileAlreadyExistsException e) { //
            }
            Workspace workspace = new Workspace();
            workspace.owner = owner;
            workspace.persist();
            return workspace;
        } catch (IOException e) {
            throw new WorkspaceManagerException("Error while creating workspace folder", e);
        }
    }

    private void deletePath(Path p) throws RuntimeException {
        try {
            Files.delete(p);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private FileItem toFileItem(Path path) {
        FileItem item = new FileItem();
        item.setName(path.getFileName().toString());
        try {
            BasicFileAttributes attributes = Files.readAttributes(path, BasicFileAttributes.class);
            item.setSize(attributes.size() / 1024);
            item.setCreationDate(new Date(attributes.creationTime().toMillis()));
            item.setModificationDate(new Date(attributes.lastModifiedTime().toMillis()));
            item.setMimeType(Files.probeContentType(path)); // from the file name, see WEB-2
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return item;
    }

}
