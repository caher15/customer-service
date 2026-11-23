package com.sellers.customers.infrastructure;

import com.sellers.customers.domain.Customer;
import com.sellers.customers.domain.CustomerStatus;
import com.sellers.customers.domain.PhoneNumber;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class CustomerRepository {

    @PersistenceContext(unitName = "sellersPU")
    private EntityManager em;

    /** A null status means "all customers". */
    public List<Customer> findAll(CustomerStatus status, int limit, int offset) {
        String jpql = "SELECT c FROM Customer c" + statusFilter(status) + " ORDER BY c.id";
        TypedQuery<Customer> query = em.createQuery(jpql, Customer.class);
        if (status != null) {
            query.setParameter("status", status);
        }
        return query.setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    public long count(CustomerStatus status) {
        TypedQuery<Long> query = em.createQuery("SELECT COUNT(c) FROM Customer c" + statusFilter(status), Long.class);
        if (status != null) {
            query.setParameter("status", status);
        }
        return query.getSingleResult();
    }

    private static String statusFilter(CustomerStatus status) {
        return status == null ? "" : " WHERE c.status = :status";
    }

    public Optional<Customer> findById(long id) {
        return Optional.ofNullable(em.find(Customer.class, id));
    }

    /** Id of the customer that owns this phone, if any. */
    public Optional<Long> findIdByPhone(PhoneNumber phone) {
        return em.createQuery("SELECT c.id FROM Customer c WHERE c.phone.value = :phone", Long.class)
                .setParameter("phone", phone.value())
                .getResultStream()
                .findFirst();
    }

    /** Flushes right away so a unique-constraint violation is raised here, inside the service. */
    public Customer save(Customer customer) {
        if (customer.getId() == null) {
            em.persist(customer);
        } else {
            customer = em.merge(customer);
        }
        em.flush();
        return customer;
    }
}
