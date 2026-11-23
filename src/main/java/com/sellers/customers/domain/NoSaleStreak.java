package com.sellers.customers.domain;

import java.time.LocalDate;

public record NoSaleStreak(int length, LocalDate from, LocalDate to) {

    public static NoSaleStreak none() {
        return new NoSaleStreak(0, null, null);
    }
}
