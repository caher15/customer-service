package com.sellers.customers.api.dto;

import com.sellers.customers.domain.Customer;
import com.sellers.customers.domain.VisitDay;
import com.sellers.customers.domain.exception.InvalidCustomerDataException;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Body of POST and PUT. Bean Validation checks the shape; the domain checks the business rules.
 * visitDays is a List of String (not a Set of VisitDay) so unknown values and duplicates
 * can be reported, instead of failing as a JSON parse error or being silently dropped.
 */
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

    /** Called after Bean Validation, so every value is a valid VisitDay name. */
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
