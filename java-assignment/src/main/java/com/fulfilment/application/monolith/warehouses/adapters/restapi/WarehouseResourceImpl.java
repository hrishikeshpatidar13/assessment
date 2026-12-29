package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import com.fulfilment.application.monolith.common.BusinessRuleViolationException;
import com.fulfilment.application.monolith.common.ResourceNotFoundException;
import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.warehouse.api.WarehouseResource;
import com.warehouse.api.beans.Warehouse;
import io.vertx.core.http.HttpServerResponse;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.core.Context;
import java.util.List;

@RequestScoped
public class WarehouseResourceImpl implements WarehouseResource {

  @Inject WarehouseRepository warehouseRepository;
  @Inject CreateWarehouseOperation createWarehouse;
  @Inject ReplaceWarehouseOperation replaceWarehouse;
  @Inject ArchiveWarehouseOperation archiveWarehouse;
  @Context HttpServerResponse httpResponse;

  @Override
  public List<Warehouse> listAllWarehousesUnits() {
    return warehouseRepository.getAll().stream().map(this::toWarehouseResponse).toList();
  }

  @Override
  public Warehouse createANewWarehouseUnit(@NotNull Warehouse data) {
    var warehouse = toDomain(data);
    createWarehouse.create(warehouse);
    // the generated interface returns the bean itself, so the status is set on the raw response
    httpResponse.setStatusCode(201);
    return toWarehouseResponse(warehouse);
  }

  @Override
  public Warehouse getAWarehouseUnitByID(String id) {
    return toWarehouseResponse(findActive(id));
  }

  @Override
  public void archiveAWarehouseUnitByID(String id) {
    archiveWarehouse.archive(findActive(id));
  }

  @Override
  public Warehouse replaceTheCurrentActiveWarehouse(
      String businessUnitCode, @NotNull Warehouse data) {
    var warehouse = toDomain(data);
    if (warehouse.businessUnitCode != null
        && !warehouse.businessUnitCode.equals(businessUnitCode)) {
      throw new BusinessRuleViolationException(
          "Business unit code in the body must match the one in the path.");
    }
    warehouse.businessUnitCode = businessUnitCode;
    replaceWarehouse.replace(warehouse);
    return toWarehouseResponse(warehouse);
  }

  private com.fulfilment.application.monolith.warehouses.domain.models.Warehouse findActive(
      String id) {
    var warehouse = isNumeric(id) ? warehouseRepository.findActiveById(Long.valueOf(id)) : null;
    if (warehouse == null) {
      throw new ResourceNotFoundException("Warehouse with id of " + id + " does not exist.");
    }
    return warehouse;
  }

  private static boolean isNumeric(String id) {
    // 18 digits always fit in a long
    return id.matches("[0-9]{1,18}");
  }

  private com.fulfilment.application.monolith.warehouses.domain.models.Warehouse toDomain(
      Warehouse data) {
    if (data == null) {
      throw new BusinessRuleViolationException("A request body is required.");
    }
    var warehouse = new com.fulfilment.application.monolith.warehouses.domain.models.Warehouse();
    warehouse.businessUnitCode = data.getBusinessUnitCode();
    warehouse.location = data.getLocation();
    warehouse.capacity = data.getCapacity();
    warehouse.stock = data.getStock();
    return warehouse;
  }

  private Warehouse toWarehouseResponse(
      com.fulfilment.application.monolith.warehouses.domain.models.Warehouse warehouse) {
    var response = new Warehouse();
    response.setId(String.valueOf(warehouse.id));
    response.setBusinessUnitCode(warehouse.businessUnitCode);
    response.setLocation(warehouse.location);
    response.setCapacity(warehouse.capacity);
    response.setStock(warehouse.stock);

    return response;
  }
}
