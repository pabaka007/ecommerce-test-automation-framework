package com.pabaka.framework.pages;

import com.pabaka.framework.models.PaymentCard;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;

/**
 * The payment form ("/payment"): name on card, card number, CVC and expiry, then
 * "Pay and Confirm Order". The demo site accepts any well-formed card, so tests use a
 * standard test card number and no real payment is ever made.
 */
public class PaymentPage extends BasePage {

    private static final String PATH = "/payment";

    private final By nameOnCardInput = By.cssSelector("input[data-qa='name-on-card']");
    private final By cardNumberInput = By.cssSelector("input[data-qa='card-number']");
    private final By cvcInput = By.cssSelector("input[data-qa='cvc']");
    private final By expiryMonthInput = By.cssSelector("input[data-qa='expiry-month']");
    private final By expiryYearInput = By.cssSelector("input[data-qa='expiry-year']");
    private final By payButton = By.cssSelector("button[data-qa='pay-button']");

    public PaymentPage waitUntilLoaded() {
        WaitUtils.waitForUrlContains(PATH);
        waitForVisible(nameOnCardInput);
        return this;
    }

    public PaymentPage enterCard(PaymentCard card) {
        type(nameOnCardInput, card.nameOnCard());
        type(cardNumberInput, card.number());
        type(cvcInput, card.cvc());
        type(expiryMonthInput, card.expiryMonth());
        type(expiryYearInput, card.expiryYear());
        return this;
    }

    /**
     * Fills the card, submits it, and waits for the "Order Placed!" confirmation.
     */
    public OrderPlacedPage payAndConfirmOrder(PaymentCard card) {
        enterCard(card);
        click(payButton);
        return new OrderPlacedPage().waitUntilLoaded();
    }
}
