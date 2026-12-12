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

    private ApiEndpoints() {
    }
}
