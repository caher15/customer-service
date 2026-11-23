package com.sellers.customers.api.dto;

import com.sellers.customers.domain.NoSaleStreak;
import jakarta.json.bind.annotation.JsonbNillable;
import jakarta.json.bind.annotation.JsonbPropertyOrder;
import java.time.LocalDate;

/** JsonbNillable: "from" and "to" are sent as null (not omitted) when there is no streak. */
@JsonbNillable
@JsonbPropertyOrder({"customerId", "longestStreak", "from", "to"})
public record NoSaleStreakResponse(long customerId, int longestStreak, LocalDate from, LocalDate to) {

    public static NoSaleStreakResponse from(long customerId, NoSaleStreak streak) {
        return new NoSaleStreakResponse(customerId, streak.length(), streak.from(), streak.to());
    }
}
