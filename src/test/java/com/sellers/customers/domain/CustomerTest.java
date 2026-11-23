package com.sellers.customers.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sellers.customers.domain.exception.InvalidCustomerDataException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CustomerTest {

    private static final PhoneNumber PHONE = new PhoneNumber("3312345678");

    @Test
    void createStartsActiveWithTrimmedName() {
        Customer customer = Customer.create("  Abarrotes Lupita ", PHONE, Set.of(VisitDay.MON));

        assertTrue(customer.isActive());
        assertEquals(CustomerStatus.ACTIVE, customer.getStatus());
        assertEquals("Abarrotes Lupita", customer.getName());
        assertNotNull(customer.getCreatedAt());
    }

    @Test
    void visitDaysAreSortedMondayToSaturday() {
        Customer customer = Customer.create("Lupita", PHONE, Set.of(VisitDay.SAT, VisitDay.MON, VisitDay.THU));

        assertEquals(List.of(VisitDay.MON, VisitDay.THU, VisitDay.SAT), List.copyOf(customer.getVisitDays()));
    }

    @Test
    void rejectsEmptyVisitDays() {
        assertThrows(InvalidCustomerDataException.class, () -> Customer.create("Lupita", PHONE, Set.of()));
    }

    @Test
    void rejectsBlankName() {
        assertThrows(InvalidCustomerDataException.class, () -> Customer.create("   ", PHONE, Set.of(VisitDay.MON)));
    }

    @Test
    void rejectsNameLongerThan150() {
        String longName = "a".repeat(Customer.MAX_NAME_LENGTH + 1);
        assertThrows(InvalidCustomerDataException.class, () -> Customer.create(longName, PHONE, Set.of(VisitDay.MON)));
    }

    @Test
    void replaceDetailsReplacesAllFields() {
        Customer customer = Customer.create("Lupita", PHONE, Set.of(VisitDay.MON));
        PhoneNumber newPhone = new PhoneNumber("3398765432");

        customer.replaceDetails("Lupita 2", newPhone, Set.of(VisitDay.FRI));

        assertEquals("Lupita 2", customer.getName());
        assertEquals(newPhone, customer.getPhone());
        assertEquals(Set.of(VisitDay.FRI), customer.getVisitDays());
    }

    @Test
    void replaceDetailsValidatesLikeCreate() {
        Customer customer = Customer.create("Lupita", PHONE, Set.of(VisitDay.MON));

        assertThrows(InvalidCustomerDataException.class, () -> customer.replaceDetails("", PHONE, Set.of(VisitDay.MON)));
        assertEquals("Lupita", customer.getName()); // unchanged after a failed replace
    }

    @Test
    void deactivateMakesCustomerInactive() {
        Customer customer = Customer.create("Lupita", PHONE, Set.of(VisitDay.MON));

        customer.deactivate();

        assertFalse(customer.isActive());
        assertEquals(CustomerStatus.INACTIVE, customer.getStatus());
    }
}
