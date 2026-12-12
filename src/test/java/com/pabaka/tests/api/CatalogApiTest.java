package com.pabaka.tests.api;

import com.pabaka.framework.api.ApiEndpoints;
import com.pabaka.framework.api.ApiSpecs;
import com.pabaka.framework.api.CatalogApiClient;
import com.pabaka.framework.api.models.ApiBrand;
import com.pabaka.framework.api.models.ApiProduct;
import com.pabaka.framework.models.ProductDetails;
import com.pabaka.framework.utils.PriceUtils;
import com.pabaka.tests.data.TestDataProviders;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * API tests for the catalogue endpoints ({@code /productsList}, {@code /brandsList}).
 * <p>
 * Like the UI search tests, they assert rules (unique ids, well-formed prices, every product's
 * brand is a known brand) rather than snapshotting the whole catalogue, plus the same golden
 * records the UI tests use, read from the same JSON file. If the API and the product page ever
 * disagree about "Blue Top", one of these suites says so.
 * <p>
 * No browser is involved, so this class does not extend {@code BaseTest}.
 */
public class CatalogApiTest {

    private static final Logger log = LogManager.getLogger(CatalogApiTest.class);
    private static final String METHOD_NOT_SUPPORTED = "This request method is not supported.";

    @Test(groups = {"api", "smoke"},
            description = "GET /productsList returns a non-empty catalogue of well-formed products")
    public void productsListShouldReturnWellFormedProducts() {
        List<ApiProduct> products = CatalogApiClient.getAllProducts().products();
        log.info("productsList returned {} products", products.size());
        Assert.assertFalse(products.isEmpty(), "Catalogue should not be empty");

        SoftAssert soft = new SoftAssert();
        Set<Integer> ids = new HashSet<>();
        for (ApiProduct product : products) {
            soft.assertTrue(ids.add(product.id()), "Duplicate product id: " + product);
            soft.assertTrue(isNotBlank(product.name()), "Product name should not be blank: " + product);
            soft.assertTrue(isNotBlank(product.brand()), "Product brand should not be blank: " + product);
            soft.assertTrue(isRupeePrice(product.price()), "Price should look like 'Rs. <amount>': " + product);
            soft.assertTrue(product.category() != null && product.categoryPath().matches("\\S.* > \\S.*"),
                    "Category should be '<Usertype> > <Category>': " + product);
        }
        soft.assertAll();
    }

    @Test(groups = {"api", "regression"},
            dataProvider = TestDataProviders.GOLDEN_PRODUCTS, dataProviderClass = TestDataProviders.class,
            description = "Golden products in the API match the data the UI shows on their details page")
    public void productsListShouldMatchGoldenProduct(ProductDetails expected) {
        ApiProduct actual = CatalogApiClient.getAllProducts().products().stream()
                .filter(product -> expected.name().equals(product.name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Golden product missing from API: " + expected.name()));

        SoftAssert soft = new SoftAssert();
        soft.assertEquals(actual.price(), expected.price(), "Price of " + expected.name());
        soft.assertEquals(actual.brand(), expected.brand(), "Brand of " + expected.name());
        soft.assertEquals(actual.categoryPath(), expected.category(), "Category of " + expected.name());
        soft.assertAll();
    }

    @Test(groups = {"api", "smoke"},
            description = "GET /brandsList returns a non-empty list of named brands with unique ids")
    public void brandsListShouldReturnBrands() {
        List<ApiBrand> brands = CatalogApiClient.getAllBrands().brands();
        log.info("brandsList returned {} brands", brands.size());
        Assert.assertFalse(brands.isEmpty(), "Brands list should not be empty");

        SoftAssert soft = new SoftAssert();
        Set<Integer> ids = new HashSet<>();
        for (ApiBrand brand : brands) {
            soft.assertTrue(ids.add(brand.id()), "Duplicate brand id: " + brand);
            soft.assertTrue(isNotBlank(brand.brand()), "Brand name should not be blank: " + brand);
        }
        soft.assertAll();
    }

    @Test(groups = {"api", "regression"},
            description = "Every product's brand appears in /brandsList (referential integrity across endpoints)")
    public void everyProductBrandShouldBeAKnownBrand() {
        Set<String> knownBrands = CatalogApiClient.getAllBrands().brands().stream()
                .map(ApiBrand::brand)
                .collect(Collectors.toSet());

        Set<String> unknownBrands = CatalogApiClient.getAllProducts().products().stream()
                .map(ApiProduct::brand)
                .filter(brand -> !knownBrands.contains(brand))
                .collect(Collectors.toCollection(TreeSet::new));

        Assert.assertTrue(unknownBrands.isEmpty(),
                "Products reference brands missing from /brandsList: " + unknownBrands);
    }

    @Test(groups = {"api", "regression"},
            description = "POST /productsList is rejected with responseCode 405")
    public void postToProductsListShouldBeRejected() {
        CatalogApiClient.send("POST", ApiEndpoints.PRODUCTS_LIST)
                .then()
                .spec(ApiSpecs.rejectedWith(405, METHOD_NOT_SUPPORTED));
    }

    @Test(groups = {"api", "regression"},
            description = "PUT /brandsList is rejected with responseCode 405")
    public void putToBrandsListShouldBeRejected() {
        CatalogApiClient.send("PUT", ApiEndpoints.BRANDS_LIST)
                .then()
                .spec(ApiSpecs.rejectedWith(405, METHOD_NOT_SUPPORTED));
    }

    private static boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean isRupeePrice(String price) {
        if (price == null) {
            return false;
        }
        try {
            PriceUtils.parseAmount(price);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
