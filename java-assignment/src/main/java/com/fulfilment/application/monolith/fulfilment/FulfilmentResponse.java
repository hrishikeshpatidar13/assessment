package com.fulfilment.application.monolith.fulfilment;

public record FulfilmentResponse(
    Long id, Long storeId, Long productId, String warehouseBusinessUnitCode) {

  static FulfilmentResponse from(FulfilmentAssignment assignment) {
    return new FulfilmentResponse(
        assignment.id,
        assignment.store.id,
        assignment.product.id,
        assignment.warehouseBusinessUnitCode);
  }
}
