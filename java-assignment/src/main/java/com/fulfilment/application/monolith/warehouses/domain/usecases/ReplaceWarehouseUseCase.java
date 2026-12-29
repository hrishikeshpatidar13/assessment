package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.common.ResourceNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Archives the active warehouse of a business unit and creates a new one under the same code. Both
 * happen in one transaction, so the business unit is never left without an active warehouse.
 */
@ApplicationScoped
public class ReplaceWarehouseUseCase implements ReplaceWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final WarehouseValidator validator;

  public ReplaceWarehouseUseCase(WarehouseStore warehouseStore, LocationResolver locationResolver) {
    this.warehouseStore = warehouseStore;
    this.validator = new WarehouseValidator(locationResolver);
  }

  @Override
  @Transactional
  public void replace(Warehouse newWarehouse) {
    warehouseStore.acquireWriteLock();
    Warehouse current = warehouseStore.findByBusinessUnitCode(newWarehouse.businessUnitCode);
    if (current == null) {
      throw new ResourceNotFoundException(
          "There is no active warehouse with business unit code %s."
              .formatted(newWarehouse.businessUnitCode));
    }

    validator.validateData(newWarehouse);
    Location location = validator.validateLocation(newWarehouse);
    WarehouseValidator.require(
        newWarehouse.capacity >= current.stock,
        "Capacity %d cannot accommodate the stock of %d from the replaced warehouse."
            .formatted(newWarehouse.capacity, current.stock));
    WarehouseValidator.require(
        newWarehouse.stock.equals(current.stock),
        "Stock %d does not match the stock of %d from the replaced warehouse."
            .formatted(newWarehouse.stock, current.stock));

    // the replaced warehouse frees its place, so it does not count towards the location limits
    List<Warehouse> neighbours =
        warehouseStore.findByLocation(newWarehouse.location).stream()
            .filter(warehouse -> !Objects.equals(warehouse.id, current.id))
            .toList();
    validator.validateRoomAtLocation(newWarehouse, location, neighbours);

    LocalDateTime now = LocalDateTime.now();
    current.archivedAt = now;
    warehouseStore.update(current);

    newWarehouse.createdAt = now;
    newWarehouse.archivedAt = null;
    warehouseStore.create(newWarehouse);
  }
}
