package com.sellers.customers.domain.exception;

public class InvalidCustomerDataException extends DomainException {

    public InvalidCustomerDataException(String message) {
        super(message);
    }

    @Override
    public int httpStatus() {
        return 400;
    }
}
