package com.mlops.application;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

import com.mlops.filter.LoggingFilter;
import com.mlops.resource.DiscoveryResource;
import com.mlops.resource.ModelResource;
import com.mlops.resource.WorkspaceResource;

import java.io.IOException;
import java.net.URI;
import java.util.logging.Logger;

/**
 * Entry point — bootstraps an embedded Grizzly HTTP server.
 * Run: java -jar mlops-api-1.0.0.jar
 * Server starts at: http://localhost:8080/api/v1
 */
public class Main {

    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());
    public static final String BASE_URI = "http://0.0.0.0:8080/";

    public static HttpServer startServer() {
        final ResourceConfig rc = new ResourceConfig()
                // Resources
                .register(DiscoveryResource.class)
                .register(WorkspaceResource.class)
                .register(ModelResource.class)
                // Exception mappers — register the package so all @Provider classes are picked up
                .packages("com.mlops.exception")
                // Filters
                .register(LoggingFilter.class)
                // JSON
                .register(JacksonFeature.class);

        // Set application path programmatically to match @ApplicationPath("/api/v1")
        rc.property("jersey.config.servlet.filter.contextPath", "/api/v1");

        return GrizzlyHttpServerFactory.createHttpServer(URI.create(BASE_URI), rc);
    }

    public static void main(String[] args) throws IOException {
        final HttpServer server = startServer();

        LOGGER.info("=======================================================");
        LOGGER.info("  MLOps API started at http://localhost:8080/api/v1");
        LOGGER.info("  Press ENTER to stop the server.");
        LOGGER.info("=======================================================");

        System.in.read();
        server.shutdownNow();
    }
}
