package com.sellers.customers.api.mapper;

import com.sellers.customers.api.dto.ErrorResponse;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Errors raised by JAX-RS itself (unknown path, 405, 415, unreadable body...) keep their status. */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Override
    public Response toResponse(WebApplicationException exception) {
        int status = exception.getResponse().getStatus();
        String message = status == 400 ? MalformedJsonMapper.MESSAGE : exception.getMessage();
        return new ErrorResponse(status, message).toResponse();
    }
}
