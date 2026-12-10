package com.pabaka.framework.pages;

import org.openqa.selenium.By;

/**
 * The "Checkout" pop-up a guest sees after clicking "Proceed To Checkout": the site refuses to
 * check out anonymously and offers a "Register / Login" link instead. Like
 * {@link AddedToCartModal} it is a component on the cart page, not a page of its own.
 */
public class CheckoutLoginModal extends BasePage {

    private final By modalContent = By.cssSelector("#checkoutModal .modal-content");
    // The first paragraph of the body is the message; the second holds the "Register / Login" link.
    private final By modalMessage = By.cssSelector("#checkoutModal .modal-body p");
    private final By registerLoginLink = By.cssSelector("#checkoutModal a[href='/login']");

    public CheckoutLoginModal waitUntilDisplayed() {
        waitForVisible(modalContent);
        return this;
    }

    /** e.g. "Register / Login account to proceed on checkout." */
    public String getMessage() {
        return getText(modalMessage);
    }

    public LoginPage clickRegisterLogin() {
        click(registerLoginLink);
        return new LoginPage().waitUntilLoaded();
    }
}
