package com.pabaka.framework.pages;

import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;

/**
 * The confirmation shown after a successful payment ("/payment_done/&lt;amount&gt;"): an
 * "Order Placed!" heading, a congratulations message, a "Download Invoice" link and a
 * Continue button back to the home page.
 * <p>
 * Note: the heading uses the site's {@code .title} style, which may be rendered in upper case,
 * and WebDriver returns text as rendered, so tests should compare it ignoring case.
 */
public class OrderPlacedPage extends BasePage {

    private static final String PATH = "/payment_done";
    public static final String ORDER_PLACED_HEADING = "Order Placed!";
    public static final String CONFIRMATION_MESSAGE = "Congratulations! Your order has been confirmed!";

    private final By heading = By.cssSelector("h2[data-qa='order-placed']");
    private final By confirmationMessage = By.cssSelector("h2[data-qa='order-placed'] + p");
    private final By downloadInvoiceLink = By.cssSelector("a[href^='/download_invoice/']");
    private final By continueButton = By.cssSelector("a[data-qa='continue-button']");

    public OrderPlacedPage waitUntilLoaded() {
        WaitUtils.waitForUrlContains(PATH);
        waitForVisible(heading);
        return this;
    }

    public String getHeading() {
        return getText(heading);
    }

    public String getConfirmationMessage() {
        return getText(confirmationMessage);
    }

    public boolean isDownloadInvoiceDisplayed() {
        return isDisplayed(downloadInvoiceLink);
    }

    public HomePage clickContinue() {
        click(continueButton);
        return new HomePage();
    }
}
