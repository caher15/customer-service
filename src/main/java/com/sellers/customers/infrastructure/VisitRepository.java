package com.sellers.customers.infrastructure;

import com.sellers.customers.domain.Visit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@ApplicationScoped
public class VisitRepository {

    @PersistenceContext(unitName = "sellersPU")
    private EntityManager em;

    /** The no-sale-streak algorithm needs the visits in date order. */
    public List<Visit> findByCustomerOrderByDate(long customerId) {
        return em.createQuery(
                        "SELECT v FROM Visit v WHERE v.customer.id = :customerId ORDER BY v.visitDate, v.id",
                        Visit.class)
                .setParameter("customerId", customerId)
                .getResultList();
    }
}
