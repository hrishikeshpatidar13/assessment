package com.fulfilment.application.monolith.fulfilment;

import com.fulfilment.application.monolith.common.BusinessRuleViolationException;
import com.fulfilment.application.monolith.common.ResourceNotFoundException;
import com.fulfilment.application.monolith.products.Product;
import com.fulfilment.application.monolith.products.ProductRepository;
import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class FulfilmentService {

  static final int MAX_WAREHOUSES_PER_PRODUCT_AND_STORE = 2;
  static final int MAX_WAREHOUSES_PER_STORE = 3;
  static final int MAX_PRODUCTS_PER_WAREHOUSE = 5;

  private final FulfilmentRepository assignments;
  private final ProductRepository products;
  private final WarehouseStore warehouses;

  public FulfilmentService(
      FulfilmentRepository assignments, ProductRepository products, WarehouseStore warehouses) {
    this.assignments = assignments;
    this.products = products;
    this.warehouses = warehouses;
  }

  public List<FulfilmentAssignment> list(Long storeId) {
    return storeId == null ? assignments.listAll() : assignments.findByStore(storeId);
  }

  @Transactional
  public FulfilmentAssignment assign(
      Long storeId, Long productId, String warehouseBusinessUnitCode) {
    require(
        storeId != null && productId != null && warehouseBusinessUnitCode != null,
        "storeId, productId and warehouseBusinessUnitCode are required.");

    // also keeps the warehouse from being archived while it is being assigned
    warehouses.acquireWriteLock();

    Store store = found(Store.findById(storeId), "Store " + storeId);
    Product product = found(products.findById(productId), "Product " + productId);
    found(
        warehouses.findByBusinessUnitCode(warehouseBusinessUnitCode),
        "Warehouse " + warehouseBusinessUnitCode);

    checkLimits(storeId, productId, warehouseBusinessUnitCode);

    var assignment = new FulfilmentAssignment();
    assignment.store = store;
    assignment.product = product;
    assignment.warehouseBusinessUnitCode = warehouseBusinessUnitCode;
    assignments.persist(assignment);
    return assignment;
  }

  @Transactional
  public void unassign(Long id) {
    if (!assignments.deleteById(id)) {
      throw new ResourceNotFoundException("Fulfilment assignment " + id + " does not exist.");
    }
  }

  private void checkLimits(Long storeId, Long productId, String warehouse) {
    List<FulfilmentAssignment> ofStore = assignments.findByStore(storeId);

    Set<String> warehousesOfProduct =
        ofStore.stream()
            .filter(assignment -> assignment.product.id.equals(productId))
            .map(assignment -> assignment.warehouseBusinessUnitCode)
            .collect(Collectors.toSet());
    require(
        !warehousesOfProduct.contains(warehouse),
        "Warehouse %s already fulfils product %d for store %d."
            .formatted(warehouse, productId, storeId));
    require(
        warehousesOfProduct.size() < MAX_WAREHOUSES_PER_PRODUCT_AND_STORE,
        "Product %d is already fulfilled by %d warehouses for store %d."
            .formatted(productId, MAX_WAREHOUSES_PER_PRODUCT_AND_STORE, storeId));

    Set<String> warehousesOfStore =
        ofStore.stream()
            .map(assignment -> assignment.warehouseBusinessUnitCode)
            .collect(Collectors.toSet());
    require(
        warehousesOfStore.contains(warehouse)
            || warehousesOfStore.size() < MAX_WAREHOUSES_PER_STORE,
        "Store %d is already fulfilled by %d warehouses."
            .formatted(storeId, MAX_WAREHOUSES_PER_STORE));

    Set<Long> productsOfWarehouse =
        assignments.findByWarehouse(warehouse).stream()
            .map(assignment -> assignment.product.id)
            .collect(Collectors.toSet());
    require(
        productsOfWarehouse.contains(productId)
            || productsOfWarehouse.size() < MAX_PRODUCTS_PER_WAREHOUSE,
        "Warehouse %s already stores %d types of products."
            .formatted(warehouse, MAX_PRODUCTS_PER_WAREHOUSE));
  }

  private static <T> T found(T value, String description) {
    if (value == null) {
      throw new ResourceNotFoundException(description + " does not exist.");
    }
    return value;
  }

  private static void require(boolean condition, String message) {
    if (!condition) {
      throw new BusinessRuleViolationException(message);
    }
  }
}
