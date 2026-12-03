package gov.nyc.qa.ui;

import gov.nyc.qa.config.TestConfig;
import gov.nyc.qa.support.ScreenshotOnFailure;
import io.restassured.RestAssured;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;

/**
 * One fresh headless Chrome per test for isolation. Selenium Manager resolves
 * the matching chromedriver automatically. Screenshots are saved on failure.
 */
@Tag("ui")
@ExtendWith(ScreenshotOnFailure.class)
public abstract class BaseUiTest {

    protected WebDriver driver;
    protected final String baseUrl = TestConfig.baseUrl();

    @BeforeEach
    void startBrowser() {
        RestAssured.given().baseUri(baseUrl).post("/api/test/reset").then().statusCode(200);

        ChromeOptions options = new ChromeOptions();
        if (TestConfig.headless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1280,900", "--no-sandbox", "--disable-dev-shm-usage");
        driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
    }

    @AfterEach
    void stopBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    public WebDriver getDriver() {
        return driver;
    }
}
