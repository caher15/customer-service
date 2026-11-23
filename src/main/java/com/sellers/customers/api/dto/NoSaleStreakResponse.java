package com.sellers.customers.api.dto;

import java.time.LocalDate;

import com.sellers.customers.domain.NoSaleStreak;

import jakarta.json.bind.annotation.JsonbNillable;
import jakarta.json.bind.annotation.JsonbPropertyOrder;
@JsonbNillable
@JsonbPropertyOrder({"customerId", "longestStreak", "from", "to"})
public record NoSaleStreakResponse(long customerId, int longestStreak, LocalDate from, LocalDate to) {

    public static NoSaleStreakResponse from(long customerId, NoSaleStreak streak) {
        return new NoSaleStreakResponse(customerId, streak.length(), streak.from(), streak.to());
    }
}
