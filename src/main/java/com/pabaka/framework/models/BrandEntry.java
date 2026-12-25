package com.pabaka.framework.models;

import java.util.Objects;

/**
 * A brand as the sidebar lists it: the name and the product count shown next to it,
 * e.g. {@code "(6) Polo"} becomes {@code BrandEntry("Polo", 6)}.
 */
public record BrandEntry(String name, int productCount) {

    public BrandEntry {
        Objects.requireNonNull(name, "name");
        if (productCount < 0) {
            throw new IllegalArgumentException("productCount must not be negative: " + productCount);
        }
    }

    /**
     * Heading of the {@code /brand_products/<name>} page, e.g. {@code "Brand - Polo Products"}.
     */
    public static String listingHeading(String brandName) {
        return "Brand - " + brandName + " Products";
    }
}
