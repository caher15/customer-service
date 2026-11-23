package com.sellers.customers.domain;

import java.util.List;

public final class NoSaleStreakCalculator {

    public NoSaleStreak calculate(List<Visit> visitsByDate) {
        int current = 0, best = 0;
        int currentStart = 0, bestStart = -1, bestEnd = -1;

        for (int i = 0; i < visitsByDate.size(); i++) {
            if (visitsByDate.get(i).isSale()) {
                current = 0;                        
            } else {
                if (current == 0) currentStart = i; 
                current++;
                if (current > best) {    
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
