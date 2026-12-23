package gov.nyc.qa.api;

import gov.nyc.qa.support.TestDataLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** REQ-06 the API's reference lists must match the published XML reference data exactly. */
class ReferenceDataApiTest extends BaseApiTest {

    @Test
    @DisplayName("TC-API-040 Complaint types match published reference data")
    void complaintTypesMatchReference() {
        List<String> expected = TestDataLoader.referenceValues("complaintType");
        List<String> actual = given().spec(spec).when().get("/api/reference")
                .then().statusCode(200).extract().jsonPath().getList("complaint_types", String.class);
        assertEquals(expected, actual, "complaint types drifted from complaint_types.xml");
    }

    @Test
    @DisplayName("TC-API-041 Boroughs match published reference data")
    void boroughsMatchReference() {
        List<String> expected = TestDataLoader.referenceValues("borough");
        List<String> actual = given().spec(spec).when().get("/api/reference")
                .then().statusCode(200).extract().jsonPath().getList("boroughs", String.class);
        assertEquals(expected, actual, "boroughs drifted from complaint_types.xml");
    }
}
