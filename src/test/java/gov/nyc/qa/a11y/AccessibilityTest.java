package gov.nyc.qa.a11y;

import com.deque.html.axecore.results.Results;
import com.deque.html.axecore.results.Rule;
import com.deque.html.axecore.selenium.AxeBuilder;
import gov.nyc.qa.ui.BaseUiTest;
import gov.nyc.qa.ui.pages.ReportIssuePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * REQ-10 automated WCAG 2.1 A/AA checks with axe-core on every page and state.
 * Automated scans catch roughly a third of WCAG issues, so these run alongside the
 * keyboard tests and the manual checklist in docs/TEST_PLAN.md, not instead of them.
 */
@Tag("a11y")
class AccessibilityTest extends BaseUiTest {

    private static final List<String> WCAG_TAGS = List.of("wcag2a", "wcag2aa", "wcag21a", "wcag21aa");

    private void assertNoViolations(String pageName) {
        Results results = new AxeBuilder().withTags(WCAG_TAGS).analyze(driver);
        List<Rule> violations = results.getViolations();
        String report = violations.stream()
                .map(v -> String.format("  [%s] %s (%d nodes) %s", v.getImpact(), v.getId(), v.getNodes().size(), v.getHelpUrl()))
                .collect(Collectors.joining("\n"));
        assertTrue(violations.isEmpty(), pageName + " has WCAG violations:\n" + report);
    }

    @ParameterizedTest(name = "TC-A11Y-001 axe scan {0}")
    @ValueSource(strings = {"/", "/requests", "/requests?borough=Queens", "/confirmation/1", "/confirmation/99999"})
    @DisplayName("TC-A11Y-001 Page has no WCAG 2.1 AA violations")
    void pageHasNoViolations(String path) {
        driver.get(baseUrl + path);
        assertNoViolations(path);
    }

    @Test
    @DisplayName("TC-A11Y-002 Form in its error state has no WCAG 2.1 AA violations")
    void errorStateHasNoViolations() {
        new ReportIssuePage(driver).open(baseUrl).enterZip("abc").submitExpectingErrors();
        assertNoViolations("form error state");
    }
}
