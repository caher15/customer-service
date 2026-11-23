package com.sellers.customers.api.dto;

import jakarta.json.bind.annotation.JsonbPropertyOrder;
import java.util.List;

@JsonbPropertyOrder({"items", "total", "limit", "offset"})
public record CustomerPage(List<CustomerResponse> items, long total, int limit, int offset) {
}
