package com.ssdgen.generator.api;

import com.ssdgen.generator.documents.PageImage;
import com.ssdgen.generator.job.AlreadyActiveJobException;
import com.ssdgen.generator.job.JobManager;
import com.ssdgen.generator.job.MissingParameterException;
import com.ssdgen.generator.job.UnsupportedJobException;
import com.ssdgen.generator.security.AccessDeniedException;
import com.ssdgen.generator.workspace.WorkspaceManager;
import com.ssdgen.generator.workspace.WorkspaceManagerException;
import com.ssdgen.generator.workspace.WorkspaceNotFoundException;
import com.ssdgen.generator.workspace.entity.Workspace;
import io.quarkus.qute.Template;
import io.quarkus.qute.TemplateInstance;
//import sun.misc.JavaxCryptoSealedObjectAccess;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import jakarta.ws.rs.core.UriInfo;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Actions availables :
 * - Lunch a new generation job for this workspace
 * - Choose layouts
 * - Choose
 * - List current running job status
 * - Purge Workspace content
 * - Download workspace content
 * - Browse workspace content
 *
 */

@Path("/api/ws")
public class WorkspaceResource {

    /** The largest number of documents that one job can generate. */
    static final int MAX_QTY = 10000;

    @Inject
    WorkspaceManager workspaceManager;

    @Inject
    JobManager jobManager;

    @Inject
    Template workspace;

    @GET
    @RolesAllowed({ "silver", "gold", "platinum" })
    @Produces(MediaType.TEXT_HTML)
    public Response me(@Context UriInfo uriInfo) throws WorkspaceManagerException {
        Long wsid = workspaceManager.findIdForConnectedUser();
        URI wsuri = uriInfo.getRequestUriBuilder().path(wsid.toString()).build();
        return Response.seeOther(wsuri).entity(wsuri.toString()).build();
    }

    @GET
    @Path("/{wsid}")
    @RolesAllowed({ "silver", "gold", "platinum" })
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance getWorkspace(@PathParam("wsid") Long wsid, @QueryParam("page") @DefaultValue("1") int page)
            throws WorkspaceNotFoundException, WorkspaceManagerException, AccessDeniedException {
        return workspacePage(workspaceManager.load(wsid, page));
    }

    @POST
    @Path("/{wsid}/purge")
    @RolesAllowed({ "silver", "gold", "platinum" })
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance purgeWorkspace(@PathParam("wsid") Long wsid, @FormParam("wsname") String wsname)
            throws WorkspaceNotFoundException, WorkspaceManagerException, AccessDeniedException,
            MissingParameterException {
        Workspace ws = workspaceManager.get(wsid);
        if (ws.owner.equalsIgnoreCase(wsname)) {
            workspaceManager.purge(wsid);
            return workspacePage(workspaceManager.load(wsid, 1));
        } else {
            throw new MissingParameterException(
                    "Purge not confirmed. Type the workspace name (" + ws.owner + ") to confirm.");
        }
    }

    @GET
    @Path("/{wsid}/content/{filename}")
    @RolesAllowed({ "silver", "gold", "platinum" })
    public Response getWorkspaceContent(@PathParam("wsid") Long wsid, @PathParam("filename") String filename,
            @QueryParam("download") boolean download)
            throws WorkspaceNotFoundException, AccessDeniedException, IOException {
        Workspace ws = workspaceManager.get(wsid);
        java.nio.file.Path itemPath = workspaceManager.resolveFile(ws, filename);
        return Response.ok(itemPath.toFile())
                .header("Content-Type", Files.probeContentType(itemPath))
                .header("Content-Length", Files.size(itemPath))
                .header("Content-Disposition", ((download) ? "attachment; " : "") + "filename=" + filename).build();

    }

    @GET
    @Path("/{wsid}/all_zip")
    @RolesAllowed({ "silver", "gold", "platinum" })
    public Response downloadZipWorkspaceContent(@PathParam("wsid") Long wsid)
            throws WorkspaceNotFoundException, AccessDeniedException, IOException {
        Workspace ws = workspaceManager.get(wsid);
        List<java.nio.file.Path> files = workspaceManager.listFiles(ws);
        // Write the zip directly to the response. Thus, there is no zip file on disk to share between users.
        StreamingOutput zip = output -> {
            ZipOutputStream out = new ZipOutputStream(output);
            for (java.nio.file.Path file : files) {
                out.putNextEntry(new ZipEntry(file.getFileName().toString()));
                Files.copy(file, out);
                out.closeEntry();
            }
            out.finish();
        };
        return Response.ok(zip, "application/zip")
                .header("Content-Disposition", "attachment; filename=\"" + ws.owner + "-documents.zip\"").build();
    }

