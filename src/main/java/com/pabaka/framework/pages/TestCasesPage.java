package com.pabaka.framework.pages;

import com.pabaka.framework.models.TestCaseEntry;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebElement;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The "/test_cases" page: the site's catalogue of practice scenarios, shown as a Bootstrap accordion.
 * Each heading ("Test Case 1: Register User") toggles a collapsible panel holding that scenario's steps.
 * <p>
 * Bootstrap animates the panels: while one slides it carries the class {@code collapsing}, and only once
 * the animation ends does it become {@code collapse in} (open) or plain {@code collapse} (closed). The
 * page object waits for those end states, so a test never reads the steps of a half-open panel or
 * clicks a heading mid-animation (which Bootstrap ignores).
 */
public class TestCasesPage extends BasePage {

    private static final String PATH = "/test_cases";

    private final By heading = By.cssSelector("h2.title");
    private final By caseToggles = By.cssSelector(".panel-group .panel-title a");

    public boolean isLoaded() {
        return driver.getCurrentUrl().contains(PATH) && isDisplayed(heading);
    }

    public TestCasesPage waitUntilLoaded() {
        WaitUtils.waitForUrlContains(PATH);
        waitForVisible(heading);
        return this;
    }

    public String getHeading() {
        return getText(heading);
    }

    /**
     * Every scenario listed on the page, in page order. Accordion headings that are not
     * "Test Case N: title" are skipped.
     */
    public List<TestCaseEntry> getTestCases() {
        return WaitUtils.waitForAllVisible(caseToggles).stream()
                .map(toggle -> TestCaseEntry.parse(toggle.getText()))
                .flatMap(Optional::stream)
                .toList();
    }

    /**
     * Opens the scenario's panel (if it is not open yet) and returns its steps,
     * e.g. {@code "1. Launch browser"}, once the opening animation has finished.
     */
    public List<String> expand(int number) {
        String panelId = panelIdOf(number);
        if (!isPanelOpen(panelId)) {
            click(toggleFor(panelId));
        }
        WaitUtils.waitUntil(d -> isPanelOpen(panelId), "test case " + number + " to expand");
        return WaitUtils.waitForAllVisible(By.cssSelector("#" + panelId + " li")).stream()
                .map(step -> step.getText().trim())
                .filter(step -> !step.isEmpty())
                .toList();
    }

    /**
     * Closes the scenario's panel (if it is open) and waits for the closing animation to finish.
     */
    public TestCasesPage collapse(int number) {
        String panelId = panelIdOf(number);
        if (!isPanelClosed(panelId)) {
            click(toggleFor(panelId));
        }
        WaitUtils.waitUntil(d -> isPanelClosed(panelId), "test case " + number + " to collapse");
        return this;
    }

    public boolean isExpanded(int number) {
        return isPanelOpen(panelIdOf(number));
    }

    public boolean isCollapsed(int number) {
        return isPanelClosed(panelIdOf(number));
    }

    // ---------------------------------------------------------------- accordion internals

    /**
     * Id of the panel a heading toggles, read from its {@code href="#collapseN"}. Looked up by the test case
     * number in the heading text rather than assumed from the number, so a renumbered page cannot make the
     * page object open the wrong scenario.
     */
    private String panelIdOf(int number) {
        WebElement toggle = WaitUtils.waitForAllVisible(caseToggles).stream()
                .filter(t -> TestCaseEntry.parse(t.getText()).map(e -> e.number() == number).orElse(false))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("No \"Test Case " + number + "\" on " + PATH));
        String href = toggle.getDomAttribute("href");
        if (href == null || !href.startsWith("#") || href.length() < 2) {
            throw new IllegalStateException("Test case " + number + " heading does not point to a panel: " + href);
        }
        return href.substring(1);
    }

    private By toggleFor(String panelId) {
        return By.cssSelector(".panel-title a[href='#" + panelId + "']");
    }

    private boolean isPanelOpen(String panelId) {
        WebElement panel = driver.findElement(By.id(panelId));
        return hasClass(panel, "in") && !hasClass(panel, "collapsing") && panel.isDisplayed();
    }

    private boolean isPanelClosed(String panelId) {
        WebElement panel = driver.findElement(By.id(panelId));
        return !hasClass(panel, "collapsing") && !panel.isDisplayed();
    }

    private static boolean hasClass(WebElement element, String cssClass) {
        String classes = element.getDomAttribute("class");
        return classes != null && Arrays.asList(classes.trim().split("\\s+")).contains(cssClass);
    }
}
