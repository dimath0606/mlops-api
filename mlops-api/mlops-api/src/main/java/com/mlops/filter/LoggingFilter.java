package com.mlops.filter;

import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.ext.Provider;
import java.io.IOException;
import java.util.logging.Logger;

/**
 * Implements both ContainerRequestFilter and ContainerResponseFilter
 * to log every inbound request and outbound response.
 *
 * Metadata extracted:
 *  - From ContainerRequestContext : HTTP method, full request URI
 *  - From ContainerResponseContext: HTTP status code, Content-Type header
 */
@Provider
public class LoggingFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger LOGGER = Logger.getLogger(LoggingFilter.class.getName());

    // ── Inbound request ──────────────────────────────────────────────────────
    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        String method = requestContext.getMethod();
        String uri    = requestContext.getUriInfo().getRequestUri().toString();
        String accept = requestContext.getHeaderString("Accept");

        LOGGER.info(String.format("[REQUEST]  %s %s  (Accept: %s)", method, uri, accept));
    }

    // ── Outbound response ────────────────────────────────────────────────────
    @Override
    public void filter(ContainerRequestContext requestContext,
                       ContainerResponseContext responseContext) throws IOException {

        int    status      = responseContext.getStatus();
        String method      = requestContext.getMethod();
        String uri         = requestContext.getUriInfo().getRequestUri().toString();
        Object contentType = responseContext.getHeaders().getFirst("Content-Type");

        LOGGER.info(String.format("[RESPONSE] %s %s  -> %d  (Content-Type: %s)",
                method, uri, status, contentType));
    }
}
