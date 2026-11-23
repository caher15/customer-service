package com.sellers.customers.api.filter;

import com.sellers.customers.api.dto.ErrorResponse;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.ext.Provider;
import java.util.logging.Logger;

/**
 * Static Bearer token for this school project (in production this would be JWT / OAuth2).
 * PreMatching: runs before the path is matched, so a request without a token is 401
 * even if its id is invalid or its path does not exist.
 */
@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION)
public class AuthFilter implements ContainerRequestFilter {

    private static final Logger LOG = Logger.getLogger(AuthFilter.class.getName());
    private static final String DEV_TOKEN = "sellers-demo-token";
    private static final String BEARER_PREFIX = "Bearer ";

    private final String apiToken = resolveToken();

    @Override
    public void filter(ContainerRequestContext request) {
        if ("OPTIONS".equals(request.getMethod())) {
            return; // CORS preflight from the browser never carries the token
        }
        String header = request.getHeaderString(HttpHeaders.AUTHORIZATION);
        boolean valid = header != null
                && header.startsWith(BEARER_PREFIX)
                && header.substring(BEARER_PREFIX.length()).trim().equals(apiToken);
        if (!valid) {
            request.abortWith(new ErrorResponse(401, "Missing or invalid token").toResponse());
        }
    }

    /** Environment variable API_TOKEN, then JVM property -DAPI_TOKEN, then the development token. */
    private static String resolveToken() {
        String token = System.getenv("API_TOKEN");
        if (token == null || token.isBlank()) {
            token = System.getProperty("API_TOKEN");
        }
        if (token == null || token.isBlank()) {
            LOG.warning("API_TOKEN is not set, using the development token");
            return DEV_TOKEN;
        }
        return token.trim();
    }
}
