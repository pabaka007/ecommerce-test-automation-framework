package com.pabaka.tests.data;

import com.pabaka.framework.models.CategoryFilter;
import com.pabaka.framework.models.ProductDetails;
import com.pabaka.framework.utils.JsonDataReader;
import org.testng.annotations.DataProvider;

import java.util.List;

/**
 * Shared TestNG data providers backed by JSON files in {@code src/test/resources/testdata/}.
 * <p>
 * Tests reference them by constant instead of a string literal, so a renamed provider is a
 * compile error rather than a runtime "data provider not found":
 * <pre>
 * &#64;Test(dataProvider = TestDataProviders.SEARCH_TERMS, dataProviderClass = TestDataProviders.class)
 * </pre>
 * Providers are static, so TestNG can call them without instantiating this class.
 */
public final class TestDataProviders {

    public static final String SEARCH_TERMS = "searchTerms";
    public static final String GOLDEN_PRODUCTS = "goldenProducts";
    public static final String CATEGORIES = "categories";
    public static final String BRANDS = "brands";

    public static final String SEARCH_TERMS_FILE = "testdata/search-terms.json";
    public static final String GOLDEN_PRODUCTS_FILE = "testdata/golden-products.json";
    public static final String CATEGORIES_FILE = "testdata/categories.json";
    public static final String BRANDS_FILE = "testdata/brands.json";

    private TestDataProviders() {
    }

    /**
     * Terms that must return at least one product, every result containing the term.
     */
    @DataProvider(name = SEARCH_TERMS)
    public static Object[][] searchTerms() {
        return toRows(JsonDataReader.readList(SEARCH_TERMS_FILE, String.class));
    }

    /**
     * Well-known products with every field of their details page.
     */
    @DataProvider(name = GOLDEN_PRODUCTS)
    public static Object[][] goldenProducts() {
        return toRows(JsonDataReader.readList(GOLDEN_PRODUCTS_FILE, ProductDetails.class));
    }

    /**
     * Sidebar categories (e.g. Women &gt; Dress) whose listing must not be empty.
     */
    @DataProvider(name = CATEGORIES)
    public static Object[][] categories() {
        return toRows(JsonDataReader.readList(CATEGORIES_FILE, CategoryFilter.class));
    }

    /**
     * Sidebar brands whose listing must not be empty. Names are written as the API returns them.
     */
    @DataProvider(name = BRANDS)
    public static Object[][] brands() {
        return toRows(JsonDataReader.readList(BRANDS_FILE, String.class));
    }

    /**
     * One row per item, one parameter per row: the shape TestNG expects for a
     * test method that takes a single argument.
     */
    private static Object[][] toRows(List<?> items) {
        if (items.isEmpty()) {
            // An empty provider makes TestNG run zero iterations and report nothing - fail instead.
            throw new IllegalStateException("Data provider has no rows; check the JSON test data file");
        }
        return items.stream()
                .map(item -> new Object[]{item})
                .toArray(Object[][]::new);
    }
}
