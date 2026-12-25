package com.pabaka.framework.models;

import java.util.Objects;

/**
 * One entry of the sidebar's category tree, e.g. {@code Women} / {@code Dress}.
 * <p>
 * It knows the two other ways the same category is written, so UI and API data can be compared
 * without string building in the tests: the listing heading ({@code "Women - Dress Products"})
 * and the path the API and the product details page use ({@code "Women > Dress"}).
 */
public record CategoryFilter(String category, String subCategory) {

    public CategoryFilter {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(subCategory, "subCategory");
    }

    /**
     * Heading of the {@code /category_products/<id>} page, e.g. {@code "Women - Dress Products"}.
     */
    public String listingHeading() {
        return category + " - " + subCategory + " Products";
    }

    /**
     * Same format as {@link com.pabaka.framework.api.models.ApiProduct#categoryPath()} and
     * {@link ProductDetails#category()}, e.g. {@code "Women > Dress"}.
     */
    public String path() {
        return category + " > " + subCategory;
    }

    @Override
    public String toString() {
        return path();
    }
}
