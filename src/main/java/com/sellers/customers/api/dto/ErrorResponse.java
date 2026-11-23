package com.sellers.customers.api.dto;

import jakarta.json.bind.annotation.JsonbPropertyOrder;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Single error format for every 4XX and 5XX response. */
@JsonbPropertyOrder({"status", "error", "message", "timestamp"})
public class ErrorResponse {

    private final int status;
    private final String error;
    private final String message;
    private final Instant timestamp = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    public ErrorResponse(int status, String message) {
        this.status = status;
        this.error = Response.Status.fromStatusCode(status) != null
                ? Response.Status.fromStatusCode(status).getReasonPhrase()
                : "Error";
        this.message = message;
    }

    /** Wraps this body in a JSON HTTP response with the same status. */
    public Response toResponse() {
        return Response.status(status).type(MediaType.APPLICATION_JSON_TYPE).entity(this).build();
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
