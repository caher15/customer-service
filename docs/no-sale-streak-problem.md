# Problem A. Longest No-Sale Streak

**time limit per test:** 1 second  
**memory limit per test:** 256 megabytes  
**input:** standard input  
**output:** standard output

---

Lupita runs a small grocery store in Guadalajara. Twice a week a seller from *Sellers System* stops at
her store with a van full of products. Every visit ends in one of two ways: either Lupita buys
something (**SALE**), or the seller leaves without selling anything (**NO_SALE**).

The sales manager is worried. When a store keeps saying "not today" visit after visit, the company
is usually losing that customer. So the manager wants to know the **longest run of consecutive
visits that ended without a sale**, and the dates on which that run started and ended.

You are given the customer's visits in chronological order. A *no-sale streak* is a block of one or
more consecutive visits whose outcome is `NO_SALE`. A `SALE` visit is never part of a streak; it
breaks the streak.

Find the length of the longest no-sale streak. If there are several streaks with the same maximum
length, report the **earliest** one.

## Input

The first line contains one integer *n* (1 ≤ *n* ≤ 2·10⁵): the number of visits.

Each of the next *n* lines describes one visit: a date in the format `YYYY-MM-DD` and the outcome,
which is either `SALE` or `NO_SALE`, separated by a space.

The visits are given in strictly increasing order of date.

## Output

On the first line print one integer *k*: the length of the longest no-sale streak.

If *k* > 0, print on the second line two dates: the date of the first visit and the date of the
last visit of that streak. If *k* = 0 (every visit was a sale), print nothing else.

## Examples

**input**
```
8
2026-11-02 SALE
2026-11-05 NO_SALE
2026-11-09 NO_SALE
2026-11-12 SALE
2026-11-16 NO_SALE
2026-11-19 NO_SALE
2026-11-23 NO_SALE
2026-11-26 SALE
```

**output**
```
3
2026-11-16 2026-11-23
```

**input**
```
5
2026-11-02 NO_SALE
2026-11-03 NO_SALE
2026-11-04 SALE
2026-11-05 NO_SALE
2026-11-06 NO_SALE
```

**output**
```
2
2026-11-02 2026-11-03
```

## Note

In the first example the outcomes are S N N S **N N N** S. There are two no-sale streaks: visits 2–3
(length 2) and visits 5–7 (length 3). The longest one starts on 2026-11-16 and ends on 2026-11-23.

In the second example the outcomes are **N N** S N N. Both streaks have length 2, so the answer is
the earliest one, which runs from 2026-11-02 to 2026-11-03.

If every visit were a `SALE`, the answer would be just `0`.

---

## Tutorial

This is the same idea as Codeforces **702A "Maximum Increase"**. That problem keeps a counter that
grows while `a[i] > a[i-1]` and resets to 1. Here the counter grows on `NO_SALE` and resets to **0**
on `SALE`, because a sale is not part of a no-sale streak.

Walk through the visits once and keep two counters:

- `current`: the length of the streak that ends at the current visit.
- `best`: the longest streak seen so far, together with where it starts and ends.

For each visit:

- **`SALE`**: the streak is broken, so set `current = 0`.
- **`NO_SALE`**:
  1. If `current == 0`, a new streak begins here, so remember its start.
  2. Then do `current++`.
  3. If `current > best`, this streak is the new best, so store its length, start and end.

The comparison is a strict `>`. A later streak of equal length never replaces the stored one, so
ties keep the earliest streak.

This is a **greedy** algorithm: it never looks back and it only keeps the best answer so far.

- **Time:** O(*n*), one pass over the visits.
- **Extra memory:** O(1), a few integers.
- **Counter type:** an `int` is enough, because a streak can never be longer than *n* ≤ 2·10⁵ and the
  answer is exact (no modulo).

In this project the algorithm is `NoSaleStreakCalculator.calculate(List<Visit>)`, and it is served at
`GET /customers/{id}/no-sale-streak`. The first example above is the real visit history of customer 1
in the seed data, and the second is the tie case of the unit tests.
