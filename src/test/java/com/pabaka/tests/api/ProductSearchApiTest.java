package com.pabaka.tests.api;

import com.pabaka.framework.api.ApiEndpoints;
import com.pabaka.framework.api.ApiSpecs;
import com.pabaka.framework.api.CatalogApiClient;
import com.pabaka.framework.api.models.ApiProduct;
import com.pabaka.tests.data.TestDataProviders;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * API tests for {@code POST /searchProduct}, the API counterpart of {@code ProductSearchTest}.
 * <p>
 * They use the same search terms ({@code testdata/search-terms.json}) and the same kind of
 * rule-based assertions as the UI tests, plus checks only the API layer can do cheaply:
 * every search hit must be identical to its entry in {@code /productsList}, so search can never
 * return a product, price or category the catalogue does not know about.
 * <p>
 * No browser is involved, so this class does not extend {@code BaseTest}.
 */
public class ProductSearchApiTest {

    private static final Logger log = LogManager.getLogger(ProductSearchApiTest.class);
    private static final String MISSING_SEARCH_PARAM =
            "Bad request, search_product parameter is missing in POST request.";

    @Test(groups = {"api", "smoke"},
            dataProvider = TestDataProviders.SEARCH_TERMS, dataProviderClass = TestDataProviders.class,
            description = "POST /searchProduct returns only products that match the search term")
    public void searchShouldReturnOnlyMatchingProducts(String term) {
        List<ApiProduct> results = CatalogApiClient.searchProducts(term).products();
        log.info("searchProduct '{}' returned {} products", term, results.size());
        Assert.assertFalse(results.isEmpty(), "Expected at least one result for '" + term + "'");

        List<String> nonMatching = results.stream()
                .filter(product -> !matches(product, term))
                .map(ApiProduct::name)
                .toList();
        Assert.assertTrue(nonMatching.isEmpty(),
                "Results for '" + term + "' contain non-matching products: " + nonMatching);
    }

    @Test(groups = {"api", "regression"},
            dataProvider = TestDataProviders.SEARCH_TERMS, dataProviderClass = TestDataProviders.class,
            description = "Every search hit is unique and identical to its entry in /productsList")
    public void searchResultsShouldBeConsistentWithCatalogue(String term) {
        // Merge function keeps the first entry: duplicate catalogue ids are CatalogApiTest's
        // concern, here they must not turn into an IllegalStateException.
        Map<Integer, ApiProduct> catalogue = CatalogApiClient.getAllProducts().products().stream()
                .collect(Collectors.toMap(ApiProduct::id, Function.identity(), (first, second) -> first));
        List<ApiProduct> results = CatalogApiClient.searchProducts(term).products();
        Assert.assertFalse(results.isEmpty(), "Expected at least one result for '" + term + "'");

        SoftAssert soft = new SoftAssert();
        Set<Integer> seenIds = new HashSet<>();
        for (ApiProduct result : results) {
            soft.assertTrue(seenIds.add(result.id()), "Product returned twice for '" + term + "': " + result);
            // Records compare field by field, nested category included.
            soft.assertEquals(result, catalogue.get(result.id()),
                    "Search hit differs from /productsList for id " + result.id());
        }
        soft.assertAll();
    }

    @Test(groups = {"api", "regression"}, description = "POST /searchProduct is case-insensitive")
    public void searchShouldBeCaseInsensitive() {
        List<Integer> lowerCaseIds = productIds(CatalogApiClient.searchProducts("jeans").products());
        List<Integer> upperCaseIds = productIds(CatalogApiClient.searchProducts("JEANS").products());

        Assert.assertFalse(lowerCaseIds.isEmpty(), "Expected results for 'jeans'");
        Assert.assertEquals(upperCaseIds, lowerCaseIds,
                "'JEANS' and 'jeans' should return the same products in the same order");
    }

    @Test(groups = {"api", "regression"},
            description = "A term that matches nothing returns responseCode 200 and an empty product list")
    public void searchWithUnknownTermShouldReturnNoProducts() {
        String unknownTerm = "no-such-product-" + UUID.randomUUID();

        List<ApiProduct> results = CatalogApiClient.searchProducts(unknownTerm).products();

        Assert.assertTrue(results.isEmpty(), "No products should match '" + unknownTerm + "' but got " + results);
    }

    @Test(groups = {"api", "smoke"},
            description = "POST /searchProduct without the search_product parameter is rejected with responseCode 400")
    public void searchWithoutParameterShouldBeRejected() {
        CatalogApiClient.send("POST", ApiEndpoints.SEARCH_PRODUCT)
                .then()
                .spec(ApiSpecs.rejectedWith(400, MISSING_SEARCH_PARAM));
    }

    /**
     * The API may match on more than the product name (category, brand), so a hit is valid when
     * the term appears in any of those fields. Stricter, name-only matching is the UI test's job.
     */
    private static boolean matches(ApiProduct product, String term) {
        String needle = term.toLowerCase(Locale.ROOT);
        return containsIgnoreCase(product.name(), needle)
                || containsIgnoreCase(product.brand(), needle)
                || containsIgnoreCase(product.categoryPath(), needle);
    }

    private static boolean containsIgnoreCase(String value, String lowerCaseNeedle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerCaseNeedle);
    }

    private static List<Integer> productIds(List<ApiProduct> products) {
        return products.stream().map(ApiProduct::id).toList();
    }
}
