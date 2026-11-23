package com.sellers.customers.application;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.sellers.customers.domain.Customer;
import com.sellers.customers.domain.CustomerStatus;
import com.sellers.customers.domain.NoSaleStreak;
import com.sellers.customers.domain.NoSaleStreakCalculator;
import com.sellers.customers.domain.PhoneNumber;
import com.sellers.customers.domain.VisitDay;
import com.sellers.customers.domain.exception.CustomerNotFoundException;
import com.sellers.customers.domain.exception.DuplicatePhoneException;
import com.sellers.customers.infrastructure.CustomerRepository;
import com.sellers.customers.infrastructure.VisitRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceException;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CustomerService {

    @Inject
    private CustomerRepository customers;

    @Inject
    private VisitRepository visits;

    private final NoSaleStreakCalculator streakCalculator = new NoSaleStreakCalculator();

    public List<Customer> list(CustomerStatus status, int limit, int offset) {
        return customers.findAll(status, limit, offset);
    }

    public long count(CustomerStatus status) {
        return customers.count(status);
    }

    public Customer getById(long id) {
        return customers.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional
    public Customer create(String name, PhoneNumber phone, Set<VisitDay> visitDays) {
        ensurePhoneIsFree(phone, null);
        return saveCatchingDuplicate(Customer.create(name, phone, visitDays), phone);
    }

    @Transactional
    public Customer update(long id, String name, PhoneNumber phone, Set<VisitDay> visitDays) {
        Customer customer = getActive(id);
        ensurePhoneIsFree(phone, id);
        customer.replaceDetails(name, phone, visitDays);
        return saveCatchingDuplicate(customer, phone);
    }

    @Transactional
    public void deactivate(long id) {
        Customer customer = getActive(id);
        customer.deactivate();
        customers.save(customer);
    }

    public NoSaleStreak getNoSaleStreak(long id) {
        getById(id); 
        return streakCalculator.calculate(visits.findByCustomerOrderByDate(id));
    }

    private Customer getActive(long id) {
        Customer customer = getById(id);
        if (!customer.isActive()) {
            throw new CustomerNotFoundException(id);
        }
        return customer;
    }

    
    private void ensurePhoneIsFree(PhoneNumber phone, Long currentCustomerId) {
        Optional<Long> ownerId = customers.findIdByPhone(phone);
        if (ownerId.isPresent() && !ownerId.get().equals(currentCustomerId)) {
            throw new DuplicatePhoneException(phone, ownerId.get());
        }
    }

   
    private Customer saveCatchingDuplicate(Customer customer, PhoneNumber phone) {
        try {
            return customers.save(customer);
        } catch (PersistenceException e) {
            if (isConstraintViolation(e)) { //409
                throw new DuplicatePhoneException(phone);
            }
            throw e;
        }
    }

    private static boolean isConstraintViolation(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLIntegrityConstraintViolationException) {
                return true;
            }
        }
        return false;
    }
}
