package com.sellers.customers.api.dto;

import java.util.List;

/** ErrorResponse plus one entry per invalid field (mirrors allOf in openapi.yaml). */
public class ValidationErrorResponse extends ErrorResponse {

    public record Violation(String field, String message) {
    }

    private final List<Violation> violations;

    public ValidationErrorResponse(String message, List<Violation> violations) {
        super(400, message);
        this.violations = violations;
    }

    public List<Violation> getViolations() {
        return violations;
    }
}
