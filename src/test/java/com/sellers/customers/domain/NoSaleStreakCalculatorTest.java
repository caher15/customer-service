package com.sellers.customers.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The six cases of main-spec.md §8.4. */
class NoSaleStreakCalculatorTest {

    private static final LocalDate FIRST_DAY = LocalDate.of(2026, 11, 2);
    private static final Customer CUSTOMER =
            Customer.create("Abarrotes Lupita", new PhoneNumber("3312345678"), Set.of(VisitDay.MON));

    private final NoSaleStreakCalculator calculator = new NoSaleStreakCalculator();

    @Test
    void example() {
        NoSaleStreak streak = calculator.calculate(visits("SNNSNNNS"));

        assertEquals(new NoSaleStreak(3, day(5), day(7)), streak);
    }

    @Test
    void noVisits() {
        assertEquals(NoSaleStreak.none(), calculator.calculate(List.of()));
    }

    @Test
    void allSales() {
        assertEquals(NoSaleStreak.none(), calculator.calculate(visits("SSS")));
    }

    @Test
    void allNoSales() {
        assertEquals(new NoSaleStreak(4, day(1), day(4)), calculator.calculate(visits("NNNN")));
    }

    @Test
    void streakAtTheEnd() {
        assertEquals(new NoSaleStreak(2, day(2), day(3)), calculator.calculate(visits("SNN")));
    }

    @Test
    void tieKeepsTheFirstStreak() {
        assertEquals(new NoSaleStreak(2, day(1), day(2)), calculator.calculate(visits("NNSNN")));
    }

    /** "SNN" = visit 1 SALE, visits 2 and 3 NO_SALE, one day apart. */
    private static List<Visit> visits(String outcomes) {
        List<Visit> visits = new ArrayList<>();
        for (int i = 0; i < outcomes.length(); i++) {
            VisitOutcome outcome = outcomes.charAt(i) == 'S' ? VisitOutcome.SALE : VisitOutcome.NO_SALE;
            visits.add(new Visit(CUSTOMER, day(i + 1), outcome, new BigDecimal("150.00")));
        }
        return visits;
    }

    /** Date of the n-th visit (1-based). */
    private static LocalDate day(int n) {
        return FIRST_DAY.plusDays(n - 1);
    }
}
