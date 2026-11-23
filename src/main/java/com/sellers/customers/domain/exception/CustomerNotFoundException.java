package com.sellers.customers.domain.exception;

public class CustomerNotFoundException extends DomainException {

    public CustomerNotFoundException(long customerId) {
        super("Customer " + customerId + " not found");
    }

    @Override
    public int httpStatus() {
        return 404;
    }
}
