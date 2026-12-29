package com.fulfilment.application.monolith.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.hibernate.exception.ConstraintViolationException;
import org.jboss.logging.Logger;

/** Single place where exceptions become HTTP responses, shared by every resource. */
@Provider
public class ApiExceptionMapper implements ExceptionMapper<Exception> {

  private static final Logger LOGGER = Logger.getLogger(ApiExceptionMapper.class);

  @Inject ObjectMapper objectMapper;

  @Override
  public Response toResponse(Exception exception) {
    int code = statusOf(exception);
    String message = exception.getMessage();

    if (code >= 500) {
      LOGGER.error("Failed to handle request", exception);
      message = "Unexpected error, please try again later.";
    } else {
      LOGGER.debugf("Request rejected with %d: %s", code, message);
      if (code == 409) {
        message = "The change conflicts with existing data.";
      }
    }

    ObjectNode body = objectMapper.createObjectNode();
    body.put("exceptionType", exception.getClass().getName());
    body.put("code", code);
    if (message != null) {
      body.put("error", message);
    }
    return Response.status(code).type(MediaType.APPLICATION_JSON).entity(body).build();
  }

  private static int statusOf(Exception exception) {
    if (exception instanceof WebApplicationException webException) {
      return webException.getResponse().getStatus();
    }
    if (exception instanceof BusinessRuleViolationException) {
      return 400;
    }
    if (exception instanceof ResourceNotFoundException) {
      return 404;
    }
    // constraint violations usually surface at commit, wrapped in transaction exceptions
    for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
      if (cause instanceof ConstraintViolationException) {
        return 409;
      }
    }
    return 500;
  }
}
