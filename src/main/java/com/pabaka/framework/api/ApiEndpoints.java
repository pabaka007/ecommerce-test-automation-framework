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

    /**
     * POST with form parameters {@code email} and {@code password}: {@code responseCode} 200 when
     * the user exists, 404 when not, 400 when a parameter is missing. Other methods: 405.
     */
    public static final String VERIFY_LOGIN = "/verifyLogin";

    /** POST with the full set of account form parameters: {@code responseCode} 201 when created. */
    public static final String CREATE_ACCOUNT = "/createAccount";

    /** DELETE with form parameters {@code email} and {@code password}: {@code responseCode} 200 when deleted. */
    public static final String DELETE_ACCOUNT = "/deleteAccount";

    /**
     * PUT with the full set of account form parameters: {@code responseCode} 200 when the account
     * identified by {@code email} + {@code password} was updated.
     */
    public static final String UPDATE_ACCOUNT = "/updateAccount";

    /**
     * GET with query parameter {@code email}: {@code responseCode} 200 and the stored profile under
     * {@code user}, 404 for an unknown email, 400 when the parameter is missing.
     */
    public static final String GET_USER_DETAIL_BY_EMAIL = "/getUserDetailByEmail";

    private ApiEndpoints() {
    }
}
