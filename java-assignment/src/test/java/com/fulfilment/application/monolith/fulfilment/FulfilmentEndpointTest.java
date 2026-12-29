package com.fulfilment.application.monolith.fulfilment;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import com.fulfilment.application.monolith.products.Product;
import com.fulfilment.application.monolith.products.ProductRepository;
import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class FulfilmentEndpointTest {

  private static final String PATH = "fulfilment";

  @Inject FulfilmentRepository assignments;
  @Inject ProductRepository products;
  @Inject WarehouseRepository warehouses;

  private final List<Long> productIds = new ArrayList<>();
  private final List<Long> storeIds = new ArrayList<>();

  @BeforeEach
  void createData() {
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              for (int i = 1; i <= 6; i++) {
                var product = new Product("FUL-PRODUCT-" + i);
                products.persist(product);
                productIds.add(product.id);
              }
              for (int i = 1; i <= 2; i++) {
                var store = new Store("FUL-STORE-" + i);
                store.persist();
                storeIds.add(store.id);
              }
              for (int i = 1; i <= 4; i++) {
                var warehouse = new DbWarehouse();
                warehouse.businessUnitCode = "FUL." + i;
                warehouse.location = "AMSTERDAM-002";
                warehouse.capacity = 10;
                warehouse.stock = 5;
                warehouse.createdAt = LocalDateTime.now();
                warehouses.persist(warehouse);
              }
            });
  }

  @AfterEach
  void deleteData() {
    QuarkusTransaction.requiringNew()
        .run(
            () -> {
              assignments.deleteAll();
              products.delete("name like 'FUL-%'");
              Store.delete("name like 'FUL-%'");
              warehouses.delete("businessUnitCode like 'FUL.%'");
            });
  }

  @Test
  public void testAssignListAndUnassign() {
    int id = assign(0, 0, "FUL.1").statusCode(201).extract().path("id");
    assign(1, 0, "FUL.1").statusCode(201);

    given().get(PATH).then().statusCode(200).body("", hasSize(2));
    given()
        .queryParam("storeId", storeIds.get(0))
        .get(PATH)
        .then()
        .body("", hasSize(1))
        .body("[0].warehouseBusinessUnitCode", equalTo("FUL.1"));

    given().delete(PATH + "/" + id).then().statusCode(204);
    given().delete(PATH + "/" + id).then().statusCode(404);
  }

  @Test
  public void testAtMostTwoWarehousesPerProductAndStore() {
    assign(0, 0, "FUL.1").statusCode(201);
    assign(0, 0, "FUL.2").statusCode(201);

    assign(0, 0, "FUL.3")
        .statusCode(400)
        .body("error", containsString("already fulfilled by 2 warehouses for store"));
    // the limit is per store
    assign(1, 0, "FUL.3").statusCode(201);
  }

  @Test
  public void testAtMostThreeWarehousesPerStore() {
    assign(0, 0, "FUL.1").statusCode(201);
    assign(0, 1, "FUL.2").statusCode(201);
    assign(0, 2, "FUL.3").statusCode(201);

    assign(0, 3, "FUL.4")
        .statusCode(400)
        .body("error", containsString("is already fulfilled by 3 warehouses."));
    // a warehouse already serving the store can serve it another product
    assign(0, 3, "FUL.1").statusCode(201);
  }

  @Test
  public void testAtMostFiveProductsPerWarehouse() {
    for (int product = 0; product < 5; product++) {
      assign(0, product, "FUL.1").statusCode(201);
    }

    assign(1, 5, "FUL.1")
        .statusCode(400)
        .body("error", containsString("already stores 5 types of products"));
    // a product it already stores does not add a type
    assign(1, 0, "FUL.1").statusCode(201);
  }

  @Test
  public void testRejectsDuplicatesMissingFieldsAndUnknownReferences() {
    assign(0, 0, "FUL.1").statusCode(201);

    assign(0, 0, "FUL.1").statusCode(400).body("error", containsString("already fulfils"));
    assign(0, 0, "UNKNOWN").statusCode(404);
    post(99999L, productIds.get(0), "FUL.1").statusCode(404);
    post(storeIds.get(0), 99999L, "FUL.1").statusCode(404);
    given().contentType(ContentType.JSON).body("{}").post(PATH).then().statusCode(400);
    given().contentType(ContentType.JSON).post(PATH).then().statusCode(400);
  }

  @Test
  public void testAssignmentsSurviveReplacementAndEndWithArchiving() {
    assign(0, 0, "FUL.1").statusCode(201);

    String newId =
        given()
            .contentType(ContentType.JSON)
            .body("{\"location\": \"HELMOND-001\", \"capacity\": 20, \"stock\": 5}")
            .post("warehouse/FUL.1/replacement")
            .then()
            .statusCode(200)
            .extract()
            .path("id");
    given().get(PATH).then().body("", hasSize(1));

    given().delete("warehouse/" + newId).then().statusCode(204);
    given().get(PATH).then().body("", hasSize(0));
  }

  @Test
  public void testProductInUseCannotBeDeleted() {
    assign(0, 0, "FUL.1").statusCode(201);

    given().delete("product/" + productIds.get(0)).then().statusCode(409);
  }

  private ValidatableResponse assign(int store, int product, String warehouse) {
    return post(storeIds.get(store), productIds.get(product), warehouse);
  }

  private static ValidatableResponse post(Long storeId, Long productId, String warehouse) {
    return given()
        .contentType(ContentType.JSON)
        .body(new FulfilmentRequest(storeId, productId, warehouse))
        .post(PATH)
        .then();
  }
}
