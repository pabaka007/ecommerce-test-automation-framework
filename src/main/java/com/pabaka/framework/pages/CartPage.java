package com.pabaka.framework.pages;

import com.pabaka.framework.models.CartItem;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebElement;

import java.util.List;
import java.util.Optional;

/**
 * The shopping cart ("/view_cart"): one table row per product with name, unit price,
 * quantity and line total, a delete ("X") link per row, and "Proceed To Checkout".
 * <p>
 * An empty cart shows a "Cart is empty!" message instead of rows. The message is already
 * in the DOM (hidden) when the cart has items, and the page's script reveals it when the
 * last row is deleted, so emptiness is checked by visibility, not by presence.
 */
public class CartPage extends BasePage {

    private static final String PATH = "/view_cart";
    public static final String EMPTY_CART_TEXT = "Cart is empty!";

    private final By cartSection = By.id("cart_items");
    private final By rows = By.cssSelector("#cart_info_table tbody tr");
    private final By emptyCartMessage = By.id("empty_cart");
    private final By proceedToCheckoutButton = By.cssSelector("a.check_out");

    // Relative to a single row (the other cells are read by CartTableRow)
    private final By rowDeleteLink = By.cssSelector("td.cart_delete a.cart_quantity_delete");

    public CartPage waitUntilLoaded() {
        WaitUtils.waitForUrlContains(PATH);
        waitForVisible(cartSection);
        return this;
    }

    public boolean isLoaded() {
        return driver.getCurrentUrl().contains(PATH) && isDisplayed(cartSection);
    }

    /**
     * Every product row in the cart, in the order shown. Empty when the cart is empty
     * (the page has already loaded, and implicit wait is 0, so this returns immediately).
     */
    public List<CartItem> getItems() {
        return visibleRows().stream()
                .map(CartTableRow::toCartItem)
                .toList();
    }

    public List<String> getItemNames() {
        return getItems().stream().map(CartItem::name).toList();
    }

    public Optional<CartItem> findItem(String productName) {
        return getItems().stream()
                .filter(item -> item.name().equals(productName))
                .findFirst();
    }

    /**
     * Deletes one product row and waits until it has gone from the table.
     * <p>
     * The row is resolved to its product id first, and the wait targets that id's delete link,
     * which disappears whether the script removes the row or just hides it.
     *
     * @throws NoSuchElementException if the cart has no product with that name
     */
    public CartPage removeItem(String productName) {
        String productId = visibleRows().stream()
                .filter(row -> row.findElement(CartTableRow.NAME).getText().trim().equals(productName))
                .findFirst()
                .map(row -> row.findElement(rowDeleteLink).getDomAttribute("data-product-id"))
                .orElseThrow(() -> new NoSuchElementException(
                        "No product named '" + productName + "' in the cart. Cart: " + getItemNames()));
        By deleteLink = By.cssSelector("a.cart_quantity_delete[data-product-id='" + productId + "']");
        click(deleteLink);
        WaitUtils.waitForInvisible(deleteLink);
        return this;
    }

    /**
     * Waits for the "Cart is empty!" message, so it is safe to call straight after
     * removing the last item.
     */
    public boolean isEmptyMessageDisplayed() {
        return isDisplayed(emptyCartMessage);
    }

    public String getEmptyCartMessage() {
        return getText(emptyCartMessage);
    }

    public boolean isProceedToCheckoutDisplayed() {
        return isDisplayed(proceedToCheckoutButton);
    }

    /**
     * "Proceed To Checkout" as a logged-in user: goes straight to the checkout page.
     */
    public CheckoutPage proceedToCheckout() {
        click(proceedToCheckoutButton);
        return new CheckoutPage().waitUntilLoaded();
    }

    /**
     * "Proceed To Checkout" as a guest: the site does not navigate, it opens a pop-up
     * asking the visitor to register or log in first.
     */
    public CheckoutLoginModal proceedToCheckoutAsGuest() {
        click(proceedToCheckoutButton);
        return new CheckoutLoginModal().waitUntilDisplayed();
    }

    /**
     * The newsletter "Subscription" box in the footer (the same component as on every other page).
     */
    public SubscriptionFooter footer() {
        return new SubscriptionFooter();
    }

    /**
     * Rows the user can see. Filtering on visibility keeps the page object correct whether the
     * delete script removes a row from the DOM or only hides it.
     */
    private List<WebElement> visibleRows() {
        return driver.findElements(rows).stream()
                .filter(WebElement::isDisplayed)
                .toList();
    }
}
