package com.pabaka.tests.ui;

import com.pabaka.framework.models.ProductSummary;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.ProductsPage;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;
import java.util.UUID;

/**
 * UI tests for the All Products page and product search.
 * <p>
 * Assertions are written against rules ("every result matches the term") rather than a
 * hard-coded list of products, so the tests keep passing when the catalogue changes
 * but still fail if search returns something it should not.
 */
public class ProductSearchTest extends BaseTest {

    private ProductsPage openProductsPage() {
        return new HomePage().goToProducts();
    }

    @Test(groups = {"smoke"}, description = "All Products page lists products, each with a name and a price")
    public void allProductsPageShouldListProductsWithNameAndPrice() {
        ProductsPage productsPage = openProductsPage();

        Assert.assertTrue(productsPage.isLoaded(), "Products page should be loaded");
        Assert.assertEquals(productsPage.getSectionHeading(), ProductsPage.ALL_PRODUCTS_HEADING);
        Assert.assertTrue(productsPage.isSearchBoxDisplayed(), "Search box should be visible");

        List<ProductSummary> products = productsPage.getProducts();
        Assert.assertFalse(products.isEmpty(), "Catalogue should not be empty");

        // Soft assertions: report every malformed card in one run instead of stopping at the first.
        SoftAssert soft = new SoftAssert();
        for (ProductSummary product : products) {
            soft.assertFalse(product.name().isBlank(), "Product name should not be blank: " + product);
            soft.assertTrue(product.price().matches("Rs\\. [\\d,]+"),
                    "Price should look like 'Rs. <amount>': " + product);
        }
        soft.assertAll();
    }

    @DataProvider(name = "searchTerms")
    public Object[][] searchTerms() {
        return new Object[][]{
                {"jeans"},
                {"Blue Top"},
        };
    }

    @Test(dataProvider = "searchTerms", groups = {"smoke", "regression"},
            description = "Search returns only products whose name contains the search term")
    public void searchShouldReturnOnlyMatchingProducts(String term) {
        ProductsPage results = openProductsPage().searchFor(term);

        Assert.assertEquals(results.getSectionHeading(), ProductsPage.SEARCHED_PRODUCTS_HEADING);
        List<ProductSummary> products = results.getProducts();
        Assert.assertFalse(products.isEmpty(), "Expected at least one result for '" + term + "'");

        List<String> nonMatching = products.stream()
                .filter(p -> !p.nameContainsIgnoreCase(term))
                .map(ProductSummary::name)
                .toList();
        Assert.assertTrue(nonMatching.isEmpty(),
                "Results for '" + term + "' contain non-matching products: " + nonMatching);
    }

    @Test(groups = {"regression"}, description = "Search is case-insensitive")
    public void searchShouldBeCaseInsensitive() {
        List<String> lowerCaseResults = openProductsPage().searchFor("jeans").getProductNames();
        List<String> upperCaseResults = new ProductsPage().searchFor("JEANS").getProductNames();

        Assert.assertFalse(lowerCaseResults.isEmpty(), "Expected results for 'jeans'");
        Assert.assertEquals(upperCaseResults, lowerCaseResults,
                "'JEANS' and 'jeans' should return the same products in the same order");
    }

    @Test(groups = {"regression"}, description = "Search for a term that matches nothing shows an empty result list")
    public void searchWithUnknownTermShouldShowNoProducts() {
        String unknownTerm = "no-such-product-" + UUID.randomUUID();

        ProductsPage results = openProductsPage().searchFor(unknownTerm);

        Assert.assertEquals(results.getSectionHeading(), ProductsPage.SEARCHED_PRODUCTS_HEADING);
        Assert.assertEquals(results.getProductCount(), 0, "No products should match '" + unknownTerm + "'");
    }
}
