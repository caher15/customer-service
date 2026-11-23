package com.sellers.customers.domain;

import com.sellers.customers.domain.exception.InvalidPhoneNumberException;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record PhoneNumber(@Column(name = "phone", length = 10, nullable = false) String value) {

    private static final int LENGTH = 10;

    public PhoneNumber {
        String digits = value == null ? "" : value.replaceAll("\\D", "");
        if (digits.length() < LENGTH) {
            throw new InvalidPhoneNumberException("phone must have at least " + LENGTH + " digits");
        }
        value = digits.substring(digits.length() - LENGTH); 
    }
}
