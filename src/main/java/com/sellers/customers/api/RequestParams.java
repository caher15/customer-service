package com.sellers.customers.api;

import com.sellers.customers.domain.CustomerStatus;
import com.sellers.customers.domain.exception.InvalidCustomerDataException;

/**
 * Parses path and query parameters that arrive as String.
 * Why String: if JAX-RS converted "abc" to a Long itself, it would answer 404 instead of 400.
 */
final class RequestParams {

    static final int DEFAULT_LIMIT = 20;
    static final int MAX_LIMIT = 100;

    private RequestParams() {
    }

    static long parseId(String raw) {
        long id = parseLong(raw, "id must be a positive integer");
        if (id < 1) {
            throw new InvalidCustomerDataException("id must be a positive integer");
        }
        return id;
    }

    static int parseLimit(String raw) {
        if (raw == null) {
            return DEFAULT_LIMIT;
        }
        long limit = parseLong(raw, "limit must be between 1 and " + MAX_LIMIT);
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new InvalidCustomerDataException("limit must be between 1 and " + MAX_LIMIT);
        }
        return (int) limit;
    }

    static int parseOffset(String raw) {
        if (raw == null) {
            return 0;
        }
        long offset = parseLong(raw, "offset must be 0 or greater");
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            throw new InvalidCustomerDataException("offset must be 0 or greater");
        }
        return (int) offset;
    }

    /** No status means "all customers". */
    static CustomerStatus parseStatus(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return CustomerStatus.valueOf(raw);
        } catch (IllegalArgumentException e) {
            throw new InvalidCustomerDataException("status must be ACTIVE or INACTIVE");
        }
    }

    private static long parseLong(String raw, String errorMessage) {
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            throw new InvalidCustomerDataException(errorMessage);
        }
    }
}
