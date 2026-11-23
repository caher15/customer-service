package com.sellers.customers.domain;

import com.sellers.customers.domain.exception.InvalidPhoneNumberException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Value object: a phone number is defined only by its value, it has no identity.
 * A record is immutable and gets equals/hashCode by value for free.
 * "33 1234-5678" and "(33)1234 5678" both become "3312345678".
 */
@Embeddable
public record PhoneNumber(@Column(name = "phone", length = 10, nullable = false) String value) {

    private static final int LENGTH = 10;

    public PhoneNumber {
        String digits = value == null ? "" : value.replaceAll("\\D", "");
        if (digits.length() < LENGTH) {
            throw new InvalidPhoneNumberException("phone must have at least " + LENGTH + " digits");
        }
        value = digits.substring(digits.length() - LENGTH); // keep the last 10 (drops a +52 prefix)
    }
}
