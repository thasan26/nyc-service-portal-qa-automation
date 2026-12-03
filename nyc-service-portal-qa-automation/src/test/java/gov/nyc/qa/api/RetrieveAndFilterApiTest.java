package gov.nyc.qa.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;

/** REQ-03 retrieve by ID, REQ-04 list and filter, REQ-13 contract. */
class RetrieveAndFilterApiTest extends BaseApiTest {

    @Tag("smoke")
    @Test
    @DisplayName("TC-API-020 Health check reports seeded record count")
    void healthCheck() {
        given().spec(spec).when().get("/health")
                .then().statusCode(200).body("status", equalTo("ok")).body("records", equalTo(24));
    }

    @Test
    @DisplayName("TC-API-021 Existing request is returned and matches schema")
    void getExistingRequest() {
        given().spec(spec).when().get("/api/requests/{id}", 1)
                .then().statusCode(200)
                .body("id", equalTo(1))
                .body(matchesJsonSchemaInClasspath("schemas/service_request.schema.json"));
    }

    @ParameterizedTest(name = "TC-API-022 unknown id {0} returns 404")
    @ValueSource(ints = {0, 25, 99999})
    @DisplayName("TC-API-022 Unknown request ID returns 404")
    void unknownIdReturns404(int id) {
        given().spec(spec).when().get("/api/requests/{id}", id)
                .then().statusCode(404).body("error", equalTo("not_found"));
    }

    @Test
    @DisplayName("TC-API-023 Unfiltered list returns all seeded records and matches schema")
    void listAll() {
        given().spec(spec).when().get("/api/requests")
                .then().statusCode(200)
                .body("count", equalTo(24))
                .body("results", hasSize(24))
                .body(matchesJsonSchemaInClasspath("schemas/request_list.schema.json"));
    }

    @ParameterizedTest(name = "TC-API-024 filter borough={0}")
    @ValueSource(strings = {"Bronx", "Brooklyn", "Manhattan", "Queens", "Staten Island"})
    @DisplayName("TC-API-024 Borough filter returns only that borough")
    void filterByBorough(String borough) {
        given().spec(spec).queryParam("borough", borough)
                .when().get("/api/requests")
                .then().statusCode(200)
                .body("results.borough", everyItem(equalTo(borough)));
    }

    @Test
    @DisplayName("TC-API-025 Combined borough and status filter (Brooklyn + Open = 3 seeded)")
    void filterByBoroughAndStatus() {
        given().spec(spec).queryParam("borough", "Brooklyn").queryParam("status", "Open")
                .when().get("/api/requests")
                .then().statusCode(200)
                .body("count", equalTo(3))
                .body("results.status", everyItem(equalTo("Open")))
                .body("results.borough", everyItem(equalTo("Brooklyn")));
    }

    @Test
    @DisplayName("TC-API-026 Count field always equals the number of results returned")
    void countMatchesResults() {
        int count = given().spec(spec).queryParam("status", "Closed")
                .when().get("/api/requests").then().statusCode(200).extract().path("count");
        given().spec(spec).queryParam("status", "Closed")
                .when().get("/api/requests").then().body("results", hasSize(count));
    }

    @ParameterizedTest(name = "TC-API-027 bad filter {0}")
    @ValueSource(strings = {"borough=Newark", "status=Pending"})
    @DisplayName("TC-API-027 Unknown filter value is rejected with 400")
    void unknownFilterRejected(String query) {
        String[] parts = query.split("=");
        given().spec(spec).queryParam(parts[0], parts[1])
                .when().get("/api/requests")
                .then().statusCode(400).body("fields", hasKey(parts[0]));
    }
}
