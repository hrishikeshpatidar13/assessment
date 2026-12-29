package com.fulfilment.application.monolith.stores;

/** Snapshot of a store taken when it was created or updated. */
public record StoreChanged(Type type, Long id, String name, int quantityProductsInStock) {

  public enum Type {
    CREATED,
    UPDATED
  }

  static StoreChanged created(Store store) {
    return of(Type.CREATED, store);
  }

  static StoreChanged updated(Store store) {
    return of(Type.UPDATED, store);
  }

  private static StoreChanged of(Type type, Store store) {
    return new StoreChanged(type, store.id, store.name, store.quantityProductsInStock);
  }

  Store toStore() {
    var store = new Store(name);
    store.id = id;
    store.quantityProductsInStock = quantityProductsInStock;
    return store;
  }
}
