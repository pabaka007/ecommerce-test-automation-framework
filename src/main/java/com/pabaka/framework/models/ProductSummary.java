package com.pabaka.framework.models;

import java.util.Locale;
import java.util.Objects;

/**
 * A product as it appears on a listing card (All Products / search results):
 * just the name and the displayed price, e.g. {@code "Blue Top"} / {@code "Rs. 500"}.
 * Detail-level data (category, brand, availability) belongs to the product details page.
 */
public record ProductSummary(String name, String price) {

    public ProductSummary {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(price, "price");
    }

    /**
     * Case-insensitive "name contains" check, mirroring how the site's search matches products.
     */
    public boolean nameContainsIgnoreCase(String term) {
        return name.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT));
    }
}
