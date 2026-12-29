package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;

@ApplicationScoped
public class CreateWarehouseUseCase implements CreateWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final WarehouseValidator validator;

  public CreateWarehouseUseCase(WarehouseStore warehouseStore, LocationResolver locationResolver) {
    this.warehouseStore = warehouseStore;
    this.validator = new WarehouseValidator(locationResolver);
  }

  @Override
  @Transactional
  public void create(Warehouse warehouse) {
    validator.validateData(warehouse);
    Location location = validator.validateLocation(warehouse);

    warehouseStore.acquireWriteLock();
    WarehouseValidator.require(
        warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode) == null,
        "Business unit code %s is already in use.".formatted(warehouse.businessUnitCode));
    validator.validateRoomAtLocation(
        warehouse, location, warehouseStore.findByLocation(warehouse.location));

    warehouse.createdAt = LocalDateTime.now();
    warehouse.archivedAt = null;
    warehouseStore.create(warehouse);
  }
}
