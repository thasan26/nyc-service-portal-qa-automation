package gov.nyc.qa.api;

import gov.nyc.qa.config.TestConfig;
import org.junit.jupiter.api.Disabled;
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
 * Regression tests for open defects in docs/DEFECT_LOG.md. Each one describes the
 * EXPECTED behaviour, so it fails today and starts passing once the fix ships.
 * They are @Disabled to keep the pipeline green; to reproduce a defect run:
 *
 *   mvn test -Dtest=KnownDefectsTest -Djunit.jupiter.conditions.deactivate=org.junit.*DisabledCondition
 *
 * When a fix is verified, remove @Disabled and move the case into the regular suite.
 */
@Tag("known-defect")
class KnownDefectsTest extends BaseApiTest {

    @Disabled("DEF-001 open: ZIP rule accepts ZIPs outside the five boroughs")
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

    @Disabled("DEF-002 open: requirement gap, ZIP is not cross-checked against borough")
    @Test
    @DisplayName("DEF-002 Bronx ZIP submitted under Staten Island is rejected")
    void zipBoroughMismatchRejected() {
        Map<String, Object> body = Map.of(
                "complaint_type", "Pothole", "borough", "Staten Island",
                "description", "Pothole near the corner here.", "zip_code", "10451");
        given().spec(spec).body(body).when().post("/api/requests")
                .then().statusCode(400).body("fields", hasKey("zip_code"));
    }

    @Disabled("DEF-003 open: list page silently ignores an unknown borough filter")
    @Test
    @DisplayName("DEF-003 Unknown borough filter on the list page tells the user")
    void unknownBoroughFilterIsReported() {
        // UI route returns HTML, so no JSON spec here
        given().baseUri(TestConfig.baseUrl())
                .queryParam("borough", "Newark")
                .when().get("/requests")
                .then().body(containsString("not a recognized borough"));
    }

    @Disabled("DEF-004 open: PATCH with a non-JSON body returns a misleading 400")
    @Test
    @DisplayName("DEF-004 Non-JSON status update returns 415 like POST does")
    void nonJsonPatchReturns415() {
        given().spec(spec).contentType("text/plain").body("status=Closed")
                .when().patch("/api/requests/{id}/status", 1)
                .then().statusCode(415);
    }
}
