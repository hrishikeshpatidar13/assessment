package com.fulfilment.application.monolith.fulfilment;

import com.fulfilment.application.monolith.products.Product;
import com.fulfilment.application.monolith.stores.Store;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * A warehouse that fulfils a product for a store.
 *
 * <p>The warehouse is referenced by business unit code rather than by id, so assignments carry over
 * when a warehouse is replaced.
 */
@Entity
@Table(
    name = "fulfilment_assignment",
    uniqueConstraints =
        @UniqueConstraint(columnNames = {"store_id", "product_id", "warehouseBusinessUnitCode"}))
public class FulfilmentAssignment {

  @Id @GeneratedValue public Long id;

  @ManyToOne(optional = false)
  public Store store;

  @ManyToOne(optional = false)
  public Product product;

  @Column(nullable = false)
  public String warehouseBusinessUnitCode;
}
