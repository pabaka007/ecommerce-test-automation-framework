package com.pabaka.framework.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts prices as the site displays them ("Rs. 500", "Rs. 1,000") into numbers,
 * so tests can do arithmetic on them (e.g. unit price x quantity = line total).
 * <p>
 * Parsing is deliberately strict: anything that does not look like a rupee price fails
 * loudly instead of silently becoming a wrong number and hiding a real UI bug.
 */
public final class PriceUtils {

    private static final Pattern RUPEE_PRICE = Pattern.compile("^Rs\\.\\s*([\\d,]+)$");

    private PriceUtils() {
    }

    /**
     * @param displayedPrice a price exactly as shown on the page, e.g. {@code "Rs. 1,000"}
     * @return the amount in whole rupees, e.g. {@code 1000}
     * @throws IllegalArgumentException if the text is not a rupee price
     */
    public static int parseAmount(String displayedPrice) {
        if (displayedPrice == null) {
            throw new IllegalArgumentException("Price text is null");
        }
        Matcher matcher = RUPEE_PRICE.matcher(displayedPrice.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Not a price in the 'Rs. <amount>' format: '" + displayedPrice + "'");
        }
        return Integer.parseInt(matcher.group(1).replace(",", ""));
    }
}
