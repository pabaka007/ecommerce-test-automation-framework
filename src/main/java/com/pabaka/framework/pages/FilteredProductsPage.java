package com.pabaka.framework.pages;

import com.pabaka.framework.utils.WaitUtils;

/**
 * A product grid narrowed down from the sidebar: either a category listing
 * ({@code /category_products/<id>}, heading "Women - Dress Products") or a brand listing
 * ({@code /brand_products/<name>}, heading "Brand - Polo Products").
 * <p>
 * Both share the card grid and the sidebar of {@link ProductListingPage} but have no search box,
 * which is why this is a sibling of {@link ProductsPage} rather than a subclass: a
 * {@code searchFor()} that cannot work here should not compile here either.
 * Instances are created by {@link CatalogSidebar}, which knows which listing it navigated to.
 */
public class FilteredProductsPage extends ProductListingPage {

    static final String CATEGORY_PATH = "/category_products/";
    static final String BRAND_PATH = "/brand_products/";

    FilteredProductsPage() {
    }

    /**
     * Waits for the listing at {@code pathFragment} to be rendered. Callers must first wait for
     * the previous page to go stale, because two listings share the same URL prefix and heading.
     */
    FilteredProductsPage waitUntilLoaded(String pathFragment) {
        WaitUtils.waitForUrlContains(pathFragment);
        waitForVisible(sectionHeading);
        return this;
    }

    public boolean isCategoryListing() {
        return driver.getCurrentUrl().contains(CATEGORY_PATH) && isDisplayed(sectionHeading);
    }

    public boolean isBrandListing() {
        return driver.getCurrentUrl().contains(BRAND_PATH) && isDisplayed(sectionHeading);
    }
}
