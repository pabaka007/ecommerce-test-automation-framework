package com.pabaka.framework.utils;

import com.pabaka.framework.config.ConfigReader;
import com.pabaka.framework.driver.DriverManager;
import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

/**
 * Central place for explicit waits. Every wait is bound to the current thread's
 * WebDriver (via {@link DriverManager}), so it is safe to use in parallel runs.
 * <p>
 * The default timeout comes from {@code explicit.wait.seconds}; each method also has
 * an overload that takes a custom {@link Duration} for slow operations.
 * Stale element exceptions are ignored while polling, because the DOM may be
 * re-rendered between the lookup and the condition check.
 */
public final class WaitUtils {

    private WaitUtils() {
    }

    public static Duration defaultTimeout() {
        return Duration.ofSeconds(ConfigReader.getInt("explicit.wait.seconds"));
    }

    private static WebDriverWait newWait(Duration timeout) {
        WebDriverWait wait = new WebDriverWait(DriverManager.getDriver(), timeout);
        wait.ignoring(StaleElementReferenceException.class);
        return wait;
    }

    public static WebElement waitForVisible(By locator) {
        return waitForVisible(locator, defaultTimeout());
    }

    public static WebElement waitForVisible(By locator, Duration timeout) {
        return newWait(timeout).until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    /**
     * Waits until the element is in the DOM, whether or not it is visible
     * (e.g. a natively hidden, custom-styled checkbox).
     */
    public static WebElement waitForPresence(By locator) {
        return newWait(defaultTimeout()).until(ExpectedConditions.presenceOfElementLocated(locator));
    }

    public static List<WebElement> waitForAllVisible(By locator) {
        return newWait(defaultTimeout()).until(ExpectedConditions.visibilityOfAllElementsLocatedBy(locator));
    }

    public static WebElement waitForClickable(By locator) {
        return waitForClickable(locator, defaultTimeout());
    }

    public static WebElement waitForClickable(By locator, Duration timeout) {
        return newWait(timeout).until(ExpectedConditions.elementToBeClickable(locator));
    }

    public static boolean waitForInvisible(By locator) {
        return newWait(defaultTimeout()).until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    public static boolean waitForTextPresent(By locator, String text) {
        return newWait(defaultTimeout()).until(ExpectedConditions.textToBePresentInElementLocated(locator, text));
    }

    /**
     * Waits until a previously found element is detached from the DOM, i.e. the page
     * (or that part of it) has been reloaded. Useful after a form submit that lands on
     * a page looking similar to the current one.
     */
    public static boolean waitForStaleness(WebElement element) {
        return newWait(defaultTimeout()).until(ExpectedConditions.stalenessOf(element));
    }

    public static boolean waitForUrlContains(String fragment) {
        return newWait(defaultTimeout()).until(ExpectedConditions.urlContains(fragment));
    }

    public static boolean waitForTitleIs(String title) {
        return newWait(defaultTimeout()).until(ExpectedConditions.titleIs(title));
    }

    public static Alert waitForAlert() {
        return newWait(defaultTimeout()).until(ExpectedConditions.alertIsPresent());
    }

    /**
     * Waits for a custom condition that no {@link ExpectedConditions} factory covers, e.g. "the carousel
     * has finished sliding". The condition is polled until it returns a non-null, non-false value, and
     * {@code description} ends up in the timeout message, so a failure says what was being waited for.
     */
    public static <T> T waitUntil(Function<WebDriver, T> condition, String description) {
        return newWait(defaultTimeout())
                .withMessage("Timed out waiting for " + description)
                .until(condition);
    }

    /**
     * Waits until the browser reports {@code document.readyState == "complete"}.
     */
    public static void waitForPageLoad() {
        newWait(defaultTimeout()).until(driver ->
                "complete".equals(((JavascriptExecutor) driver).executeScript("return document.readyState")));
    }
}
