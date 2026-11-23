package com.sellers.customers.api.mapper;

import com.sellers.customers.api.dto.ValidationErrorResponse;
import com.sellers.customers.api.dto.ValidationErrorResponse.Violation;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.Comparator;
import java.util.List;

/** Bean Validation failures on the request body: 400 with one violation per field. */
@Provider
public class ValidationExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    @Override
    public Response toResponse(ConstraintViolationException exception) {
        List<Violation> violations = exception.getConstraintViolations().stream()
                .map(v -> new Violation(fieldName(v), v.getMessage()))
                .sorted(Comparator.comparing(Violation::field))
                .toList();
        return new ValidationErrorResponse("Customer data is invalid", violations).toResponse();
    }

    /** "create.body.visitDays[0].<list element>" becomes "visitDays"; a missing body becomes "body". */
    private static String fieldName(ConstraintViolation<?> violation) {
        for (Path.Node node : violation.getPropertyPath()) {
            if (node.getKind() == ElementKind.PROPERTY) {
                return node.getName();
            }
        }
        return "body";
    }
}
