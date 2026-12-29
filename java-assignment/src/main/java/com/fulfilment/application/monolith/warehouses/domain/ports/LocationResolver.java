package com.fulfilment.application.monolith.warehouses.domain.ports;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;

public interface LocationResolver {
  /** Returns the location with the given identifier, or {@code null} when there is none. */
  Location resolveByIdentifier(String identifier);
}
