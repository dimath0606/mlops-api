package com.mlops.resource;

import com.mlops.exception.ModelDeprecatedException;
import com.mlops.exception.ResourceNotFoundException;
import com.mlops.model.DataStore;
import com.mlops.model.EvaluationMetric;
import com.mlops.model.MachineLearningModel;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;
import java.util.UUID;

/**
 * Sub-resource for evaluation metrics belonging to a specific model.
 * Path: /api/v1/models/{modelId}/metrics
 *
 * This class is instantiated by a sub-resource locator in ModelResource,
 * so it carries NO @Path annotation of its own at the class level.
 */
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EvaluationMetricResource {

    private final String modelId;
    private final DataStore store = DataStore.getInstance();

    public EvaluationMetricResource(String modelId) {
        this.modelId = modelId;
    }

    // ── GET /api/v1/models/{modelId}/metrics ─────────────────────────────────
    @GET
    public Response getMetrics() {
        MachineLearningModel model = store.getModel(modelId);
        if (model == null) {
            throw new ResourceNotFoundException("Model '" + modelId + "' not found.");
        }

        List<EvaluationMetric> list = store.getMetricsForModel(modelId);
        return Response.ok(list).build();
    }

    // ── POST /api/v1/models/{modelId}/metrics ────────────────────────────────
    @POST
    public Response addMetric(EvaluationMetric incoming) {
        MachineLearningModel model = store.getModel(modelId);
        if (model == null) {
            throw new ResourceNotFoundException("Model '" + modelId + "' not found.");
        }

        // Business rule: DEPRECATED models cannot accept new metrics
        if ("DEPRECATED".equalsIgnoreCase(model.getStatus())) {
            throw new ModelDeprecatedException(modelId);
        }

        // Assign a server-generated UUID and current timestamp
        EvaluationMetric metric = new EvaluationMetric(
                UUID.randomUUID().toString(),
                System.currentTimeMillis(),
                incoming.getAccuracyScore()
        );

        store.addMetric(modelId, metric);

        // Side-effect: update parent model's latestAccuracy
        model.setLatestAccuracy(metric.getAccuracyScore());

        return Response.status(Response.Status.CREATED).entity(metric).build();
    }
}
