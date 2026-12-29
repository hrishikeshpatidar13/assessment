package com.fulfilment.application.monolith.warehouses.domain.models;

import java.time.LocalDateTime;

public class Warehouse {

  // technical identifier, assigned when the warehouse is stored
  public Long id;

  // unique among active warehouses; a replacement reuses the code of the warehouse it replaces
  public String businessUnitCode;

  public String location;

  public Integer capacity;

  public Integer stock;

  public LocalDateTime createdAt;

  public LocalDateTime archivedAt;
}
