package gov.nyc.qa.a11y;

import gov.nyc.qa.ui.BaseUiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** REQ-11 the form must be fully usable with a keyboard alone (WCAG 2.1.1, 2.4.1, 2.4.3). */
@Tag("a11y")
class KeyboardNavigationTest extends BaseUiTest {

    private String focusedKey() {
        WebElement el = driver.switchTo().activeElement();
        String id = el.getAttribute("id");
        return (id != null && !id.isBlank()) ? id : el.getText().trim();
    }

    @Test
    @DisplayName("TC-A11Y-010 First Tab reaches a working skip link")
    void skipLinkIsFirstFocusable() {
        driver.get(baseUrl + "/");
        new Actions(driver).sendKeys(Keys.TAB).perform();
        WebElement focused = driver.switchTo().activeElement();
        assertEquals("Skip to main content", focused.getText().trim());

        focused.sendKeys(Keys.ENTER);
        assertTrue(driver.getCurrentUrl().endsWith("#main"), "skip link should jump to #main");
    }

    @Test
    @DisplayName("TC-A11Y-011 Tab order follows the visual order of the form")
    void tabOrderIsLogical() {
        driver.get(baseUrl + "/");
        List<String> order = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            new Actions(driver).sendKeys(Keys.TAB).perform();
            order.add(focusedKey());
        }
        assertEquals(List.of("Skip to main content", "Report an issue", "View requests",
                "complaint_type", "borough-1", "zip_code", "description", "contact_email", "submit-btn"), order);
    }

    @Test
    @DisplayName("TC-A11Y-012 Request can be submitted using only the keyboard")
    void keyboardOnlySubmission() {
        driver.get(baseUrl + "/");
        Actions keys = new Actions(driver);
        // Skip link, 2 nav links, then the complaint type select
        keys.sendKeys(Keys.TAB, Keys.TAB, Keys.TAB, Keys.TAB).perform();
        assertEquals("complaint_type", focusedKey());
        keys.sendKeys(Keys.ARROW_DOWN).perform();                      // first complaint type
        keys.sendKeys(Keys.TAB, Keys.SPACE).perform();                 // focus + select first borough
        keys.sendKeys(Keys.TAB, "10451").perform();                    // Bronx ZIP
        keys.sendKeys(Keys.TAB, "Loud music after midnight on weekdays.").perform();
        keys.sendKeys(Keys.TAB, Keys.TAB, Keys.ENTER).perform();       // skip email, press submit

        new WebDriverWait(driver, Duration.ofSeconds(10))
                .until(ExpectedConditions.visibilityOfElementLocated(By.id("request-id")));
        assertEquals("Open", driver.findElement(By.id("summary-status")).getText().trim());
    }
}
