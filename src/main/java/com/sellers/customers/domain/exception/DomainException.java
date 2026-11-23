package com.sellers.customers.domain.exception;

/**
 * Base of every business error. Each subclass decides its own HTTP status,
 * so a single mapper can translate all of them (polymorphism, no instanceof).
 */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }

    public abstract int httpStatus();
}
