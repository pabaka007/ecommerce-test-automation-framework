package com.pabaka.framework.models;

import java.util.Objects;

/**
 * A product as shown on its details page ("/product_details/&lt;id&gt;"), e.g.
 * {@code Blue Top | Women > Tops | Rs. 500 | In Stock | New | Polo}.
 * <p>
 * Values are stored without their on-page labels ("Brand: Polo" becomes {@code "Polo"}),
 * so tests compare plain data and do not depend on how the page formats it.
 */
public record ProductDetails(
        String name,
        String category,
        String price,
        String availability,
        String condition,
        String brand) {

    public ProductDetails {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(availability, "availability");
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(brand, "brand");
    }

    /**
     * The listing-card view of this product, so a details page can be compared
     * directly with the card the user clicked on.
     */
    public ProductSummary toSummary() {
        return new ProductSummary(name, price);
    }
}
