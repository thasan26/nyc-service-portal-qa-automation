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
import java.util.Map;

/** Page Object for the "Report an issue" form. Tests talk to this class, never to raw locators. */
public class ReportIssuePage {

    private static final By COMPLAINT_TYPE = By.id("complaint_type");
    private static final By ZIP = By.id("zip_code");
    private static final By DESCRIPTION = By.id("description");
    private static final By EMAIL = By.id("contact_email");
    private static final By SUBMIT = By.id("submit-btn");
    private static final By ERROR_SUMMARY = By.id("error-summary");
    private static final By ERROR_SUMMARY_ITEMS = By.cssSelector("#error-summary li a");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public ReportIssuePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(TestConfig.waitSeconds()));
    }

    public ReportIssuePage open(String baseUrl) {
        driver.get(baseUrl + "/");
        wait.until(ExpectedConditions.visibilityOfElementLocated(COMPLAINT_TYPE));
        return this;
    }

    public ReportIssuePage selectComplaintType(String type) {
        new Select(driver.findElement(COMPLAINT_TYPE)).selectByVisibleText(type);
        return this;
    }

    public ReportIssuePage chooseBorough(String borough) {
        // Click the visible label, the way a user would, rather than the hidden radio input.
        driver.findElement(By.xpath("//fieldset//label[normalize-space()='" + borough + "']")).click();
        return this;
    }

    public ReportIssuePage enterZip(String zip) {
        type(ZIP, zip);
        return this;
    }

    public ReportIssuePage enterDescription(String text) {
        type(DESCRIPTION, text);
        return this;
    }

    public ReportIssuePage enterEmail(String email) {
        type(EMAIL, email);
        return this;
    }

    /** Fills every field present in the map (keys match API field names). */
    public ReportIssuePage fill(Map<String, Object> data) {
        if (notBlank(data.get("complaint_type"))) selectComplaintType(data.get("complaint_type").toString());
        if (notBlank(data.get("borough"))) chooseBorough(data.get("borough").toString());
        if (data.get("zip_code") != null) enterZip(data.get("zip_code").toString());
        if (data.get("description") != null) enterDescription(data.get("description").toString());
        if (data.get("contact_email") != null) enterEmail(data.get("contact_email").toString());
        return this;
    }

    public ConfirmationPage submitExpectingSuccess() {
        driver.findElement(SUBMIT).click();
        return new ConfirmationPage(driver).waitUntilLoaded();
    }

    public ReportIssuePage submitExpectingErrors() {
        driver.findElement(SUBMIT).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(ERROR_SUMMARY));
        return this;
    }

    public List<String> errorSummaryMessages() {
        return driver.findElements(ERROR_SUMMARY_ITEMS).stream().map(WebElement::getText).toList();
    }

    public String errorSummaryRole() {
        return driver.findElement(ERROR_SUMMARY).getAttribute("role");
    }

    public boolean hasInlineError(String field) {
        return !driver.findElements(By.id(field + "-error")).isEmpty();
    }

    public String ariaInvalid(String fieldId) {
        return driver.findElement(By.id(fieldId)).getAttribute("aria-invalid");
    }

    public String ariaDescribedBy(String fieldId) {
        return driver.findElement(By.id(fieldId)).getAttribute("aria-describedby");
    }

    public String value(String fieldId) {
        return driver.findElement(By.id(fieldId)).getAttribute("value");
    }

    public String selectedComplaintType() {
        return new Select(driver.findElement(COMPLAINT_TYPE)).getFirstSelectedOption().getText();
    }

    public String pageTitle() {
        return driver.getTitle();
    }

    /** Clicks an error-summary link and returns the id of the element that now has focus. */
    public String followErrorLink(int index) {
        driver.findElements(ERROR_SUMMARY_ITEMS).get(index).click();
        return driver.switchTo().activeElement().getAttribute("id");
    }

    private void type(By locator, String text) {
        WebElement el = driver.findElement(locator);
        el.clear();
        el.sendKeys(text);
    }

    private static boolean notBlank(Object o) {
        return o != null && !o.toString().isBlank();
    }
}
