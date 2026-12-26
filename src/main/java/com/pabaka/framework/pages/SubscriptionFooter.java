package com.pabaka.framework.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * The "Subscription" newsletter box in the site-wide footer: one email field and an arrow button.
 * <p>
 * Like {@link CatalogSidebar} it is a page <i>component</i>: the same footer is rendered on every
 * page, so it is reached through {@code footer()} on the pages that need it (for example
 * {@link HomePage#footer()} and {@link CartPage#footer()}) instead of copying its locators into each
 * of them.
 * <p>
 * Subscribing does not navigate: the page sends the email in the background and then reveals a
 * success banner that is already in the DOM but hidden. That is why the result is read by waiting
 * for the banner to become <i>visible</i>, never by checking that it is present.
 */
public class SubscriptionFooter extends BasePage {

    public static final String SUCCESS_TEXT = "You have been successfully subscribed!";

    private final By heading = By.cssSelector("footer .single-widget h2");
    private final By emailInput = By.id("susbscribe_email"); // sic: the site's own id
    private final By subscribeButton = By.id("subscribe");
    private final By successBanner = By.id("success-subscribe");

    public boolean isDisplayed() {
        return isDisplayed(emailInput);
    }

    /**
     * Footer heading as rendered. The theme upper-cases it, so compare case-insensitively.
     */
    public String getHeading() {
        return getText(heading);
    }

    /**
     * Types the email and clicks the arrow button. Selenium scrolls the footer into view before
     * clicking, so the caller does not need to scroll.
     */
    public SubscriptionFooter subscribe(String email) {
        type(emailInput, email);
        click(subscribeButton);
        return this;
    }

    /**
     * Waits for the success banner (shown once the background request has finished) and returns its text.
     */
    public String getSuccessMessage() {
        return getText(successBanner);
    }

    /**
     * Checks the success banner without waiting, for negative checks.
     */
    public boolean isSuccessMessageShown() {
        return driver.findElements(successBanner).stream().anyMatch(WebElement::isDisplayed);
    }

    /**
     * Browser-native validation message of the email field ({@code type="email"}); an empty string means
     * the browser considers the value a valid email address.
     */
    public String getEmailValidationMessage() {
        return waitForVisible(emailInput).getDomProperty("validationMessage");
    }

    public String getEnteredEmail() {
        return getValue(emailInput);
    }
}
