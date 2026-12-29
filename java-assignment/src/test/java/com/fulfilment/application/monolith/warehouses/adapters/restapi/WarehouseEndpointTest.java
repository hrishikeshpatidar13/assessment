package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class WarehouseEndpointTest {

  private static final String PATH = "warehouse";

  @Inject WarehouseRepository repository;

  @AfterEach
  void deleteTestWarehouses() {
    QuarkusTransaction.requiringNew()
        .run(() -> repository.delete("businessUnitCode like 'TEST.%'"));
  }

  @Test
  public void testCreateGetAndArchive() {
    String id = create("TEST.1", "HELMOND-001", 40, 10).statusCode(201).extract().path("id");

    given()
        .get(PATH + "/" + id)
        .then()
        .statusCode(200)
        .body("businessUnitCode", equalTo("TEST.1"))
        .body("location", equalTo("HELMOND-001"))
        .body("capacity", equalTo(40))
        .body("stock", equalTo(10));
    given().get(PATH).then().statusCode(200).body("businessUnitCode", hasItem("TEST.1"));

    given().delete(PATH + "/" + id).then().statusCode(204);

    given().get(PATH + "/" + id).then().statusCode(404);
    given().delete(PATH + "/" + id).then().statusCode(404);
    given().get(PATH).then().body("businessUnitCode", not(hasItem("TEST.1")));
    assertNotNull(repository.findById(Long.valueOf(id)).archivedAt);
  }

  @Test
  public void testReplaceKeepsHistory() {
    String oldId = create("TEST.1", "HELMOND-001", 40, 10).statusCode(201).extract().path("id");

    String newId =
        replace("TEST.1", body(null, "HELMOND-001", 45, 10))
            .statusCode(200)
            .body("businessUnitCode", equalTo("TEST.1"))
            .body("capacity", equalTo(45))
            .extract()
            .path("id");

    assertNotEquals(oldId, newId);
    assertNotNull(repository.findById(Long.valueOf(oldId)).archivedAt);
    assertNull(repository.findById(Long.valueOf(newId)).archivedAt);
  }

  @Test
  public void testReplaceErrors() {
    create("TEST.1", "HELMOND-001", 40, 10).statusCode(201);

    replace("TEST.X", body(null, "HELMOND-001", 40, 10)).statusCode(404);
    replace("TEST.1", body("TEST.2", "HELMOND-001", 40, 10)).statusCode(400);
    replace("TEST.1", body("TEST.1", "HELMOND-001", 40, 11))
        .statusCode(400)
        .body("error", equalTo("Stock 11 does not match the stock of 10 from the replaced warehouse."));
  }

  @Test
  public void testCreateErrors() {
    create("MWH.001", "HELMOND-001", 40, 10)
        .statusCode(400)
        .body("error", equalTo("Business unit code MWH.001 is already in use."));
    create("TEST.1", "NOWHERE-001", 40, 10).statusCode(400);
    create("TEST.1", "TILBURG-001", 5, 1).statusCode(400);
    given().contentType(ContentType.JSON).post(PATH).then().statusCode(400);
    given().contentType(ContentType.JSON).body("{oops").post(PATH).then().statusCode(400);
  }

  @Test
  public void testUnknownIdsAreNotFound() {
    for (String id : List.of("999999", "abc", "99999999999999999999999")) {
      given().get(PATH + "/" + id).then().statusCode(404);
      given().delete(PATH + "/" + id).then().statusCode(404);
    }
  }

  @Test
  public void testConcurrentCreationsRespectTheLocationLimit() {
    // VETSBY-001 has room for a single warehouse
    var requests =
        IntStream.range(0, 8)
            .mapToObj(
                i ->
                    CompletableFuture.supplyAsync(
                        () -> create("TEST.C" + i, "VETSBY-001", 10, 1).extract().statusCode()))
            .toList();

    var statuses = requests.stream().map(CompletableFuture::join).toList();

    assertEquals(1, statuses.stream().filter(status -> status == 201).count(), statuses::toString);
    assertEquals(7, statuses.stream().filter(status -> status == 400).count(), statuses::toString);
  }

  private static ValidatableResponse create(
      String code, String location, int capacity, int stock) {
    return given()
        .contentType(ContentType.JSON)
        .body(body(code, location, capacity, stock))
        .post(PATH)
        .then();
  }

  private static ValidatableResponse replace(String code, String body) {
    return given()
        .contentType(ContentType.JSON)
        .body(body)
        .post(PATH + "/" + code + "/replacement")
        .then();
  }

  private static String body(String code, String location, int capacity, int stock) {
    String codeField = code == null ? "" : "\"businessUnitCode\": \"" + code + "\", ";
    return "{%s\"location\": \"%s\", \"capacity\": %d, \"stock\": %d}"
        .formatted(codeField, location, capacity, stock);
  }
}
