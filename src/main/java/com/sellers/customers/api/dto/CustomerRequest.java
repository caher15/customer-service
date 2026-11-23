package com.sellers.customers.api.dto;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.sellers.customers.domain.Customer;
import com.sellers.customers.domain.VisitDay;
import com.sellers.customers.domain.exception.InvalidCustomerDataException;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CustomerRequest {

    @NotBlank(message = "name is required")
    @Size(max = Customer.MAX_NAME_LENGTH, message = "name must be at most 150 characters")
    public String name;

    @NotBlank(message = "phone is required")
    public String phone;

    @NotEmpty(message = "visitDays must contain at least one day")
    public List<@NotNull(message = "visitDays must not contain null")
                @Pattern(regexp = "MON|TUE|WED|THU|FRI|SAT", message = "${validatedValue} is not a valid visit day")
                String> visitDays;

    public Set<VisitDay> toVisitDays() {
        Set<VisitDay> days = EnumSet.noneOf(VisitDay.class);
        for (String day : visitDays) {
            if (!days.add(VisitDay.valueOf(day))) {
                throw new InvalidCustomerDataException("visitDays must not contain duplicates (" + day + ")");
            }
        }
        return days;
    }
}
