package com.fulfilment.application.monolith.fulfilment;

import com.fulfilment.application.monolith.warehouses.domain.ports.FulfilmentReleaser;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class FulfilmentRepository
    implements PanacheRepository<FulfilmentAssignment>, FulfilmentReleaser {

  public List<FulfilmentAssignment> findByStore(Long storeId) {
    return list("store.id = ?1 order by id", storeId);
  }

  public List<FulfilmentAssignment> findByWarehouse(String businessUnitCode) {
    return list("warehouseBusinessUnitCode", businessUnitCode);
  }

  @Override
  public void releaseAll(String businessUnitCode) {
    delete("warehouseBusinessUnitCode", businessUnitCode);
  }
}
