package gov.nyc.qa.api;

import gov.nyc.qa.config.TestConfig;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

/**
 * Shared setup for API tests: base URI, JSON defaults, failure logging,
 * and a data reset before every test so tests never depend on each other.
 */
@Tag("api")
public abstract class BaseApiTest {

    protected static RequestSpecification spec;

    @BeforeAll
    static void configureRestAssured() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails(LogDetail.ALL);
        spec = new RequestSpecBuilder()
                .setBaseUri(TestConfig.baseUrl())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .build();
    }

    @BeforeEach
    void resetTestData() {
        given().spec(spec)
                .when().post("/api/test/reset")
                .then().statusCode(200).body("status", equalTo("reset"));
    }
}
