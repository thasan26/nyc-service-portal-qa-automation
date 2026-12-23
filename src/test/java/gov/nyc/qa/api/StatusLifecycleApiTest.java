package gov.nyc.qa.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

/**
 * REQ-05 status lifecycle. Allowed: Open -> In Progress -> Closed, and Open -> Closed.
 * Closed is terminal; every other move must return 409.
 */
class StatusLifecycleApiTest extends BaseApiTest {

    private int createOpenRequest() {
        Map<String, Object> body = Map.of(
                "complaint_type", "Missed Collection",
                "borough", "Queens",
                "description", "Trash not collected on Tuesday.",
                "zip_code", "11368");
        return given().spec(spec).body(body).when().post("/api/requests")
                .then().statusCode(201).extract().path("id");
    }

    private void moveTo(int id, String status, int expectedCode) {
        given().spec(spec).body(Map.of("status", status))
                .when().patch("/api/requests/{id}/status", id)
                .then().statusCode(expectedCode);
    }

    @Test
    @DisplayName("TC-API-030 Full happy path Open -> In Progress -> Closed")
    void fullLifecycle() {
        int id = createOpenRequest();
        moveTo(id, "In Progress", 200);
        moveTo(id, "Closed", 200);
        given().spec(spec).when().get("/api/requests/{id}", id)
                .then().body("status", equalTo("Closed"));
    }

    @ParameterizedTest(name = "TC-API-031 {0} -> {1} expects {2}")
    @CsvSource({
            "Open,        Closed,      200",
            "Open,        Open,        409",
            "In Progress, Open,        409",
            "In Progress, In Progress, 409",
            "Closed,      Open,        409",
            "Closed,      In Progress, 409",
            "Closed,      Closed,      409"
    })
    @DisplayName("TC-API-031 State-transition table is enforced")
    void transitionTable(String from, String to, int expectedCode) {
        int id = createOpenRequest();
        if (from.equals("In Progress")) {
            moveTo(id, "In Progress", 200);
        } else if (from.equals("Closed")) {
            moveTo(id, "Closed", 200);
        }
        moveTo(id, to, expectedCode);
    }

    @Test
    @DisplayName("TC-API-032 Unknown status value is rejected with 400")
    void unknownStatusRejected() {
        int id = createOpenRequest();
        moveTo(id, "Resolved", 400);
    }

    @Test
    @DisplayName("TC-API-033 Status change on unknown request returns 404")
    void statusChangeOnMissingRequest() {
        moveTo(99999, "Closed", 404);
    }

    @Test
    @DisplayName("TC-API-034 Rejected transition leaves the record unchanged")
    void rejectedTransitionDoesNotMutate() {
        int id = createOpenRequest();
        moveTo(id, "Closed", 200);
        moveTo(id, "Open", 409);
        given().spec(spec).when().get("/api/requests/{id}", id)
                .then().body("status", equalTo("Closed"));
    }
}
