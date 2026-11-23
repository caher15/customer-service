package com.sellers.customers.domain.exception;

import com.sellers.customers.domain.PhoneNumber;

public class DuplicatePhoneException extends DomainException {

    public DuplicatePhoneException(PhoneNumber phone, long ownerId) {
        super("Phone " + phone.value() + " is already registered to customer " + ownerId);
    }

    public DuplicatePhoneException(PhoneNumber phone) {
        super("Phone " + phone.value() + " is already registered");
    }

    @Override
    public int httpStatus() {
        return 409;
    }
}
