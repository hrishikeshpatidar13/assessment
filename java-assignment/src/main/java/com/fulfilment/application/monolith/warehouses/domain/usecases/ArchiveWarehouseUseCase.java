package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.common.ResourceNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.FulfilmentReleaser;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.Objects;

@ApplicationScoped
public class ArchiveWarehouseUseCase implements ArchiveWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final FulfilmentReleaser fulfilmentReleaser;

  public ArchiveWarehouseUseCase(
      WarehouseStore warehouseStore, FulfilmentReleaser fulfilmentReleaser) {
    this.warehouseStore = warehouseStore;
    this.fulfilmentReleaser = fulfilmentReleaser;
  }

  @Override
  @Transactional
  public void archive(Warehouse warehouse) {
    warehouseStore.acquireWriteLock();

    // read again under the lock: the warehouse may have been archived or replaced in the meantime
    Warehouse current = warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode);
    if (current == null || !Objects.equals(current.id, warehouse.id)) {
      throw new ResourceNotFoundException(
          "Warehouse %s is not active.".formatted(warehouse.businessUnitCode));
    }

    current.archivedAt = LocalDateTime.now();
    warehouseStore.update(current);
    fulfilmentReleaser.releaseAll(current.businessUnitCode);
  }
}
