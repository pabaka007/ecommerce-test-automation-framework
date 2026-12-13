package com.pabaka.framework.api.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Body of {@code GET /productsList} and {@code POST /searchProduct}:
 * {@code {"responseCode": 200, "products": [...]}}. A search with no matches maps to an empty list.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductsListResponse(int responseCode, List<ApiProduct> products) {

    public ProductsListResponse {
        products = products == null ? List.of() : List.copyOf(products);
    }
}
