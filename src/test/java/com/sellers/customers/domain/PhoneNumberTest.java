package com.sellers.customers.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import com.sellers.customers.domain.exception.InvalidPhoneNumberException;

class PhoneNumberTest {

    @Test
    void keepsDigitsOnly() {
        assertEquals("3312345678", new PhoneNumber("33 1234-5678").value());
        assertEquals("3312345678", new PhoneNumber("(33)1234 5678").value());
    }

    @Test
    void keepsTheLastTenDigits() {
        assertEquals("3312345678", new PhoneNumber("+52 33 1234 5678").value());
    }

    @Test
    void rejectsLessThanTenDigits() {
        assertThrows(InvalidPhoneNumberException.class, () -> new PhoneNumber("33 1234 567"));
    }

    @Test
    void rejectsNull() {
        assertThrows(InvalidPhoneNumberException.class, () -> new PhoneNumber(null));
    }

    @Test
    void isEqualByValue() {
        assertEquals(new PhoneNumber("33 1234 5678"), new PhoneNumber("3312345678"));
        assertEquals(new PhoneNumber("33 1234 5678").hashCode(), new PhoneNumber("3312345678").hashCode());
        assertNotEquals(new PhoneNumber("3312345678"), new PhoneNumber("3398765432"));
    }
}
