package gov.nyc.qa.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

import java.util.LinkedHashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

/** REQ-02 field validation, driven by testdata/invalid_requests.csv (one bad field per row). */
class ValidationApiTest extends BaseApiTest {

    @ParameterizedTest(name = "TC-API-010 [{0}] rejected on {6}")
    @CsvFileSource(resources = "/testdata/invalid_requests.csv", numLinesToSkip = 1)
    @DisplayName("TC-API-010 Invalid field is rejected with 400 and a field-level message")
    void invalidFieldRejected(String caseId, String complaintType, String borough, String description,
                              String zipCode, String contactEmail, String expectedField) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("complaint_type", complaintType);
        payload.put("borough", borough);
        payload.put("description", description);
        payload.put("zip_code", zipCode);
        payload.put("contact_email", contactEmail);

        given().spec(spec).body(payload)
                .when().post("/api/requests")
                .then()
                .statusCode(400)
                .body("error", equalTo("validation_error"))
                .body("fields", hasKey(expectedField))
                .body("fields." + expectedField, notNullValue())
                // each CSV row breaks exactly one rule, so exactly one field should be reported
                .body("fields", aMapWithSize(1));
    }

    @Test
    @DisplayName("TC-API-011 Empty body reports every required field at once")
    void emptyBodyReportsAllRequiredFields() {
        given().spec(spec).body("{}")
                .when().post("/api/requests")
                .then()
                .statusCode(400)
                .body("fields", aMapWithSize(4))
                .body("fields", hasKey("complaint_type"))
                .body("fields", hasKey("borough"))
                .body("fields", hasKey("description"))
                .body("fields", hasKey("zip_code"))
                .body("fields", not(hasKey("contact_email")));
    }

    @Test
    @DisplayName("TC-API-012 Description boundary: 500 characters accepted, 501 rejected")
    void descriptionLengthBoundary() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("complaint_type", "Noise - Residential");
        payload.put("borough", "Manhattan");
        payload.put("zip_code", "10027");

        payload.put("description", "a".repeat(500));
        given().spec(spec).body(payload).when().post("/api/requests").then().statusCode(201);

        payload.put("description", "a".repeat(501));
        given().spec(spec).body(payload).when().post("/api/requests")
                .then().statusCode(400).body("fields", hasKey("description"));
    }

    @Test
    @DisplayName("TC-API-013 Description boundary: 9 characters rejected")
    void descriptionBelowMinimum() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("complaint_type", "Pothole");
        payload.put("borough", "Queens");
        payload.put("zip_code", "11354");
        payload.put("description", "123456789");

        given().spec(spec).body(payload).when().post("/api/requests")
                .then().statusCode(400).body("fields", hasKey("description"));
    }
}
