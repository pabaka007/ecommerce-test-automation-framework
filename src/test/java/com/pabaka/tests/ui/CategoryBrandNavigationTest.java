package com.pabaka.tests.ui;

import com.pabaka.framework.models.BrandEntry;
import com.pabaka.framework.models.CategoryFilter;
import com.pabaka.framework.pages.CatalogSidebar;
import com.pabaka.framework.pages.FilteredProductsPage;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.tests.base.BaseTest;
import com.pabaka.tests.data.TestDataProviders;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * UI tests for browsing the catalogue through the sidebar: the Category accordion and the
 * Brands list.
 * <p>
 * The site's theme upper-cases sidebar labels and listing headings, so text is compared
 * case-insensitively: the tests check <i>which</i> listing is shown, not the CSS.
 * Whether a listing holds the <i>right</i> products is checked against the API in
 * {@code HybridCatalogTest}; these tests cover the navigation itself.
 */
public class CategoryBrandNavigationTest extends BaseTest {

    private static final List<String> TOP_LEVEL_CATEGORIES = List.of("Women", "Men", "Kids");

    private static CatalogSidebar homeSidebar() {
        return new HomePage().sidebar();
    }

    private static List<String> upperCase(List<String> values) {
        return values.stream().map(value -> value.toUpperCase(Locale.ROOT)).toList();
    }

    @Test(groups = {"regression"}, description = "Sidebar lists the Women, Men and Kids categories and brands with product counts")
    public void sidebarShouldListCategoriesAndBrands() {
        CatalogSidebar sidebar = homeSidebar();

        Assert.assertTrue(sidebar.isCategorySectionDisplayed(), "Category section should be visible");
        Assert.assertEquals(upperCase(sidebar.getCategoryNames()), upperCase(TOP_LEVEL_CATEGORIES),
                "Top-level categories, in display order");
        Assert.assertFalse(sidebar.getSubCategoryNames("Women").isEmpty(), "Women should have sub-categories");

        Assert.assertTrue(sidebar.isBrandSectionDisplayed(), "Brands section should be visible");
        List<BrandEntry> brands = sidebar.getBrands();
        Assert.assertFalse(brands.isEmpty(), "Brand list should not be empty");

        SoftAssert soft = new SoftAssert();
        for (BrandEntry brand : brands) {
            soft.assertFalse(brand.name().isBlank(), "Brand name should not be blank: " + brand);
            soft.assertTrue(brand.productCount() > 0, "A listed brand should have products: " + brand);
        }
        soft.assertAll();
    }

    @Test(dataProvider = TestDataProviders.CATEGORIES, dataProviderClass = TestDataProviders.class,
            groups = {"regression"}, description = "Choosing a sub-category opens its own, non-empty listing")
    public void categoryShouldOpenItsListing(CategoryFilter filter) {
        FilteredProductsPage listing = homeSidebar().openCategory(filter);

        Assert.assertTrue(listing.isCategoryListing(), "Should be on a category listing for " + filter);
        Assert.assertTrue(listing.getSectionHeading().equalsIgnoreCase(filter.listingHeading()),
                "Heading should be '" + filter.listingHeading() + "' but was '" + listing.getSectionHeading() + "'");
        Assert.assertTrue(listing.getProductCount() > 0, "Listing for " + filter + " should not be empty");
    }

    @Test(groups = {"regression"}, description = "Switching category from a category listing replaces the products shown")
    public void switchingCategoryShouldReplaceTheListing() {
        CategoryFilter womenDress = new CategoryFilter("Women", "Dress");
        CategoryFilter menJeans = new CategoryFilter("Men", "Jeans");

        FilteredProductsPage dresses = homeSidebar().openCategory(womenDress);
        List<String> dressNames = dresses.getProductNames();
        Assert.assertFalse(dressNames.isEmpty(), "Expected products for " + womenDress);

        // Navigate from the listing's own sidebar, like a shopper would.
        FilteredProductsPage jeans = dresses.sidebar().openCategory(menJeans);
        Assert.assertTrue(jeans.getSectionHeading().equalsIgnoreCase(menJeans.listingHeading()),
                "Heading should switch to '" + menJeans.listingHeading() + "' but was '" + jeans.getSectionHeading() + "'");

        List<String> jeansNames = jeans.getProductNames();
        Assert.assertFalse(jeansNames.isEmpty(), "Expected products for " + menJeans);
        List<String> overlap = new ArrayList<>(jeansNames);
        overlap.retainAll(dressNames);
        Assert.assertTrue(overlap.isEmpty(), "No product should be both a women's dress and men's jeans: " + overlap);
    }

    @Test(dataProvider = TestDataProviders.BRANDS, dataProviderClass = TestDataProviders.class,
            groups = {"regression"}, description = "Brand listing shows exactly as many products as the sidebar count")
    public void brandListingShouldMatchSidebarCount(String brandName) {
        CatalogSidebar sidebar = new HomePage().goToProducts().sidebar();
        BrandEntry brand = sidebar.getBrands().stream()
                .filter(entry -> entry.name().equalsIgnoreCase(brandName))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Brand '" + brandName + "' should be in the sidebar"));

        FilteredProductsPage listing = sidebar.openBrand(brandName);

        Assert.assertTrue(listing.isBrandListing(), "Should be on a brand listing for " + brandName);
        String expectedHeading = BrandEntry.listingHeading(brandName);
        Assert.assertTrue(listing.getSectionHeading().equalsIgnoreCase(expectedHeading),
                "Heading should be '" + expectedHeading + "' but was '" + listing.getSectionHeading() + "'");
        Assert.assertEquals(listing.getProductCount(), brand.productCount(),
                "Products on the " + brandName + " listing vs. the sidebar count");
    }

    @Test(groups = {"regression"}, description = "Switching brand from a brand listing opens the other brand's listing")
    public void switchingBrandShouldReplaceTheListing() {
        FilteredProductsPage polo = new HomePage().goToProducts().sidebar().openBrand("Polo");
        List<String> poloNames = polo.getProductNames();

        FilteredProductsPage madame = polo.sidebar().openBrand("Madame");

        Assert.assertTrue(madame.getSectionHeading().equalsIgnoreCase(BrandEntry.listingHeading("Madame")),
                "Heading should switch to Madame but was '" + madame.getSectionHeading() + "'");
        Assert.assertFalse(madame.getProductNames().isEmpty(), "Madame listing should not be empty");
        Assert.assertNotEquals(madame.getProductNames(), poloNames, "Switching brand should change the products shown");
    }
}
