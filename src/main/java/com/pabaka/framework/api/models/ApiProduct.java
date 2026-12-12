package com.pabaka.framework.api.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * One product from {@code GET /productsList}, e.g.
 * <pre>
 * {"id": 1, "name": "Blue Top", "price": "Rs. 500", "brand": "Polo",
 *  "category": {"usertype": {"usertype": "Women"}, "category": "Tops"}}
 * </pre>
 * Unknown fields are ignored on purpose: the tests assert the fields they rely on, and a new
 * field added by the API is not a regression.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiProduct(int id, String name, String price, String brand, Category category) {

    /**
     * The product's category as the UI shows it, e.g. {@code "Women > Tops"}, so API data can be
     * compared directly with {@link com.pabaka.framework.models.ProductDetails#category()}.
     */
    public String categoryPath() {
        return category == null ? null : category.path();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Category(UserType usertype, String category) {

        public String path() {
            String user = usertype == null ? null : usertype.usertype();
            return user + " > " + category;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UserType(String usertype) {
    }
}
