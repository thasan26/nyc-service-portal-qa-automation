package gov.nyc.qa.ui;

import gov.nyc.qa.ui.pages.RequestsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** REQ-09 list page shows the same data the API returns. */
class RequestsListUiTest extends BaseUiTest {

    @Test
    @DisplayName("TC-UI-020 Unfiltered list shows every seeded request")
    void unfilteredListShowsAll() {
        RequestsPage page = new RequestsPage(driver).open(baseUrl);
        assertAll(
                () -> assertEquals(24, page.rowCount()),
                () -> assertEquals("24 requests found", page.resultCountText())
        );
    }

    @ParameterizedTest(name = "TC-UI-021 filter {0} matches API")
    @ValueSource(strings = {"Bronx", "Brooklyn", "Manhattan", "Queens", "Staten Island"})
    @DisplayName("TC-UI-021 Borough filter shows only that borough and matches the API count")
    void boroughFilterMatchesApi(String borough) {
        int apiCount = given().baseUri(baseUrl).queryParam("borough", borough)
                .when().get("/api/requests").then().statusCode(200).extract().path("count");

        RequestsPage page = new RequestsPage(driver).open(baseUrl).filterBy(borough);

        assertAll(
                () -> assertEquals(apiCount, page.rowCount(), "UI and API disagree on row count"),
                () -> assertTrue(page.boroughColumn().stream().allMatch(borough::equals),
                        "unexpected borough in " + page.boroughColumn())
        );
    }
}
