package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.util.ArrayList;
import java.util.List;

/** Keeps every warehouse, archived ones included, so tests can check the history. */
class InMemoryWarehouseStore implements WarehouseStore {

  final List<Warehouse> all = new ArrayList<>();

  static Warehouse warehouse(String code, String location, Integer capacity, Integer stock) {
    var warehouse = new Warehouse();
    warehouse.businessUnitCode = code;
    warehouse.location = location;
    warehouse.capacity = capacity;
    warehouse.stock = stock;
    return warehouse;
  }

  @Override
  public List<Warehouse> getAll() {
    return all.stream().filter(warehouse -> warehouse.archivedAt == null).toList();
  }

  @Override
  public List<Warehouse> findByLocation(String location) {
    return getAll().stream().filter(warehouse -> warehouse.location.equals(location)).toList();
  }

  @Override
  public void create(Warehouse warehouse) {
    warehouse.id = all.size() + 1L;
    all.add(warehouse);
  }

  @Override
  public void update(Warehouse warehouse) {
    all.replaceAll(stored -> stored.id.equals(warehouse.id) ? warehouse : stored);
  }

  @Override
  public void remove(Warehouse warehouse) {
    all.removeIf(stored -> stored.id.equals(warehouse.id));
  }

  @Override
  public Warehouse findByBusinessUnitCode(String buCode) {
    return getAll().stream()
        .filter(warehouse -> warehouse.businessUnitCode.equals(buCode))
        .findFirst()
        .orElse(null);
  }

  @Override
  public void acquireWriteLock() {}
}
