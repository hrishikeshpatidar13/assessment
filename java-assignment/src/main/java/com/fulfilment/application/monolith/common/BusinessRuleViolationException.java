package com.fulfilment.application.monolith.common;

/** The request is well-formed but breaks a business rule. Reported to clients as HTTP 400. */
public class BusinessRuleViolationException extends RuntimeException {

  public BusinessRuleViolationException(String message) {
    super(message);
  }
}
