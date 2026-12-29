package com.fulfilment.application.monolith.stores;

/** Partial update of a store; the stock is left untouched when it is not sent. */
public record StorePatch(String name, Integer quantityProductsInStock) {}
