package com.fulfilment.application.monolith.stores;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;

/**
 * Forwards store changes to the legacy system.
 *
 * <p>The container only calls this observer once the surrounding transaction has been committed, so
 * the legacy system never hears about a change that was rolled back.
 */
@ApplicationScoped
public class LegacyStoreSynchronizer {

  private final LegacyStoreManagerGateway legacyStoreManagerGateway;

  public LegacyStoreSynchronizer(LegacyStoreManagerGateway legacyStoreManagerGateway) {
    this.legacyStoreManagerGateway = legacyStoreManagerGateway;
  }

  void onStoreChanged(@Observes(during = TransactionPhase.AFTER_SUCCESS) StoreChanged event) {
    switch (event.type()) {
      case CREATED -> legacyStoreManagerGateway.createStoreOnLegacySystem(event.toStore());
      case UPDATED -> legacyStoreManagerGateway.updateStoreOnLegacySystem(event.toStore());
    }
  }
}
