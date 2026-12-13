package com.pabaka.framework.api;

/**
 * Paths of the automationexercise.com API, relative to {@code api.base.url}.
 * <p>
 * Kept in one place so a renamed endpoint is a one-line change, and tests read as
 * {@code get(ApiEndpoints.PRODUCTS_LIST)} instead of scattering string literals.
 */
public final class ApiEndpoints {

    /** GET: all products. Other methods are rejected with {@code responseCode} 405. */
    public static final String PRODUCTS_LIST = "/productsList";

    /** GET: all brands. Other methods are rejected with {@code responseCode} 405. */
    public static final String BRANDS_LIST = "/brandsList";

    /**
     * POST with form parameter {@value #SEARCH_PRODUCT_PARAM}: products matching the term.
     * Without the parameter the API answers {@code responseCode} 400.
     */
    public static final String SEARCH_PRODUCT = "/searchProduct";

    /** Form parameter carrying the search term for {@link #SEARCH_PRODUCT}. */
    public static final String SEARCH_PRODUCT_PARAM = "search_product";

    private ApiEndpoints() {
    }
}
