package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static com.fulfilment.application.monolith.warehouses.domain.usecases.InMemoryWarehouseStore.warehouse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fulfilment.application.monolith.common.BusinessRuleViolationException;
import com.fulfilment.application.monolith.common.ResourceNotFoundException;
import com.fulfilment.application.monolith.location.LocationGateway;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ReplaceWarehouseUseCaseTest {

  private final InMemoryWarehouseStore store = new InMemoryWarehouseStore();
  private final ReplaceWarehouseUseCase useCase =
      new ReplaceWarehouseUseCase(store, new LocationGateway());
  private final Warehouse current = warehouse("BU", "HELMOND-001", 40, 20);

  @BeforeEach
  void setUp() {
    store.create(current);
  }

  @Test
  public void testArchivesCurrentAndCreatesNewInAFullLocation() {
    var replacement = warehouse("BU", "HELMOND-001", 45, 20);

    useCase.replace(replacement);

    assertEquals(2, store.all.size());
    assertNotNull(current.archivedAt);
    assertNull(replacement.archivedAt);
    assertNotNull(replacement.createdAt);
    assertNotEquals(current.id, replacement.id);
    assertEquals(replacement, store.findByBusinessUnitCode("BU"));
  }

  @Test
  public void testCanMoveToAnotherLocation() {
    useCase.replace(warehouse("BU", "AMSTERDAM-001", 50, 20));

    assertEquals("AMSTERDAM-001", store.findByBusinessUnitCode("BU").location);
  }

  @Test
  public void testRejectsMoveToAFullLocation() {
    store.create(warehouse("OTHER", "TILBURG-001", 10, 5));

    assertRejected(warehouse("BU", "TILBURG-001", 25, 20), "maximum of 1 warehouse(s)");
  }

  @Test
  public void testRejectsCapacityBelowCurrentStock() {
    assertRejected(warehouse("BU", "HELMOND-001", 19, 10), "cannot accommodate the stock");
  }

  @Test
  public void testRejectsDifferentStock() {
    assertRejected(warehouse("BU", "HELMOND-001", 40, 21), "does not match the stock");
  }

  @Test
  public void testRejectsUnknownLocationAndExcessiveCapacity() {
    assertRejected(warehouse("BU", "NOWHERE-001", 40, 20), "does not exist");
    assertRejected(warehouse("BU", "HELMOND-001", 46, 20), "exceeds what is available");
  }

  @Test
  public void testUnknownBusinessUnitIsNotFound() {
    assertThrows(
        ResourceNotFoundException.class,
        () -> useCase.replace(warehouse("UNKNOWN", "HELMOND-001", 40, 20)));
  }

  private void assertRejected(Warehouse warehouse, String message) {
    var exception =
        assertThrows(BusinessRuleViolationException.class, () -> useCase.replace(warehouse));
    assertTrue(exception.getMessage().contains(message), exception.getMessage());
    assertNull(current.archivedAt);
  }
}
