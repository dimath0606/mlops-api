package com.mlops.application;

import com.mlops.filter.LoggingFilter;
import com.mlops.resource.DiscoveryResource;
import com.mlops.resource.ModelResource;
import com.mlops.resource.WorkspaceResource;
import org.glassfish.jersey.jackson.JacksonFeature;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;
import java.util.HashSet;
import java.util.Set;

/**
 * JAX-RS Application entry point.
 * All API endpoints are versioned under /api/v1
 */
@ApplicationPath("/api/v1")
public class MLOpsApplication extends Application {

    @Override
    public Set<Class<?>> getClasses() {
        Set<Class<?>> classes = new HashSet<>();

        // Resources
        classes.add(DiscoveryResource.class);
        classes.add(WorkspaceResource.class);
        classes.add(ModelResource.class);

        // Filters
        classes.add(LoggingFilter.class);

        // JSON support
        classes.add(JacksonFeature.class);

        return classes;
    }
}
