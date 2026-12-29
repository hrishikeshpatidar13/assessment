package com.fulfilment.application.monolith.fulfilment;

import com.fulfilment.application.monolith.common.BusinessRuleViolationException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import java.util.List;
import org.jboss.resteasy.reactive.ResponseStatus;

/** Manages which warehouses fulfil which products for which stores. */
@Path("fulfilment")
@ApplicationScoped
@Produces("application/json")
@Consumes("application/json")
public class FulfilmentResource {

  @Inject FulfilmentService fulfilmentService;

  @GET
  public List<FulfilmentResponse> list(@QueryParam("storeId") Long storeId) {
    return fulfilmentService.list(storeId).stream().map(FulfilmentResponse::from).toList();
  }

  @POST
  @ResponseStatus(201)
  public FulfilmentResponse assign(FulfilmentRequest request) {
    if (request == null) {
      throw new BusinessRuleViolationException("A request body is required.");
    }
    return FulfilmentResponse.from(
        fulfilmentService.assign(
            request.storeId(), request.productId(), request.warehouseBusinessUnitCode()));
  }

  @DELETE
  @Path("{id}")
  public void unassign(Long id) {
    fulfilmentService.unassign(id);
  }
}
