package com.pabaka.framework.models;

import com.pabaka.framework.utils.PriceUtils;

import java.util.Objects;

/**
 * One row of the shopping cart ("/view_cart"), e.g.
 * {@code Blue Top | Rs. 500 | 2 | Rs. 1000}.
 * <p>
 * Prices are kept exactly as displayed (like {@link ProductSummary}), so a cart row can be
 * compared directly with the listing card it came from; {@link #hasConsistentTotal()} does
 * the arithmetic check on top of that.
 */
public record CartItem(String name, String price, int quantity, String total) {

    public CartItem {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(total, "total");
    }

    /**
     * The listing-card view of this row, so tests can check that the cart holds
     * the same product, at the same price, that the user added.
     */
    public ProductSummary toSummary() {
        return new ProductSummary(name, price);
    }

    /**
     * True when the line total equals unit price x quantity.
     */
    public boolean hasConsistentTotal() {
        return PriceUtils.parseAmount(price) * quantity == PriceUtils.parseAmount(total);
    }
}
