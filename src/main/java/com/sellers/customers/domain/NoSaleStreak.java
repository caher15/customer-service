package com.sellers.customers.domain;

import java.time.LocalDate;

/**
 * Value object: result of the no-sale-streak algorithm.
 * from/to are the dates of the first and last visit of the streak, null when length is 0.
 */
public record NoSaleStreak(int length, LocalDate from, LocalDate to) {

    public static NoSaleStreak none() {
        return new NoSaleStreak(0, null, null);
    }
}
