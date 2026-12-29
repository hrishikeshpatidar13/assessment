package com.fulfilment.application.monolith.warehouses.adapters.database;

import com.fulfilment.application.monolith.common.ResourceNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class WarehouseRepository implements WarehouseStore, PanacheRepository<DbWarehouse> {

  // arbitrary but constant key identifying the "warehouse changes" lock in PostgreSQL
  private static final long WRITE_LOCK_KEY = 7_201_001L;

  @Override
  public List<Warehouse> getAll() {
    return list("archivedAt is null order by id").stream().map(DbWarehouse::toWarehouse).toList();
  }

  @Override
  public List<Warehouse> findByLocation(String location) {
    return list("location = ?1 and archivedAt is null", location).stream()
        .map(DbWarehouse::toWarehouse)
        .toList();
  }

  @Override
  public void create(Warehouse warehouse) {
    var entity = new DbWarehouse();
    copy(warehouse, entity);
    persist(entity);
    warehouse.id = entity.id;
  }

  @Override
  public void update(Warehouse warehouse) {
    copy(warehouse, getEntity(warehouse));
    // Hibernate runs inserts before updates; flushing now archives the old warehouse before its
    // replacement is inserted, as required by the unique index on active business unit codes
    flush();
  }

  @Override
  public void remove(Warehouse warehouse) {
    delete(getEntity(warehouse));
  }

  @Override
  public Warehouse findByBusinessUnitCode(String buCode) {
    return find("businessUnitCode = ?1 and archivedAt is null", buCode)
        .firstResultOptional()
        .map(DbWarehouse::toWarehouse)
        .orElse(null);
  }

  /** The active warehouse with this id, or {@code null} when there is none. */
  public Warehouse findActiveById(Long id) {
    return find("id = ?1 and archivedAt is null", id)
        .firstResultOptional()
        .map(DbWarehouse::toWarehouse)
        .orElse(null);
  }

  @Override
  public void acquireWriteLock() {
    getEntityManager()
        .createNativeQuery("select 1 from pg_advisory_xact_lock(:key)")
        .setParameter("key", WRITE_LOCK_KEY)
        .getSingleResult();
  }

  private DbWarehouse getEntity(Warehouse warehouse) {
    return findByIdOptional(warehouse.id)
        .orElseThrow(
            () ->
                new ResourceNotFoundException(
                    "Warehouse with id of " + warehouse.id + " does not exist."));
  }

  private static void copy(Warehouse source, DbWarehouse target) {
    target.businessUnitCode = source.businessUnitCode;
    target.location = source.location;
    target.capacity = source.capacity;
    target.stock = source.stock;
    target.createdAt = source.createdAt;
    target.archivedAt = source.archivedAt;
  }
}
