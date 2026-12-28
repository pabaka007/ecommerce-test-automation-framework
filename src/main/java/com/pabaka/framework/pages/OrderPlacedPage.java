package com.pabaka.framework.pages;

import com.pabaka.framework.downloads.BrowserSessionDownloader;
import com.pabaka.framework.downloads.DownloadedFile;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;

/**
 * The confirmation shown after a successful payment ("/payment_done/&lt;amount&gt;"): an
 * "Order Placed!" heading, a congratulations message, a "Download Invoice" link and a
 * Continue button back to the home page.
 * <p>
 * The invoice link is {@code /download_invoice/<amount>}, and the server builds the invoice for the user of
 * the current session. {@link #downloadInvoice()} therefore fetches it with the browser's own session (see
 * {@link BrowserSessionDownloader}) instead of relying on the browser's downloads folder, so it works the
 * same on a local browser and on Selenium Grid.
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

    /**
     * Absolute URL of the "Download Invoice" link, as the browser resolved it.
     */
    public String getInvoiceUrl() {
        return waitForVisible(downloadInvoiceLink).getDomProperty("href");
    }

    /**
     * Downloads the invoice the way the logged-in user's click would, and returns it in memory.
     */
    public DownloadedFile downloadInvoice() {
        return BrowserSessionDownloader.download(getInvoiceUrl());
    }

    public HomePage clickContinue() {
        click(continueButton);
        return new HomePage();
    }
}
