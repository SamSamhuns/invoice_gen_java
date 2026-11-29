package com.ssdgen.generator.api;

import com.ssdgen.generator.job.AlreadyActiveJobException;
import com.ssdgen.generator.job.MissingParameterException;
import com.ssdgen.generator.security.AccessDeniedException;
import com.ssdgen.generator.workspace.WorkspaceNotFoundException;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Gives the expected errors of the API their HTTP status and a short text (WEB-3). Without these mappers, the
 * response is HTTP 500 with the exception text, and in dev mode with the stack trace.
 */
public final class ErrorMappers {

    private ErrorMappers() {
    }

    static Response text(Status status, String message) {
        return Response.status(status).type("text/plain;charset=UTF-8").entity(message + "\n").build();
    }

    @Provider
    public static class AccessDenied implements ExceptionMapper<AccessDeniedException> {
        @Override
        public Response toResponse(AccessDeniedException e) {
            return text(Status.FORBIDDEN, "Access denied. You can use only your own workspace.");
        }
    }

    /** A workspace or a file that does not exist, or a file name that is not in the workspace (SEC-1). */
    @Provider
    public static class NotFound implements ExceptionMapper<WorkspaceNotFoundException> {
        @Override
        public Response toResponse(WorkspaceNotFoundException e) {
            return text(Status.NOT_FOUND, "Not found.");
        }
    }

    @Provider
    public static class JobAlreadyActive implements ExceptionMapper<AlreadyActiveJobException> {
        @Override
        public Response toResponse(AlreadyActiveJobException e) {
            return text(Status.CONFLICT, "A job is active in this workspace. Wait until it ends, then submit again.");
        }
    }

    @Provider
    public static class BadParameter implements ExceptionMapper<MissingParameterException> {
        @Override
        public Response toResponse(MissingParameterException e) {
            return text(Status.BAD_REQUEST, e.getMessage());
        }
    }
}
