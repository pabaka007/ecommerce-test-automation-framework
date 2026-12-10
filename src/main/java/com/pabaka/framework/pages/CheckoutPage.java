package com.pabaka.framework.pages;

import com.pabaka.framework.models.AddressDetails;
import com.pabaka.framework.models.CartItem;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * The checkout page ("/checkout"), reachable only when logged in. It shows:
 * <ul>
 *     <li>"Address Details": a delivery and a billing address block, both taken from the account;</li>
 *     <li>"Review Your Order": the cart rows (same markup as the cart page) and a "Total Amount" row;</li>
 *     <li>an optional order comment and the "Place Order" button that leads to payment.</li>
 * </ul>
 */
public class CheckoutPage extends BasePage {

    private static final String PATH = "/checkout";

    private final By deliveryAddress = By.id("address_delivery");
    private final By billingAddress = By.id("address_invoice");
    private final By orderRows = By.cssSelector("#cart_info tbody tr[id^='product-']");
    private final By totalAmount = By.xpath(
            "//table[@id='cart_info']//tr[.//*[normalize-space()='Total Amount']]//p[contains(@class,'cart_total_price')]");
    private final By commentTextArea = By.cssSelector("textarea[name='message']");
    private final By placeOrderButton = By.cssSelector("a[href='/payment']");

    // Relative to an address block
    private final By addressFullName = By.cssSelector("li.address_firstname");
    private final By addressStreetLines = By.cssSelector("li.address_address1");
    private final By addressCityStateZip = By.cssSelector("li.address_city");
    private final By addressCountry = By.cssSelector("li.address_country_name");
    private final By addressPhone = By.cssSelector("li.address_phone");

    public CheckoutPage waitUntilLoaded() {
        WaitUtils.waitForUrlContains(PATH);
        waitForVisible(deliveryAddress);
        return this;
    }

    public AddressDetails getDeliveryAddress() {
        return readAddress(waitForVisible(deliveryAddress));
    }

    public AddressDetails getBillingAddress() {
        return readAddress(waitForVisible(billingAddress));
    }

    /**
     * Product rows of "Review Your Order", in the same {@link CartItem} form as the cart page,
     * so a test can assert that checkout shows exactly what was in the cart.
     */
    public List<CartItem> getOrderItems() {
        return driver.findElements(orderRows).stream()
                .map(CartTableRow::toCartItem)
                .toList();
    }

    /** The "Total Amount" as displayed, e.g. {@code "Rs. 1500"}. */
    public String getTotalAmount() {
        return getText(totalAmount);
    }

    public CheckoutPage enterComment(String comment) {
        type(commentTextArea, comment);
        return this;
    }

    public PaymentPage placeOrder() {
        click(placeOrderButton);
        return new PaymentPage().waitUntilLoaded();
    }

    private AddressDetails readAddress(WebElement block) {
        return new AddressDetails(
                textOf(block, addressFullName),
                block.findElements(addressStreetLines).stream()
                        .map(line -> normalizeSpace(line.getText()))
                        .toList(),
                textOf(block, addressCityStateZip),
                textOf(block, addressCountry),
                textOf(block, addressPhone));
    }

    private static String textOf(WebElement block, By locator) {
        return normalizeSpace(block.findElement(locator).getText());
    }

    /**
     * The city/state/zip line is split over several source lines in the HTML; collapsing
     * whitespace makes the comparison independent of how the markup is formatted.
     */
    private static String normalizeSpace(String text) {
        return text.replaceAll("\\s+", " ").trim();
    }
}
