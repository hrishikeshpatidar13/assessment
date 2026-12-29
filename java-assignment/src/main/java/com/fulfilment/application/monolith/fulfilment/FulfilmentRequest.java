package com.fulfilment.application.monolith.fulfilment;

public record FulfilmentRequest(Long storeId, Long productId, String warehouseBusinessUnitCode) {}
