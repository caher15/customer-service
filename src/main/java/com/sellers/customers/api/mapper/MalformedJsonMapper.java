package com.sellers.customers.api.mapper;

import com.sellers.customers.api.dto.ErrorResponse;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Broken JSON or a wrong field type fails while reading the body: that is the client's fault, 400. */
@Provider
public class MalformedJsonMapper implements ExceptionMapper<ProcessingException> {

    static final String MESSAGE = "Request body is not valid JSON or a field has the wrong type";

    @Override
    public Response toResponse(ProcessingException exception) {
        return new ErrorResponse(400, MESSAGE).toResponse();
    }
}
