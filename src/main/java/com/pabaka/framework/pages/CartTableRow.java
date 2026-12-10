package com.pabaka.framework.pages;

import com.pabaka.framework.models.CartItem;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * Reads one product row of the cart table. The cart page ("/view_cart") and the
 * "Review Your Order" table on the checkout page render product rows with the same markup,
 * so both page objects share this parser instead of keeping two copies of the cell locators.
 * <p>
 * Package-private on purpose: tests talk to page objects, never to raw table rows.
 */
final class CartTableRow {

    static final By NAME = By.cssSelector("td.cart_description h4 a");
    private static final By PRICE = By.cssSelector("td.cart_price p");
    private static final By QUANTITY = By.cssSelector("td.cart_quantity button");
    private static final By TOTAL = By.cssSelector("td.cart_total p.cart_total_price");

    private CartTableRow() {
    }

    static CartItem toCartItem(WebElement row) {
        return new CartItem(
                row.findElement(NAME).getText().trim(),
                row.findElement(PRICE).getText().trim(),
                Integer.parseInt(row.findElement(QUANTITY).getText().trim()),
                row.findElement(TOTAL).getText().trim());
    }
}
