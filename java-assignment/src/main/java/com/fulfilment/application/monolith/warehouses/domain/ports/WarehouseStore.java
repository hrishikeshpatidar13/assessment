package com.fulfilment.application.monolith.warehouses.domain.ports;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import java.util.List;

public interface WarehouseStore {

  /** All active (not archived) warehouses. */
  List<Warehouse> getAll();

  /** Active warehouses at the given location. */
  List<Warehouse> findByLocation(String location);

  /** Stores a new warehouse and sets its generated id on the given object. */
  void create(Warehouse warehouse);

  /** Updates the stored warehouse that has the same id. */
  void update(Warehouse warehouse);

  /** Permanently deletes a warehouse. To keep its history, archive it instead. */
  void remove(Warehouse warehouse);

  /** The active warehouse using this code, or {@code null} when there is none. */
  Warehouse findByBusinessUnitCode(String buCode);

  /**
   * Makes concurrent warehouse changes wait for each other until the current transaction ends, so
   * that limits checked in this transaction still hold when it commits.
   */
  void acquireWriteLock();
}
