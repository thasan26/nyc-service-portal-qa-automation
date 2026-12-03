package gov.nyc.qa.ui.pages;

import gov.nyc.qa.config.TestConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/** Page Object for the "View requests" table and its borough filter. */
public class RequestsPage {

    private static final By TABLE = By.id("requests-table");
    private static final By FILTER = By.id("borough-filter");
    private static final By FILTER_BTN = By.id("filter-btn");
    private static final By RESULT_COUNT = By.id("result-count");
    private static final By ROWS = By.cssSelector("#requests-table tbody tr");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public RequestsPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(TestConfig.waitSeconds()));
    }

    public RequestsPage open(String baseUrl) {
        driver.get(baseUrl + "/requests");
        wait.until(ExpectedConditions.visibilityOfElementLocated(TABLE));
        return this;
    }

    public RequestsPage filterBy(String borough) {
        new Select(driver.findElement(FILTER)).selectByVisibleText(borough);
        WebElement oldTable = driver.findElement(TABLE);
        driver.findElement(FILTER_BTN).click();
        wait.until(ExpectedConditions.stalenessOf(oldTable));   // full page reload
        wait.until(ExpectedConditions.visibilityOfElementLocated(TABLE));
        return this;
    }

    public int rowCount() {
        return driver.findElements(ROWS).size();
    }

    public List<String> boroughColumn() {
        return driver.findElements(By.cssSelector("#requests-table tbody td.col-borough"))
                .stream().map(e -> e.getText().trim()).toList();
    }

    public String resultCountText() {
        return driver.findElement(RESULT_COUNT).getText().trim();
    }

    public boolean containsRequestId(int id) {
        return !driver.findElements(By.cssSelector("#requests-table tbody tr[data-id='" + id + "']")).isEmpty();
    }
}
