package com.sellers.customers.api;

import com.sellers.customers.api.dto.CustomerPage;
import com.sellers.customers.api.dto.CustomerRequest;
import com.sellers.customers.api.dto.CustomerResponse;
import com.sellers.customers.api.dto.NoSaleStreakResponse;
import com.sellers.customers.application.CustomerService;
import com.sellers.customers.domain.Customer;
import com.sellers.customers.domain.CustomerStatus;
import com.sellers.customers.domain.PhoneNumber;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import java.net.URI;
import java.util.List;

/** REST layer only: translates HTTP to objects and back. No business rules here. */
@Path("/customers")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CustomerResource {

    @Inject
    private CustomerService service;

    @GET
    public CustomerPage list(@QueryParam("status") String status,
                             @QueryParam("limit") String limit,
                             @QueryParam("offset") String offset) {
        CustomerStatus statusFilter = RequestParams.parseStatus(status);
        int pageSize = RequestParams.parseLimit(limit);
        int skip = RequestParams.parseOffset(offset);

        List<CustomerResponse> items = service.list(statusFilter, pageSize, skip).stream()
                .map(CustomerResponse::from)
                .toList();
        return new CustomerPage(items, service.count(statusFilter), pageSize, skip);
    }

    @GET
    @Path("/{id}")
    public CustomerResponse getById(@PathParam("id") String id) {
        return CustomerResponse.from(service.getById(RequestParams.parseId(id)));
    }

    @POST
    public Response create(@Valid @NotNull(message = "request body is required") CustomerRequest body,
                           @Context UriInfo uriInfo) {
        Customer created = service.create(body.name, new PhoneNumber(body.phone), body.toVisitDays());
        URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.getId())).build();
        return Response.created(location).entity(CustomerResponse.from(created)).build();
    }

    @PUT
    @Path("/{id}")
    public CustomerResponse update(@PathParam("id") String id,
                                   @Valid @NotNull(message = "request body is required") CustomerRequest body) {
        Customer updated = service.update(RequestParams.parseId(id),
                body.name, new PhoneNumber(body.phone), body.toVisitDays());
        return CustomerResponse.from(updated);
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") String id) {
        service.deactivate(RequestParams.parseId(id));
        return Response.noContent().build();
    }

    /** Sub-resource: a metric computed from the customer's visits (System Software Engineer extra). */
    @GET
    @Path("/{id}/no-sale-streak")
    public NoSaleStreakResponse getNoSaleStreak(@PathParam("id") String id) {
        long customerId = RequestParams.parseId(id);
        return NoSaleStreakResponse.from(customerId, service.getNoSaleStreak(customerId));
    }
}
