package com.sellers.customers.domain.exception;

/** Inherits the 400 status from InvalidCustomerDataException. */
public class InvalidPhoneNumberException extends InvalidCustomerDataException {

    public InvalidPhoneNumberException(String message) {
        super(message);
    }
}
