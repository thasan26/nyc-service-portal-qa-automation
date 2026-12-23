package gov.nyc.qa.api;

import gov.nyc.qa.config.TestConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;

/**
 * Regression tests for the defects in docs/DEFECT_LOG.md. Each one was written while its
 * defect was open, asserting the expected behaviour, and now runs in every API suite
 * so a fixed defect cannot return.
 */
@Tag("defect-regression")
class DefectRegressionTest extends BaseApiTest {

    @ParameterizedTest(name = "DEF-001 non-NYC ZIP {0} must be rejected")
    @ValueSource(strings = {"10901", "11901", "10550"})   // Suffern, Riverhead, Mount Vernon
    @DisplayName("DEF-001 Non-NYC ZIP codes are rejected")
    void nonNycZipRejected(String zip) {
        Map<String, Object> body = Map.of(
                "complaint_type", "Pothole", "borough", "Queens",
                "description", "Pothole near the corner here.", "zip_code", zip);
        given().spec(spec).body(body).when().post("/api/requests")
                .then().statusCode(400).body("fields", hasKey("zip_code"));
    }

    @Test
    @DisplayName("DEF-002 Bronx ZIP submitted under Staten Island is rejected")
    void zipBoroughMismatchRejected() {
        Map<String, Object> body = Map.of(
                "complaint_type", "Pothole", "borough", "Staten Island",
                "description", "Pothole near the corner here.", "zip_code", "10451");
        given().spec(spec).body(body).when().post("/api/requests")
                .then().statusCode(400).body("fields", hasKey("zip_code"));
    }

    @Test
    @DisplayName("DEF-003 Unknown borough filter on the list page tells the user")
    void unknownBoroughFilterIsReported() {
        // UI route returns HTML, so no JSON spec here
        given().baseUri(TestConfig.baseUrl())
                .queryParam("borough", "Newark")
                .when().get("/requests")
                .then().statusCode(400).body(containsString("not a recognized borough"));
    }

    @Test
    @DisplayName("DEF-004 Non-JSON status update returns 415 like POST does")
    void nonJsonPatchReturns415() {
        given().spec(spec).contentType("text/plain").body("status=Closed")
                .when().patch("/api/requests/{id}/status", 1)
                .then().statusCode(415);
    }
}
