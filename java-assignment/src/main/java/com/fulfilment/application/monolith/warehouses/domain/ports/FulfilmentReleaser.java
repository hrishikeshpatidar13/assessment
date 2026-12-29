package com.fulfilment.application.monolith.warehouses.domain.ports;

public interface FulfilmentReleaser {

  /** Ends every fulfilment assignment served by the warehouse with this business unit code. */
  void releaseAll(String businessUnitCode);
}
