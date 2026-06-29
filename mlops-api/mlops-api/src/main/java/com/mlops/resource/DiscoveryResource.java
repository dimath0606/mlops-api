package com.mlops.resource;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.Map;

/**
 * Discovery endpoint — GET /api/v1
 * Returns API metadata: version, contact, and resource map.
 */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class DiscoveryResource {

    @GET
    public Response discover() {
        Map<String, Object> response = new HashMap<>();

        // Versioning
        response.put("apiVersion", "1.0.0");
        response.put("name", "MLOps Pipeline Management API");
        response.put("description",
                "RESTful API for managing ML Workspaces and Models in a cloud-native environment.");

        // Admin contact
        Map<String, String> contact = new HashMap<>();
        contact.put("name", "MLOps Admin");
        contact.put("email", "admin@mlops-lab.com");
        response.put("contact", contact);

        // Resource collection map
        Map<String, String> resources = new HashMap<>();
        resources.put("workspaces", "/api/v1/workspaces");
        resources.put("models",     "/api/v1/models");
        response.put("resources", resources);

        response.put("timestamp", System.currentTimeMillis());

        return Response.ok(response).build();
    }
}
