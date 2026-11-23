package com.sellers.customers.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** A seller's visit to a customer. Read-only in this project (loaded by the seed script). */
@Entity
@Table(name = "visit")
public class Visit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "visit_date", nullable = false)
    private LocalDate visitDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private VisitOutcome outcome;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /** Required by JPA only. */
    protected Visit() {
    }

    public Visit(Customer customer, LocalDate visitDate, VisitOutcome outcome, BigDecimal amount) {
        this.customer = Objects.requireNonNull(customer, "customer");
        this.visitDate = Objects.requireNonNull(visitDate, "visitDate");
        this.outcome = Objects.requireNonNull(outcome, "outcome");
        this.amount = outcome == VisitOutcome.SALE ? Objects.requireNonNull(amount, "amount") : BigDecimal.ZERO;
    }

    public boolean isSale() {
        return outcome == VisitOutcome.SALE;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getVisitDate() {
        return visitDate;
    }

    public VisitOutcome getOutcome() {
        return outcome;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
