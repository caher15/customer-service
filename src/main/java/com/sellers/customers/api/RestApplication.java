package com.sellers.customers.api;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/** Base path of every endpoint: /sellers-api/api/v1 */
@ApplicationPath("/api/v1")
public class RestApplication extends Application {
}
