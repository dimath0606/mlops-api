package com.mlops.resource;

import com.mlops.exception.LinkedWorkspaceNotFoundException;
import com.mlops.exception.ResourceNotFoundException;
import com.mlops.model.DataStore;
import com.mlops.model.MachineLearningModel;
import com.mlops.model.MLWorkspace;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resource class for /api/v1/models
 */
@Path("/models")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ModelResource {

    private final DataStore store = DataStore.getInstance();

    // ── GET /api/v1/models  (with optional ?status= filter) ──────────────────
    @GET
    public Response getAllModels(@QueryParam("status") String status) {
        List<MachineLearningModel> result = new ArrayList<>(store.getModels().values());

        if (status != null && !status.isEmpty()) {
            List<MachineLearningModel> filtered = new ArrayList<>();
            for (MachineLearningModel m : result) {
                if (status.equalsIgnoreCase(m.getStatus())) {
                    filtered.add(m);
                }
            }
            result = filtered;
        }

        return Response.ok(result).build();
    }

    // ── GET /api/v1/models/{modelId} ─────────────────────────────────────────
    @GET
    @Path("/{modelId}")
    public Response getModel(@PathParam("modelId") String modelId) {
        MachineLearningModel model = store.getModel(modelId);
        if (model == null) {
            throw new ResourceNotFoundException("Model '" + modelId + "' not found.");
        }
        return Response.ok(model).build();
    }

    // ── POST /api/v1/models ──────────────────────────────────────────────────
    @POST
    public Response createModel(MachineLearningModel incoming) {
        // Validate that the referenced workspace exists
        MLWorkspace workspace = store.getWorkspace(incoming.getWorkspaceId());
        if (workspace == null) {
            throw new LinkedWorkspaceNotFoundException(incoming.getWorkspaceId());
        }

        // Server generates the ID — never trust the client's id field
        String generatedId = "MOD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        incoming.setId(generatedId);

        store.putModel(incoming);

        // Keep workspace's modelIds in sync
        workspace.getModelIds().add(generatedId);

        return Response.status(Response.Status.CREATED).entity(incoming).build();
    }

    // ── Sub-resource locator: /api/v1/models/{modelId}/metrics ───────────────
    @Path("/{modelId}/metrics")
    public EvaluationMetricResource getMetricResource(@PathParam("modelId") String modelId) {
        // Just returns the sub-resource instance; JAX-RS dispatches from here
        return new EvaluationMetricResource(modelId);
    }
}
