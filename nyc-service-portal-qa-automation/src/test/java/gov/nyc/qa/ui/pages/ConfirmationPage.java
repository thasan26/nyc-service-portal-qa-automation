package gov.nyc.qa.ui.pages;

import gov.nyc.qa.config.TestConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Page Object for the confirmation shown after a successful submission. */
public class ConfirmationPage {

    private static final By REQUEST_ID = By.id("request-id");

    private final WebDriver driver;

    public ConfirmationPage(WebDriver driver) {
        this.driver = driver;
    }

    ConfirmationPage waitUntilLoaded() {
        new WebDriverWait(driver, Duration.ofSeconds(TestConfig.waitSeconds()))
                .until(ExpectedConditions.visibilityOfElementLocated(REQUEST_ID));
        return this;
    }

    public int requestId() {
        return Integer.parseInt(driver.findElement(REQUEST_ID).getText().trim());
    }

    public String summary(String field) {
        return driver.findElement(By.id("summary-" + field)).getText().trim();
    }

    public String heading() {
        return driver.findElement(By.tagName("h1")).getText().trim();
    }

    public String currentPath() {
        return driver.getCurrentUrl().replaceFirst("^https?://[^/]+", "");
    }
}
