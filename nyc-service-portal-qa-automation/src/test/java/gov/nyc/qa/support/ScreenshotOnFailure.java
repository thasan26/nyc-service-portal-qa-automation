package gov.nyc.qa.support;

import gov.nyc.qa.ui.BaseUiTest;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Saves a PNG and the page source to target/failure-artifacts when a UI test fails.
 * Runs right after the test method and before @AfterEach, so the browser is still open.
 * CI uploads this folder as a build artifact to speed up defect triage.
 */
public class ScreenshotOnFailure implements AfterTestExecutionCallback {

    @Override
    public void afterTestExecution(ExtensionContext context) throws Exception {
        if (context.getExecutionException().isEmpty()) {
            return;
        }
        Object instance = context.getRequiredTestInstance();
        if (!(instance instanceof BaseUiTest uiTest) || uiTest.getDriver() == null) {
            return;
        }
        WebDriver driver = uiTest.getDriver();
        String name = (context.getRequiredTestClass().getSimpleName() + "_" + context.getDisplayName())
                .replaceAll("[^A-Za-z0-9_-]+", "_");
        Path dir = Path.of("target", "failure-artifacts");
        Files.createDirectories(dir);

        Path png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
        Files.copy(png, dir.resolve(name + ".png"), StandardCopyOption.REPLACE_EXISTING);
        Files.writeString(dir.resolve(name + ".html"), driver.getPageSource());
    }
}
