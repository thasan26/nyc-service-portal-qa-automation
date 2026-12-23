package gov.nyc.qa.ui;

import gov.nyc.qa.ui.pages.ReportIssuePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** REQ-08 error handling in the browser must be both correct and accessible. */
class FormValidationUiTest extends BaseUiTest {

    @Test
    @DisplayName("TC-UI-010 Empty submission lists all four required-field errors")
    void emptySubmissionShowsAllErrors() {
        ReportIssuePage page = new ReportIssuePage(driver).open(baseUrl).submitExpectingErrors();

        List<String> messages = page.errorSummaryMessages();
        assertAll(
                () -> assertEquals(4, messages.size(), "error summary: " + messages),
                () -> assertTrue(page.pageTitle().startsWith("Error:"), "title should announce the error state"),
                () -> assertEquals("alert", page.errorSummaryRole(), "summary must be announced by screen readers"),
                () -> assertTrue(page.hasInlineError("complaint_type")),
                () -> assertTrue(page.hasInlineError("borough")),
                () -> assertTrue(page.hasInlineError("zip_code")),
                () -> assertTrue(page.hasInlineError("description"))
        );
    }

    @Test
    @DisplayName("TC-UI-011 Invalid ZIP is flagged with aria-invalid and linked error text")
    void invalidZipIsAccessiblyFlagged() {
        ReportIssuePage page = new ReportIssuePage(driver).open(baseUrl)
                .selectComplaintType("Pothole")
                .chooseBorough("Queens")
                .enterZip("90210")
                .enterDescription("Pothole in the right lane on Queens Blvd.")
                .submitExpectingErrors();

        assertAll(
                () -> assertEquals(List.of("ZIP code must be a valid 5-digit NYC ZIP."), page.errorSummaryMessages()),
                () -> assertEquals("true", page.ariaInvalid("zip_code")),
                () -> assertTrue(page.ariaDescribedBy("zip_code").contains("zip_code-error"),
                        "error text must be programmatically linked to the input")
        );
    }

    @Test
    @DisplayName("TC-UI-012 User input is preserved after a validation error")
    void inputPreservedAfterError() {
        String description = "Street light out at the corner of Broadway and 137th.";
        ReportIssuePage page = new ReportIssuePage(driver).open(baseUrl)
                .selectComplaintType("Street Light Condition")
                .chooseBorough("Manhattan")
                .enterZip("10031")
                .enterDescription(description)
                .enterEmail("not-an-email")
                .submitExpectingErrors();

        assertAll(
                () -> assertEquals("Street Light Condition", page.selectedComplaintType()),
                () -> assertEquals("10031", page.value("zip_code")),
                () -> assertEquals(description, page.value("description")),
                () -> assertEquals("not-an-email", page.value("contact_email")),
                () -> assertEquals("true", page.ariaInvalid("contact_email"))
        );
    }

    @Test
    @DisplayName("TC-UI-013 Error summary link moves focus to the field in error")
    void errorLinkMovesFocus() {
        ReportIssuePage page = new ReportIssuePage(driver).open(baseUrl)
                .selectComplaintType("Pothole")
                .chooseBorough("Bronx")
                .enterZip("10451")
                .enterDescription("short")
                .submitExpectingErrors();

        assertEquals("description", page.followErrorLink(0));
    }
}
