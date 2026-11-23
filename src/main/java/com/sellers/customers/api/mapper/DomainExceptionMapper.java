package com.sellers.customers.api.mapper;

import com.sellers.customers.api.dto.ErrorResponse;
import com.sellers.customers.domain.exception.DomainException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * One mapper for every business error. Polymorphism: each exception subclass
 * answers its own httpStatus(), so there is no instanceof chain here.
 */
@Provider
public class DomainExceptionMapper implements ExceptionMapper<DomainException> {

    @Override
    public Response toResponse(DomainException exception) {
        return new ErrorResponse(exception.httpStatus(), exception.getMessage()).toResponse();
    }
}
