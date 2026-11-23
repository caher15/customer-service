package com.sellers.customers.domain;

import java.util.List;

/**
 * Longest run of consecutive NO_SALE visits. Greedy single pass, same pattern as
 * Codeforces 702A "Maximum Increase": a current counter and a best counter.
 * Time O(n), extra space O(1). An int is enough: the streak can never exceed the number of visits.
 */
public final class NoSaleStreakCalculator {

    /** @param visitsByDate the customer's visits sorted by date, oldest first */
    public NoSaleStreak calculate(List<Visit> visitsByDate) {
        int current = 0, best = 0;
        int currentStart = 0, bestStart = -1, bestEnd = -1;

        for (int i = 0; i < visitsByDate.size(); i++) {
            if (visitsByDate.get(i).isSale()) {
                current = 0;                        // a sale breaks the streak
            } else {
                if (current == 0) currentStart = i; // a new streak begins
                current++;
                if (current > best) {               // greedy: keep the best (strict > keeps the first on ties)
                    best = current;
                    bestStart = currentStart;
                    bestEnd = i;
                }
            }
        }
        if (best == 0) return NoSaleStreak.none();
        return new NoSaleStreak(best,
                visitsByDate.get(bestStart).getVisitDate(),
                visitsByDate.get(bestEnd).getVisitDate());
    }
}
