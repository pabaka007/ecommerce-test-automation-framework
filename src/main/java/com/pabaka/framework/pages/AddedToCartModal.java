package com.pabaka.framework.pages;

import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;

/**
 * The "Added!" pop-up that appears after clicking "Add to cart" on the products page or on
 * a product details page. It is a component, not a page: the URL does not change, and the
 * user either continues shopping (closing the pop-up) or jumps to the cart.
 * <p>
 * Adding to cart is an AJAX call, and the pop-up only fades in once the server has accepted
 * the item, so waiting for it is also the signal that the cart was actually updated.
 */
public class AddedToCartModal extends BasePage {

    private final By modalContent = By.cssSelector("#cartModal .modal-content");
    private final By modalTitle = By.cssSelector("#cartModal .modal-title");
    private final By viewCartLink = By.cssSelector("#cartModal a[href='/view_cart']");
    private final By continueShoppingButton = By.cssSelector("#cartModal button.close-modal");

    public AddedToCartModal waitUntilDisplayed() {
        waitForVisible(modalContent);
        return this;
    }

    /** "Added!" (named "heading" so it does not shadow {@link BasePage#getTitle()}, the browser tab title). */
    public String getHeading() {
        return getText(modalTitle);
    }

    /**
     * Closes the pop-up and waits until it has faded out, so the next click on the
     * underlying page cannot be intercepted by the overlay.
     */
    public void continueShopping() {
        click(continueShoppingButton);
        WaitUtils.waitForInvisible(modalContent);
    }

    public CartPage viewCart() {
        click(viewCartLink);
        return new CartPage().waitUntilLoaded();
    }
}
