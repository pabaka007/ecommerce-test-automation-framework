package com.pabaka.framework.pages;

import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * The "/products" page: the full catalogue ("All Products") plus a search box.
 * Searching reloads the same page as {@code /products?search=<term>} with the heading
 * changed to "Searched Products" and only the matching cards listed.
 * <p>
 * Reading and acting on product cards is inherited from {@link ProductListingPage}; this class
 * only adds what is specific to this page: its URL and the search box.
 */
public class ProductsPage extends ProductListingPage {

    private static final String PATH = "/products";
    public static final String ALL_PRODUCTS_HEADING = "All Products";
    public static final String SEARCHED_PRODUCTS_HEADING = "Searched Products";

    private final By searchInput = By.id("search_product");
    private final By searchButton = By.id("submit_search");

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
}
