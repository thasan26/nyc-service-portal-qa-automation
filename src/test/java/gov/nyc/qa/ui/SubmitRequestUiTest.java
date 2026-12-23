package gov.nyc.qa.ui;

import gov.nyc.qa.support.TestDataLoader;
import gov.nyc.qa.ui.pages.ConfirmationPage;
import gov.nyc.qa.ui.pages.ReportIssuePage;
import gov.nyc.qa.ui.pages.RequestsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** REQ-07 end-to-end submission through the browser, cross-checked against the API. */
class SubmitRequestUiTest extends BaseUiTest {

    @Tag("smoke")
    @Test
    @DisplayName("TC-UI-001 Valid form submission shows confirmation with request details")
    void validSubmissionShowsConfirmation() {
        Map<String, Object> data = TestDataLoader.validRequests().get(0);

        ConfirmationPage confirmation = new ReportIssuePage(driver)
                .open(baseUrl)
                .fill(data)
                .submitExpectingSuccess();

        assertAll(
                () -> assertEquals("Request submitted", confirmation.heading()),
                () -> assertEquals(data.get("complaint_type"), confirmation.summary("complaint_type")),
                () -> assertEquals(data.get("borough"), confirmation.summary("borough")),
                () -> assertEquals(data.get("zip_code"), confirmation.summary("zip_code")),
                () -> assertEquals("Open", confirmation.summary("status")),
                () -> assertEquals("/confirmation/" + confirmation.requestId(), confirmation.currentPath())
        );
    }

    @Test
    @DisplayName("TC-UI-002 Request submitted in the UI is persisted and visible through the API")
    void uiSubmissionPersistsToApi() {
        Map<String, Object> data = TestDataLoader.validRequests().get(1);
        int id = new ReportIssuePage(driver).open(baseUrl).fill(data).submitExpectingSuccess().requestId();

        given().baseUri(baseUrl).when().get("/api/requests/{id}", id)
                .then().statusCode(200)
                .body("complaint_type", equalTo(data.get("complaint_type")))
                .body("borough", equalTo(data.get("borough")))
                .body("description", equalTo(data.get("description")))
                .body("status", equalTo("Open"));
    }

    @Test
    @DisplayName("TC-UI-003 New request appears in the requests list for its borough")
    void newRequestAppearsInList() {
        Map<String, Object> data = TestDataLoader.validRequests().get(2);
        int id = new ReportIssuePage(driver).open(baseUrl).fill(data).submitExpectingSuccess().requestId();

        RequestsPage list = new RequestsPage(driver).open(baseUrl).filterBy(data.get("borough").toString());
        assertTrue(list.containsRequestId(id), "request " + id + " missing from filtered list");
    }
}
