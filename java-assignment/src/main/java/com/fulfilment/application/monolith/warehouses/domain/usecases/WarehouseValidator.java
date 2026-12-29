package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.common.BusinessRuleViolationException;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import java.util.List;

/** Rules shared by warehouse creation and replacement. */
class WarehouseValidator {

  private final LocationResolver locationResolver;

  WarehouseValidator(LocationResolver locationResolver) {
    this.locationResolver = locationResolver;
  }

  void validateData(Warehouse warehouse) {
    require(
        warehouse.businessUnitCode != null && !warehouse.businessUnitCode.isBlank(),
        "Business unit code is required.");
    require(
        warehouse.location != null && !warehouse.location.isBlank(), "Location is required.");
    require(
        warehouse.capacity != null && warehouse.capacity > 0,
        "Capacity is required and must be greater than zero.");
    require(
        warehouse.stock != null && warehouse.stock >= 0,
        "Stock is required and must not be negative.");
    require(
        warehouse.stock <= warehouse.capacity,
        "Capacity %d cannot handle the informed stock of %d."
            .formatted(warehouse.capacity, warehouse.stock));
  }

  Location validateLocation(Warehouse warehouse) {
    Location location = locationResolver.resolveByIdentifier(warehouse.location);
    require(location != null, "Location %s does not exist.".formatted(warehouse.location));
    return location;
  }

  /**
   * @param neighbours the other active warehouses at the location, i.e. without the new warehouse
   *     and without the one it replaces
   */
  void validateRoomAtLocation(Warehouse warehouse, Location location, List<Warehouse> neighbours) {
    require(
        neighbours.size() < location.maxNumberOfWarehouses,
        "Location %s already has its maximum of %d warehouse(s)."
            .formatted(location.identification, location.maxNumberOfWarehouses));

    long usedCapacity = neighbours.stream().mapToLong(neighbour -> neighbour.capacity).sum();
    require(
        usedCapacity + warehouse.capacity <= location.maxCapacity,
        "Capacity %d exceeds what is available at location %s (%d of %d in use)."
            .formatted(
                warehouse.capacity, location.identification, usedCapacity, location.maxCapacity));
  }

  static void require(boolean condition, String message) {
    if (!condition) {
      throw new BusinessRuleViolationException(message);
    }
  }
}
