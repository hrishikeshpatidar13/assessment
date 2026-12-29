package com.fulfilment.application.monolith.stores;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class StoreEndpointTest {

  private static final String PATH = "store";

  @InjectMock LegacyStoreManagerGateway legacy;
  @Inject DataSource dataSource;

  @Test
  public void testLegacySystemIsCalledOnlyOnceTheStoreIsCommitted() {
    var stockSeenByOthers = new AtomicInteger(-1);
    doAnswer(
            call -> {
              // a separate connection only sees committed data
              String name = call.getArgument(0, Store.class).name;
              stockSeenByOthers.set(
                  CompletableFuture.supplyAsync(() -> readCommittedStock(name)).join());
              return null;
            })
        .when(legacy)
        .createStoreOnLegacySystem(any());

    create("COMMITTED", 7).statusCode(201);

    assertEquals(7, stockSeenByOthers.get());
  }

  @Test
  public void testLegacySystemIsNotCalledWhenTheChangeIsRolledBack() {
    create("DUPLICATE", 1).statusCode(201);
    int other = create("OTHER", 1).statusCode(201).extract().path("id");
    clearInvocations(legacy);

    // the unique name is only checked by the database when the transaction commits
    create("DUPLICATE", 2).statusCode(409);
    send("PUT", other, "{\"name\": \"DUPLICATE\", \"quantityProductsInStock\": 2}").statusCode(409);

    verifyNoInteractions(legacy);
    given().get(PATH + "/" + other).then().body("name", equalTo("OTHER"));
  }

  @Test
  public void testUpdateSendsTheStoredStoreToTheLegacySystem() {
    int id = create("BEFORE", 1).extract().path("id");

    send("PUT", id, "{\"name\": \"AFTER\", \"quantityProductsInStock\": 9}")
        .statusCode(200)
        .body("name", equalTo("AFTER"));

    verify(legacy)
        .updateStoreOnLegacySystem(
            argThat(
                store ->
                    store.id == id
                        && store.name.equals("AFTER")
                        && store.quantityProductsInStock == 9));
  }

  @Test
  public void testPatchOnlyChangesWhatIsSent() {
    int id = create("PATCH", 0).extract().path("id");

    send("PATCH", id, "{\"name\": \"PATCH\", \"quantityProductsInStock\": 4}")
        .statusCode(200)
        .body("quantityProductsInStock", equalTo(4));
    send("PATCH", id, "{\"name\": \"PATCHED\"}")
        .statusCode(200)
        .body("name", equalTo("PATCHED"))
        .body("quantityProductsInStock", equalTo(4));
  }

  @Test
  public void testListAndDelete() {
    int id = create("DELETE", 1).extract().path("id");
    given().get(PATH).then().statusCode(200).body("name", hasItem("DELETE"));

    given().delete(PATH + "/" + id).then().statusCode(204);

    given().get(PATH + "/" + id).then().statusCode(404);
  }

  @Test
  public void testErrors() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"id\": 1, \"name\": \"X\"}")
        .post(PATH)
        .then()
        .statusCode(422);
    send("PUT", 1, "{}").statusCode(422);
    send("PATCH", 1, "{}").statusCode(422);
    send("PUT", 99999, "{\"name\": \"X\"}").statusCode(404);
    send("PATCH", 99999, "{\"name\": \"X\"}").statusCode(404);
    given().delete(PATH + "/99999").then().statusCode(404);
    verifyNoInteractions(legacy);
  }

  private int readCommittedStock(String name) {
    try (var connection = dataSource.getConnection();
        var query =
            connection.prepareStatement(
                "select quantityProductsInStock from store where name = ?")) {
      query.setString(1, name);
      try (var result = query.executeQuery()) {
        return result.next() ? result.getInt(1) : -1;
      }
    } catch (SQLException e) {
      throw new IllegalStateException(e);
    }
  }

  private static ValidatableResponse create(String name, int stock) {
    return given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"%s\", \"quantityProductsInStock\": %d}".formatted(name, stock))
        .post(PATH)
        .then();
  }

  private static ValidatableResponse send(String method, int id, String body) {
    return given()
        .contentType(ContentType.JSON)
        .body(body)
        .request(method, PATH + "/" + id)
        .then();
  }
}