    @POST
    @Path("/{wsid}/jobs")
    @RolesAllowed({ "silver", "gold", "platinum" })
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    public Response submitJob(@Context UriInfo uriInfo, @PathParam("wsid") Long wsid, @FormParam("qty") String qty,
            @FormParam("renderer") String renderer)
            throws UnsupportedJobException, WorkspaceNotFoundException, WorkspaceManagerException,
            AccessDeniedException, AlreadyActiveJobException, MissingParameterException {
        Workspace ws = workspaceManager.get(wsid);
        jobManager.submit(ws, "invoice.generate", jobParams(qty, renderer));
        URI created = uriInfo.getBaseUriBuilder().path(WorkspaceResource.class).path(wsid.toString()).build();
        return Response.seeOther(created).build();
    }

    @POST
    @Path("/{wsid}/payslip/jobs")
    @RolesAllowed({ "silver", "gold", "platinum" })
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    public Response submitJobP(@Context UriInfo uriInfo, @PathParam("wsid") Long wsid, @FormParam("qty") String qty,
            @FormParam("renderer") String renderer)
            throws UnsupportedJobException, WorkspaceNotFoundException, WorkspaceManagerException,
            AccessDeniedException, AlreadyActiveJobException, MissingParameterException {
        Workspace ws = workspaceManager.get(wsid);
        jobManager.submit(ws, "payslip.generate", jobParams(qty, renderer));
        URI created = uriInfo.getBaseUriBuilder().path(WorkspaceResource.class).path(wsid.toString()).build();
        return Response.seeOther(created).build();
    }

    @POST
    @Path("/{wsid}/receipt/jobs")
    @RolesAllowed({ "silver", "gold", "platinum" })
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    public Response submitJobR(@Context UriInfo uriInfo, @PathParam("wsid") Long wsid, @FormParam("qty") String qty,
            @FormParam("renderer") String renderer)
            throws UnsupportedJobException, WorkspaceNotFoundException, WorkspaceManagerException,
            AccessDeniedException, AlreadyActiveJobException, MissingParameterException {
        Workspace ws = workspaceManager.get(wsid);
        jobManager.submit(ws, "receipt.generate", jobParams(qty, renderer));
        URI created = uriInfo.getBaseUriBuilder().path(WorkspaceResource.class).path(wsid.toString()).build();
        return Response.seeOther(created).build();
    }

    /** The workspace page. The job forms offer PDFium only when the server has the library. */
    private TemplateInstance workspacePage(Workspace ws) {
        return workspace.data("workspace", ws).data("pdfium", PageImage.pdfiumAvailable());
    }

    /** The parameters of a generation job: the number of documents, and the renderer of the page images. */
    private static Map<String, String> jobParams(String qty, String renderer) throws MissingParameterException {
        return Map.of("qty", validQty(qty), "renderer", validRenderer(renderer));
    }

    /** Returns qty if it is a whole number from 1 to MAX_QTY. */
    private static String validQty(String qty) throws MissingParameterException {
        if (qty != null && qty.trim().matches("[0-9]{1,5}")) {
            int value = Integer.parseInt(qty.trim());
            if (value >= 1 && value <= MAX_QTY) {
                return Integer.toString(value);
            }
        }
        throw new MissingParameterException("qty must be a whole number from 1 to " + MAX_QTY + ".");
    }

    /** Returns the renderer: pdfbox when the request has no renderer, or pdfium when the server has PDFium. */
    private static String validRenderer(String renderer) throws MissingParameterException {
        if (renderer == null || renderer.equals("pdfbox")) {
            return "pdfbox";
        }
        if (!renderer.equals("pdfium")) {
            throw new MissingParameterException("renderer must be pdfbox or pdfium.");
        }
        if (!PageImage.pdfiumAvailable()) {
            throw new MissingParameterException("PDFium is not available on this server. Use pdfbox.");
        }
        return renderer;
    }
}
