package com.fulfilment.application.monolith.products;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class ProductCrudTest {

  @Test
  public void testCreateUpdateAndDelete() {
    int id =
        json("{\"name\": \"CHAIR\", \"stock\": 1}")
            .post("product")
            .then()
            .statusCode(201)
            .extract()
            .path("id");

    json("{\"name\": \"TABLE\", \"price\": 9.99, \"stock\": 2}")
        .put("product/" + id)
        .then()
        .statusCode(200);
    given()
        .get("product/" + id)
        .then()
        .statusCode(200)
        .body("name", equalTo("TABLE"))
        .body("stock", equalTo(2));

    given().delete("product/" + id).then().statusCode(204);
    given().get("product/" + id).then().statusCode(404);
  }

  @Test
  public void testErrors() {
    json("{\"id\": 1, \"name\": \"X\"}").post("product").then().statusCode(422);
    json("{}").put("product/2").then().statusCode(422);
    json("{\"name\": \"X\"}").put("product/99999").then().statusCode(404);
    given().delete("product/99999").then().statusCode(404);
  }

  private static RequestSpecification json(String body) {
    return given().contentType(ContentType.JSON).body(body);
  }
}
