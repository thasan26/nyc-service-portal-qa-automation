package gov.nyc.qa.api;

import gov.nyc.qa.support.TestDataLoader;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** REQ-01 create a request, REQ-12 content-type handling, REQ-13 response contract. */
class CreateRequestApiTest extends BaseApiTest {

    static Stream<Arguments> validRequests() {
        return TestDataLoader.validRequests().stream()
                .map(row -> Arguments.of(row.get("case_id"), row));
    }

    @Tag("smoke")
    @ParameterizedTest(name = "TC-API-001 [{0}]")
    @MethodSource("validRequests")
    @DisplayName("TC-API-001 Valid request is created with status Open")
    void validRequestIsCreated(String caseId, Map<String, Object> row) {
        Map<String, Object> payload = TestDataLoader.payloadWithoutCaseId(row);

        given().spec(spec).body(payload)
                .when().post("/api/requests")
                .then()
                .statusCode(201)
                .header("Location", containsString("/api/requests/"))
                .body("id", greaterThan(24))                       // 24 seed records
                .body("status", equalTo("Open"))
                .body("borough", equalTo(payload.get("borough")))
                .body("complaint_type", equalTo(payload.get("complaint_type")))
                .body(matchesJsonSchemaInClasspath("schemas/service_request.schema.json"));
    }

    @Test
    @DisplayName("TC-API-002 Created request can be read back unchanged (round trip)")
    void createdRequestRoundTrips() {
        Map<String, Object> payload = TestDataLoader.payloadWithoutCaseId(TestDataLoader.validRequests().get(0));

        Response created = given().spec(spec).body(payload).when().post("/api/requests");
        created.then().statusCode(201);
        int id = created.path("id");

        given().spec(spec)
                .when().get("/api/requests/{id}", id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("description", equalTo(payload.get("description")))
                .body("zip_code", equalTo(payload.get("zip_code")))
                .body("contact_email", equalTo(payload.get("contact_email")));
    }

    @Test
    @DisplayName("TC-API-003 Blank optional email is stored as null")
    void blankEmailStoredAsNull() {
        Map<String, Object> payload = TestDataLoader.payloadWithoutCaseId(TestDataLoader.validRequests().get(2));
        assertEquals("", payload.get("contact_email"), "precondition: test data has a blank email");

        given().spec(spec).body(payload)
                .when().post("/api/requests")
                .then().statusCode(201).body("contact_email", nullValue());
    }

    @Test
    @DisplayName("TC-API-004 Record count grows by exactly one per create")
    void countGrowsByOne() {
        int before = given().spec(spec).when().get("/api/requests").then().extract().path("count");
        List<Map<String, Object>> rows = TestDataLoader.validRequests();

        given().spec(spec).body(TestDataLoader.payloadWithoutCaseId(rows.get(1)))
                .when().post("/api/requests").then().statusCode(201);

        given().spec(spec).when().get("/api/requests")
                .then().statusCode(200).body("count", equalTo(before + 1));
    }

    @Test
    @DisplayName("TC-API-005 Non-JSON body is rejected with 415")
    void nonJsonBodyRejected() {
        given().spec(spec)
                .contentType("text/plain")
                .body("complaint_type=Pothole")
                .when().post("/api/requests")
                .then().statusCode(415).body("error", equalTo("unsupported_media_type"));
    }

    @Test
    @DisplayName("TC-API-006 JSON array body is rejected with 400")
    void jsonArrayRejected() {
        given().spec(spec).body("[1, 2, 3]")
                .when().post("/api/requests")
                .then().statusCode(400).body("error", equalTo("bad_request"));
    }
}
