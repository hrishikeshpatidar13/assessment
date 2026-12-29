package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static com.fulfilment.application.monolith.warehouses.domain.usecases.InMemoryWarehouseStore.warehouse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fulfilment.application.monolith.common.BusinessRuleViolationException;
import com.fulfilment.application.monolith.location.LocationGateway;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

public class CreateWarehouseUseCaseTest {

  private final InMemoryWarehouseStore store = new InMemoryWarehouseStore();
  private final CreateWarehouseUseCase useCase =
      new CreateWarehouseUseCase(store, new LocationGateway());

  @Test
  public void testCreatesWarehouse() {
    var warehouse = warehouse("NEW", "HELMOND-001", 45, 45);

    useCase.create(warehouse);

    assertEquals(1, store.getAll().size());
    assertNotNull(warehouse.id);
    assertNotNull(warehouse.createdAt);
    assertNull(warehouse.archivedAt);
  }

  @ParameterizedTest
  @CsvSource({
    ", HELMOND-001, 10, 5, Business unit code is required",
    "' ', HELMOND-001, 10, 5, Business unit code is required",
    "NEW, , 10, 5, Location is required",
    "NEW, ' ', 10, 5, Location is required",
    "NEW, NOWHERE-001, 10, 5, does not exist",
    "NEW, HELMOND-001, , 5, Capacity is required",
    "NEW, HELMOND-001, 0, 0, Capacity is required",
    "NEW, HELMOND-001, 10, , Stock is required",
    "NEW, HELMOND-001, 10, -1, Stock is required",
    "NEW, HELMOND-001, 10, 11, cannot handle the informed stock",
    "NEW, HELMOND-001, 46, 5, exceeds what is available"
  })
  public void testRejectsInvalidData(
      String code, String location, Integer capacity, Integer stock, String message) {
    assertRejected(warehouse(code, location, capacity, stock), message);
  }

  @Test
  public void testRejectsCodeInUse() {
    useCase.create(warehouse("USED", "HELMOND-001", 10, 5));

    assertRejected(warehouse("USED", "AMSTERDAM-001", 10, 5), "already in use");
  }

  @Test
  public void testRejectsFullLocation() {
    useCase.create(warehouse("FIRST", "HELMOND-001", 10, 5));

    assertRejected(warehouse("SECOND", "HELMOND-001", 10, 5), "maximum of 1 warehouse(s)");
  }

  @Test
  public void testLocationCapacityIsSharedByItsWarehouses() {
    useCase.create(warehouse("FIRST", "EINDHOVEN-001", 40, 5));

    assertRejected(warehouse("SECOND", "EINDHOVEN-001", 31, 5), "exceeds what is available");
    useCase.create(warehouse("SECOND", "EINDHOVEN-001", 30, 5));
  }

  private void assertRejected(Warehouse warehouse, String message) {
    int before = store.all.size();
    var exception =
        assertThrows(BusinessRuleViolationException.class, () -> useCase.create(warehouse));
    assertTrue(exception.getMessage().contains(message), exception.getMessage());
    assertEquals(before, store.all.size());
  }
}
