package com.mlops.resource;

import com.mlops.exception.ResourceNotFoundException;
import com.mlops.exception.WorkspaceNotEmptyException;
import com.mlops.model.DataStore;
import com.mlops.model.MLWorkspace;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.List;

/**
 * Resource class for /api/v1/workspaces
 */
@Path("/workspaces")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class WorkspaceResource {

    private final DataStore store = DataStore.getInstance();

    // ── GET /api/v1/workspaces ───────────────────────────────────────────────
    @GET
    public Response getAllWorkspaces() {
        List<MLWorkspace> list = new ArrayList<>(store.getWorkspaces().values());
        return Response
                .ok(list)
                .header("Cache-Control", "max-age=60, must-revalidate")
                .build();
    }

    // ── GET /api/v1/workspaces/{workspaceId} ─────────────────────────────────
    @GET
    @Path("/{workspaceId}")
    public Response getWorkspace(@PathParam("workspaceId") String workspaceId) {
        MLWorkspace ws = store.getWorkspace(workspaceId);
        if (ws == null) {
            throw new ResourceNotFoundException("Workspace '" + workspaceId + "' not found.");
        }
        return Response.ok(ws).build();
    }

    // ── HEAD /api/v1/workspaces/{workspaceId} — check existence, no body ─────
    @HEAD
    @Path("/{workspaceId}")
    public Response checkWorkspaceExists(@PathParam("workspaceId") String workspaceId) {
        MLWorkspace ws = store.getWorkspace(workspaceId);
        if (ws == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok().build();
    }

    // ── POST /api/v1/workspaces ──────────────────────────────────────────────
    @POST
    public Response createWorkspace(MLWorkspace incoming) {
        if (incoming.getId() == null || incoming.getId().isEmpty()) {
            return Response
                    .status(Response.Status.BAD_REQUEST)
                    .entity(errorBody(400, "Bad Request", "Field 'id' is required."))
                    .build();
        }

        if (store.getWorkspace(incoming.getId()) != null) {
            return Response
                    .status(Response.Status.CONFLICT)
                    .entity(errorBody(409, "Conflict",
                            "Workspace with id '" + incoming.getId() + "' already exists."))
                    .build();
        }

        store.putWorkspace(incoming);
        return Response.status(Response.Status.CREATED).entity(incoming).build();
    }

    // ── DELETE /api/v1/workspaces/{workspaceId} ──────────────────────────────
    @DELETE
    @Path("/{workspaceId}")
    public Response deleteWorkspace(@PathParam("workspaceId") String workspaceId) {
        MLWorkspace ws = store.getWorkspace(workspaceId);
        if (ws == null) {
            throw new ResourceNotFoundException("Workspace '" + workspaceId + "' not found.");
        }

        // Business rule: cannot delete a workspace that still has models
        if (!ws.getModelIds().isEmpty()) {
            throw new WorkspaceNotEmptyException(workspaceId);
        }

        store.deleteWorkspace(workspaceId);
        return Response.noContent().build();   // 204 No Content
    }

    // ── Helper ───────────────────────────────────────────────────────────────
    private java.util.Map<String, Object> errorBody(int status, String error, String message) {
        java.util.Map<String, Object> body = new java.util.HashMap<>();
        body.put("status", status);
        body.put("error", error);
        body.put("message", message);
        body.put("timestamp", System.currentTimeMillis());
        return body;
    }
}
