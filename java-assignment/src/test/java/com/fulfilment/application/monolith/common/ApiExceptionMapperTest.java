package com.fulfilment.application.monolith.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.ws.rs.WebApplicationException;
import java.sql.SQLException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ApiExceptionMapperTest {

  private final ApiExceptionMapper mapper = new ApiExceptionMapper();

  @BeforeEach
  void setUp() {
    mapper.objectMapper = new ObjectMapper();
  }

  @Test
  public void testKnownExceptionsKeepTheirStatusAndMessage() {
    assertMapped(new BusinessRuleViolationException("rule"), 400, "rule");
    assertMapped(new ResourceNotFoundException("missing"), 404, "missing");
    assertMapped(new WebApplicationException("teapot", 418), 418, "teapot");
  }

  @Test
  public void testWrappedConstraintViolationIsAConflict() {
    var violation = new ConstraintViolationException("dup", new SQLException("secret"), "uk");

    assertMapped(
        new RuntimeException("commit failed", violation),
        409,
        "The change conflicts with existing data.");
  }

  @Test
  public void testUnexpectedErrorDoesNotLeakDetails() {
    var body = assertMapped(new IllegalStateException("secret"), 500, null);

    assertFalse(body.toString().contains("secret"));
  }

  private ObjectNode assertMapped(Exception exception, int status, String message) {
    var response = mapper.toResponse(exception);
    var body = (ObjectNode) response.getEntity();

    assertEquals(status, response.getStatus());
    assertEquals(status, body.get("code").asInt());
    if (message != null) {
      assertEquals(message, body.get("error").asText());
    }
    return body;
  }
}
