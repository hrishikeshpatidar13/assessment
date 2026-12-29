package com.fulfilment.application.monolith.common;

/** The requested resource does not exist. Reported to clients as HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

  public ResourceNotFoundException(String message) {
    super(message);
  }
}
