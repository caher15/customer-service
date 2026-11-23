package com.sellers.customers.api.dto;

import java.util.List;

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
