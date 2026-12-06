package com.pabaka.framework.pages;

import com.pabaka.framework.driver.DriverManager;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

/**
 * Common actions for all page objects. Every interaction waits explicitly
 * (through {@link WaitUtils}) for the element's state instead of using
 * Thread.sleep or implicit waits.
 */
public abstract class BasePage {

    protected final WebDriver driver;

    protected BasePage() {
        this.driver = DriverManager.getDriver();
    }

    protected WebElement waitForVisible(By locator) {
        return WaitUtils.waitForVisible(locator);
    }

    protected void click(By locator) {
        WaitUtils.waitForClickable(locator).click();
    }

    protected void type(By locator, String text) {
        WebElement element = waitForVisible(locator);
        element.clear();
        element.sendKeys(text);
    }

    protected String getText(By locator) {
        return waitForVisible(locator).getText().trim();
    }

    protected boolean isDisplayed(By locator) {
        try {
            return waitForVisible(locator).isDisplayed();
        } catch (TimeoutException e) {
            return false;
        }
    }

    /**
     * Current value of an input. Reads the live DOM property, so it reflects what was typed
     * or pre-filled by the server, not just the HTML attribute.
     */
    protected String getValue(By locator) {
        return waitForVisible(locator).getDomProperty("value");
    }

    protected void selectByVisibleText(By locator, String text) {
        new Select(waitForVisible(locator)).selectByVisibleText(text);
    }

    protected void selectByValue(By locator, String value) {
        new Select(waitForVisible(locator)).selectByValue(value);
    }

    /**
     * Puts a checkbox or radio button into the requested state, clicking only if needed
     * (so calling it twice never toggles the box back).
     * <p>
     * The site styles these inputs with a JS plugin that hides the native element, so
     * Selenium may not treat the input itself as clickable. The input is used to read the
     * state, and its associated {@code <label for=...>} is clicked to change it, which is
     * exactly what a real user does.
     */
    protected void setChecked(By inputLocator, boolean checked) {
        WebElement input = WaitUtils.waitForPresence(inputLocator);
        if (input.isSelected() != checked) {
            click(By.cssSelector("label[for='" + input.getDomAttribute("id") + "']"));
        }
    }

    public String getTitle() {
        return driver.getTitle();
    }
}
