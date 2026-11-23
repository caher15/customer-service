package com.sellers.customers.domain;

import com.sellers.customers.domain.exception.InvalidCustomerDataException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Aggregate root. There are no setters: state only changes through the
 * business methods, which always validate first (encapsulation).
 */
@Entity
@Table(name = "customer")
public class Customer {

    public static final int MAX_NAME_LENGTH = 150;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Embedded
    private PhoneNumber phone;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "customer_visit_day", joinColumns = @JoinColumn(name = "customer_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "visit_day", length = 3)
    private Set<VisitDay> visitDays = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CustomerStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** 1:N relationship of the ER diagram. Lazy and never exposed in JSON. */
    @OneToMany(mappedBy = "customer", fetch = FetchType.LAZY)
    private List<Visit> visits = new ArrayList<>();

    /** Required by JPA only. */
    protected Customer() {
    }

    public static Customer create(String name, PhoneNumber phone, Set<VisitDay> visitDays) {
        Customer customer = new Customer();
        customer.applyDetails(name, phone, visitDays);
        customer.status = CustomerStatus.ACTIVE;
        customer.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS); // DATETIME(6)
        return customer;
    }

    /** PUT semantics: the three fields are replaced together, with the same rules as create. */
    public void replaceDetails(String name, PhoneNumber phone, Set<VisitDay> visitDays) {
        applyDetails(name, phone, visitDays);
    }

    /** Soft delete: the customer is kept because its visits must keep their history. */
    public void deactivate() {
        status = CustomerStatus.INACTIVE;
    }

    public boolean isActive() {
        return status == CustomerStatus.ACTIVE;
    }

    private void applyDetails(String name, PhoneNumber phone, Set<VisitDay> visitDays) {
        if (name == null || name.isBlank()) {
            throw new InvalidCustomerDataException("name is required");
        }
        String trimmedName = name.trim();
        if (trimmedName.length() > MAX_NAME_LENGTH) {
            throw new InvalidCustomerDataException("name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        if (phone == null) {
            throw new InvalidCustomerDataException("phone is required");
        }
        if (visitDays == null || visitDays.isEmpty()) {
            throw new InvalidCustomerDataException("visitDays must contain at least one day");
        }
        this.name = trimmedName;
        this.phone = phone;
        this.visitDays.clear();
        this.visitDays.addAll(visitDays);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public PhoneNumber getPhone() {
        return phone;
    }

    /** Read-only copy sorted MON to SAT (enum order). */
    public SortedSet<VisitDay> getVisitDays() {
        return Collections.unmodifiableSortedSet(new TreeSet<>(visitDays));
    }

    public CustomerStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
