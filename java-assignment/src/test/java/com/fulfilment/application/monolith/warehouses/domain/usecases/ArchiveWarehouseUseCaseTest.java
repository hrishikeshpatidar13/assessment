package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static com.fulfilment.application.monolith.warehouses.domain.usecases.InMemoryWarehouseStore.warehouse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fulfilment.application.monolith.common.ResourceNotFoundException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

public class ArchiveWarehouseUseCaseTest {

  private final InMemoryWarehouseStore store = new InMemoryWarehouseStore();
  private final List<String> released = new ArrayList<>();
  private final ArchiveWarehouseUseCase useCase =
      new ArchiveWarehouseUseCase(store, released::add);

  @Test
  public void testArchiveKeepsHistoryAndReleasesFulfilments() {
    var warehouse = warehouse("BU", "HELMOND-001", 40, 20);
    store.create(warehouse);

    useCase.archive(warehouse);

    assertTrue(store.getAll().isEmpty());
    assertNotNull(store.all.get(0).archivedAt);
    assertEquals(List.of("BU"), released);
  }

  @Test
  public void testArchivingTwiceIsNotFound() {
    var warehouse = warehouse("BU", "HELMOND-001", 40, 20);
    store.create(warehouse);
    useCase.archive(warehouse);

    assertThrows(ResourceNotFoundException.class, () -> useCase.archive(warehouse));
  }

  @Test
  public void testDoesNotArchiveTheReplacementOfTheRequestedWarehouse() {
    store.create(warehouse("BU", "HELMOND-001", 40, 20));
    var outdated = warehouse("BU", "HELMOND-001", 40, 20);
    outdated.id = 99L;

    assertThrows(ResourceNotFoundException.class, () -> useCase.archive(outdated));
    assertEquals(1, store.getAll().size());
  }
}
