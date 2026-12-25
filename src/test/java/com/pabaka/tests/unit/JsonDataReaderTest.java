package com.pabaka.tests.unit;

import com.pabaka.framework.models.CategoryFilter;
import com.pabaka.framework.models.ProductDetails;
import com.pabaka.framework.models.ProductSummary;
import com.pabaka.framework.retry.NoRetry;
import com.pabaka.framework.utils.JsonDataReader;
import com.pabaka.framework.utils.PriceUtils;
import com.pabaka.tests.data.TestDataProviders;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Fast, browser-free checks for the JSON test data layer.
 * <p>
 * They validate the real data files (so a broken file fails here in milliseconds, with a clear
 * message, instead of deep inside a UI run) and pin down the reader's strict-parsing contract
 * using small fixtures in {@code src/test/resources/fixtures/json/}.
 */
@NoRetry("deterministic unit tests: a failure here is always a real bug")
public class JsonDataReaderTest {

    @Test(groups = {"unit"}, description = "Golden products file loads into complete, well-formed records")
    public void goldenProductsFileShouldBeValid() {
        List<ProductDetails> products =
                JsonDataReader.readList(TestDataProviders.GOLDEN_PRODUCTS_FILE, ProductDetails.class);
        Assert.assertFalse(products.isEmpty(), "Golden products file should not be empty");

        SoftAssert soft = new SoftAssert();
        Set<String> names = new HashSet<>();
        for (ProductDetails product : products) {
            soft.assertTrue(names.add(product.name()), "Duplicate golden product: " + product.name());
            soft.assertTrue(product.category().matches(".+ > .+"),
                    "Category should look like '<Usertype> > <Category>': " + product);
            soft.assertTrue(isRupeePrice(product.price()), "Price should look like 'Rs. <amount>': " + product);
        }
        soft.assertAll();
    }

    @Test(groups = {"unit"}, description = "Search terms file holds unique, non-blank terms")
    public void searchTermsFileShouldBeValid() {
        List<String> terms = JsonDataReader.readList(TestDataProviders.SEARCH_TERMS_FILE, String.class);
        Assert.assertFalse(terms.isEmpty(), "Search terms file should not be empty");

        Set<String> normalised = new HashSet<>();
        for (String term : terms) {
            Assert.assertFalse(term.isBlank(), "Search terms must not be blank: " + terms);
            Assert.assertTrue(normalised.add(term.trim().toLowerCase(Locale.ROOT)),
                    "Duplicate search term (search is case-insensitive): '" + term + "'");
        }
    }

    @Test(groups = {"unit"}, description = "Categories and brands files hold unique, non-blank sidebar entries")
    public void catalogFilterFilesShouldBeValid() {
        List<CategoryFilter> categories =
                JsonDataReader.readList(TestDataProviders.CATEGORIES_FILE, CategoryFilter.class);
        List<String> brands = JsonDataReader.readList(TestDataProviders.BRANDS_FILE, String.class);
        Assert.assertFalse(categories.isEmpty(), "Categories file should not be empty");
        Assert.assertFalse(brands.isEmpty(), "Brands file should not be empty");

        SoftAssert soft = new SoftAssert();
        Set<String> seenCategories = new HashSet<>();
        for (CategoryFilter filter : categories) {
            soft.assertFalse(filter.category().isBlank() || filter.subCategory().isBlank(),
                    "Category and sub-category must not be blank: " + filter);
            soft.assertTrue(seenCategories.add(filter.path().toLowerCase(Locale.ROOT)), "Duplicate category: " + filter);
        }
        Set<String> seenBrands = new HashSet<>();
        for (String brand : brands) {
            soft.assertFalse(brand.isBlank(), "Brand must not be blank: " + brands);
            soft.assertTrue(seenBrands.add(brand.trim().toLowerCase(Locale.ROOT)), "Duplicate brand: '" + brand + "'");
        }
        soft.assertAll();
    }

    @Test(groups = {"unit"}, description = "Data providers expose one row per JSON entry")
    public void dataProvidersShouldReturnOneRowPerEntry() {
        Object[][] rows = TestDataProviders.goldenProducts();
        int entries = JsonDataReader.readList(TestDataProviders.GOLDEN_PRODUCTS_FILE, ProductDetails.class).size();

        Assert.assertEquals(rows.length, entries, "One data provider row per golden product");
        for (Object[] row : rows) {
            Assert.assertEquals(row.length, 1, "Each row should carry exactly one parameter");
            Assert.assertTrue(row[0] instanceof ProductDetails, "Row should hold a ProductDetails record");
        }
    }

    @Test(groups = {"unit"}, description = "A missing data file fails with its path in the message")
    public void missingFileShouldFailWithPath() {
        IllegalStateException error = Assert.expectThrows(IllegalStateException.class,
                () -> JsonDataReader.readList("testdata/does-not-exist.json", String.class));

        Assert.assertTrue(error.getMessage().contains("testdata/does-not-exist.json"),
                "Error should name the missing file: " + error.getMessage());
    }

    @Test(groups = {"unit"}, description = "An unknown (e.g. misspelt) field fails instead of being ignored")
    public void unknownFieldShouldFail() {
        IllegalStateException error = Assert.expectThrows(IllegalStateException.class,
                () -> JsonDataReader.readList("fixtures/json/unknown-field.json", ProductSummary.class));

        Assert.assertTrue(error.getMessage().contains("colour"),
                "Error should name the unknown field: " + error.getMessage());
        Assert.assertTrue(error.getMessage().contains("fixtures/json/unknown-field.json"),
                "Error should name the file: " + error.getMessage());
    }

    @Test(groups = {"unit"}, description = "A missing required field fails instead of producing a half-filled record")
    public void missingFieldShouldFail() {
        IllegalStateException error = Assert.expectThrows(IllegalStateException.class,
                () -> JsonDataReader.readList("fixtures/json/missing-field.json", ProductSummary.class));

        Assert.assertTrue(error.getMessage().contains("price"),
                "Error should name the missing field: " + error.getMessage());
    }

    private static boolean isRupeePrice(String price) {
        try {
            PriceUtils.parseAmount(price);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
