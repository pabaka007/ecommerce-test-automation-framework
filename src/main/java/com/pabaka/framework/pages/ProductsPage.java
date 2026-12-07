package com.pabaka.framework.pages;

import com.pabaka.framework.models.ProductSummary;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * The "/products" page: the full catalogue ("All Products") plus a search box.
 * Searching reloads the same page as {@code /products?search=<term>} with the heading
 * changed to "Searched Products" and only the matching cards listed.
 * <p>
 * Each card contains the product info twice: once in {@code div.productinfo} (always visible)
 * and once in a hover overlay. Card data is read from {@code productinfo} only, so every
 * product is counted exactly once.
 */
public class ProductsPage extends BasePage {

    private static final String PATH = "/products";
    public static final String ALL_PRODUCTS_HEADING = "All Products";
    public static final String SEARCHED_PRODUCTS_HEADING = "Searched Products";

    private final By sectionHeading = By.cssSelector("div.features_items h2.title");
    private final By searchInput = By.id("search_product");
    private final By searchButton = By.id("submit_search");
    private final By productCards = By.cssSelector("div.features_items div.productinfo");

    // Relative to a single card
    private final By cardName = By.tagName("p");
    private final By cardPrice = By.tagName("h2");

    /**
     * Waits until the browser is on /products and the product section is rendered.
     */
    public ProductsPage waitUntilLoaded() {
        WaitUtils.waitForUrlContains(PATH);
        waitForVisible(sectionHeading);
        return this;
    }

    public boolean isLoaded() {
        return driver.getCurrentUrl().contains(PATH) && isDisplayed(sectionHeading);
    }

    public String getSectionHeading() {
        return getText(sectionHeading);
    }

    public boolean isSearchBoxDisplayed() {
        return isDisplayed(searchInput);
    }

    /**
     * Searches the catalogue and waits for the results view.
     * <p>
     * Searching submits a form and loads a new page, so the synchronisation point is the old
     * heading going stale (the previous DOM is gone) followed by the new heading showing
     * "Searched Products". Waiting for the text alone is not enough when searching again from a
     * results page: the old page already says "Searched Products" and its stale cards would be read.
     */
    public ProductsPage searchFor(String term) {
        WebElement headingBeforeSearch = waitForVisible(sectionHeading);
        type(searchInput, term);
        click(searchButton);
        WaitUtils.waitForStaleness(headingBeforeSearch);
        WaitUtils.waitForTextPresent(sectionHeading, SEARCHED_PRODUCTS_HEADING);
        return this;
    }

    /**
     * All product cards currently listed. Returns an empty list when nothing matched
     * (no wait is needed here: callers reach this only after the page has loaded, and the
     * framework runs with implicit wait 0, so an empty result returns immediately).
     */
    public List<ProductSummary> getProducts() {
        return driver.findElements(productCards).stream()
                .map(this::toProductSummary)
                .toList();
    }

    public List<String> getProductNames() {
        return getProducts().stream().map(ProductSummary::name).toList();
    }

    public int getProductCount() {
        return driver.findElements(productCards).size();
    }

    private ProductSummary toProductSummary(WebElement card) {
        return new ProductSummary(
                card.findElement(cardName).getText().trim(),
                card.findElement(cardPrice).getText().trim());
    }
}
