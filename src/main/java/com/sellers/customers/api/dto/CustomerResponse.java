package com.sellers.customers.api.dto;

import com.sellers.customers.domain.Customer;
import com.sellers.customers.domain.CustomerStatus;
import com.sellers.customers.domain.VisitDay;
import jakarta.json.bind.annotation.JsonbPropertyOrder;
import java.time.Instant;
import java.util.List;

@JsonbPropertyOrder({"id", "name", "phone", "visitDays", "status", "createdAt"})
public record CustomerResponse(Long id, String name, String phone, List<VisitDay> visitDays,
                               CustomerStatus status, Instant createdAt) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getName(),
                customer.getPhone().value(),
                List.copyOf(customer.getVisitDays()), // already sorted MON..SAT
                customer.getStatus(),
                customer.getCreatedAt());
    }
}
