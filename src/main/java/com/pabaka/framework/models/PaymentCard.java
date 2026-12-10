package com.pabaka.framework.models;

import java.util.Objects;

/**
 * Card details entered on the payment page ("/payment").
 * <p>
 * {@link #toString()} masks the card number and CVC, so a card that ends up in a log line,
 * an assertion message or a report never exposes the full test number.
 */
public record PaymentCard(String nameOnCard, String number, String cvc, String expiryMonth, String expiryYear) {

    public PaymentCard {
        Objects.requireNonNull(nameOnCard, "nameOnCard");
        Objects.requireNonNull(number, "number");
        Objects.requireNonNull(cvc, "cvc");
        Objects.requireNonNull(expiryMonth, "expiryMonth");
        Objects.requireNonNull(expiryYear, "expiryYear");
    }

    @Override
    public String toString() {
        String lastFour = number.length() > 4 ? number.substring(number.length() - 4) : number;
        return "PaymentCard[nameOnCard=" + nameOnCard + ", number=****" + lastFour
                + ", cvc=***, expiry=" + expiryMonth + "/" + expiryYear + "]";
    }
}
