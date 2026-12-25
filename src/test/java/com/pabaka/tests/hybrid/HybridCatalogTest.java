package com.pabaka.tests.hybrid;

import com.pabaka.framework.api.CatalogApiClient;
import com.pabaka.framework.api.models.ApiBrand;
import com.pabaka.framework.api.models.ApiProduct;
import com.pabaka.framework.models.BrandEntry;
import com.pabaka.framework.models.CategoryFilter;
import com.pabaka.framework.pages.FilteredProductsPage;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.tests.base.BaseTest;
import com.pabaka.tests.data.TestDataProviders;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Hybrid tests for catalogue browsing: the API is the oracle for what the sidebar and the
 * category / brand listings must show.
 * <p>
 * Expected values are computed from {@code GET /productsList} and {@code GET /brandsList} at run
 * time instead of being hard-coded, so the tests follow catalogue changes but still fail when the
 * website and the API disagree (a product missing from a listing, a wrong count, a filter that
 * leaks products from another category).
 * <p>
 * No test data is created, so plain {@link BaseTest} is enough: there is nothing to clean up.
 */
public class HybridCatalogTest extends BaseTest {

    /** Sidebar labels are upper-cased by the theme; API values are not. */
    private static String normalise(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    /** Sorted, so the comparison ignores display order but still catches missing or duplicated products. */
    private static List<String> sortedApiProductNames(Predicate<ApiProduct> filter) {
        return CatalogApiClient.getAllProducts().products().stream()
                .filter(filter)
                .map(product -> product.name().trim())
                .sorted()
                .toList();
    }

    private static List<String> sorted(List<String> names) {
        return names.stream().sorted().toList();
    }

    @Test(groups = {"hybrid", "regression"},
            description = "Sidebar brands and their counts match GET /brandsList and GET /productsList")
    public void sidebarBrandsShouldMatchCatalogApi() {
        Set<String> apiBrands = CatalogApiClient.getAllBrands().brands().stream()
                .map(ApiBrand::brand)
                .map(HybridCatalogTest::normalise)
                .collect(Collectors.toCollection(TreeSet::new));
        Map<String, Long> apiCountByBrand = CatalogApiClient.getAllProducts().products().stream()
                .collect(Collectors.groupingBy(product -> normalise(product.brand()), TreeMap::new, Collectors.counting()));

        List<BrandEntry> uiBrands = new HomePage().sidebar().getBrands();
        Set<String> uiBrandNames = uiBrands.stream()
                .map(BrandEntry::name)
                .map(HybridCatalogTest::normalise)
                .collect(Collectors.toCollection(TreeSet::new));

        Assert.assertEquals(uiBrandNames, apiBrands, "Sidebar brands vs. GET /brandsList");

        SoftAssert soft = new SoftAssert();
        for (BrandEntry brand : uiBrands) {
            long expected = apiCountByBrand.getOrDefault(normalise(brand.name()), 0L);
            soft.assertEquals((long) brand.productCount(), expected,
                    "Sidebar count for '" + brand.name() + "' vs. products of that brand in GET /productsList");
        }
        soft.assertAll();
    }

    @Test(dataProvider = TestDataProviders.CATEGORIES, dataProviderClass = TestDataProviders.class,
            groups = {"hybrid", "regression"},
            description = "Category listing shows exactly the GET /productsList products of that category")
    public void categoryListingShouldMatchProductsApi(CategoryFilter filter) {
        List<String> expected = sortedApiProductNames(
                product -> filter.path().equalsIgnoreCase(product.categoryPath()));
        Assert.assertFalse(expected.isEmpty(), "API should have products in " + filter + "; check the test data");

        FilteredProductsPage listing = new HomePage().sidebar().openCategory(filter);

        Assert.assertEquals(sorted(listing.getProductNames()), expected,
                "Products on the " + filter + " listing vs. GET /productsList");
    }

    @Test(dataProvider = TestDataProviders.BRANDS, dataProviderClass = TestDataProviders.class,
            groups = {"hybrid", "regression"},
            description = "Brand listing shows exactly the GET /productsList products of that brand")
    public void brandListingShouldMatchProductsApi(String brandName) {
        List<String> expected = sortedApiProductNames(
                product -> product.brand() != null && product.brand().trim().equalsIgnoreCase(brandName));
        Assert.assertFalse(expected.isEmpty(), "API should have products of " + brandName + "; check the test data");

        FilteredProductsPage listing = new HomePage().goToProducts().sidebar().openBrand(brandName);

        Assert.assertEquals(sorted(listing.getProductNames()), expected,
                "Products on the " + brandName + " listing vs. GET /productsList");
    }
}
