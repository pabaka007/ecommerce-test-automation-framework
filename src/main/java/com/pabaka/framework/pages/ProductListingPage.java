package com.pabaka.framework.pages;

import com.pabaka.framework.models.ProductSummary;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Behaviour shared by every page that shows a grid of product cards: All Products / search
 * results ({@link ProductsPage}) and the category and brand listings ({@link FilteredProductsPage}).
 * <p>
 * Each card contains the product info twice: once in {@code div.productinfo} (always visible)
 * and once in a hover overlay. Card data is read from {@code productinfo} only, so every
 * product is counted exactly once.
 */
public abstract class ProductListingPage extends BasePage {

    protected final By sectionHeading = By.cssSelector("div.features_items h2.title");
    private final By productCards = By.cssSelector("div.features_items div.productinfo");
    private final By productWrappers = By.cssSelector("div.features_items div.product-image-wrapper");

    // Relative to a single card
    private final By cardName = By.tagName("p");
    private final By cardPrice = By.tagName("h2");
    private final By wrapperCardName = By.cssSelector("div.productinfo p");
    private final By wrapperViewProductLink = By.cssSelector("div.choose a[href*='/product_details/']");
    private final By wrapperAddToCartLink = By.cssSelector("div.productinfo a.add-to-cart");

    public String getSectionHeading() {
        return getText(sectionHeading);
    }

    /**
     * The Category / Brands sidebar shown next to the product grid.
     */
    public CatalogSidebar sidebar() {
        return new CatalogSidebar();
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

    /**
     * Opens the details page of the listed product with exactly this name.
     * <p>
     * The card's "View Product" link is resolved to its href first and then clicked through a
     * unique locator, so the click goes through the normal explicit-wait path in
     * {@link BasePage#click(By)} instead of acting on a card element that may have gone stale.
     *
     * @throws NoSuchElementException if no listed product has that name
     */
    public ProductDetailsPage viewProduct(String productName) {
        String href = findWrapper(productName)
                .findElement(wrapperViewProductLink)
                .getDomAttribute("href");
        click(By.cssSelector("div.features_items a[href='" + href + "']"));
        return new ProductDetailsPage().waitUntilLoaded();
    }

    /**
     * Adds the listed product with exactly this name to the cart and waits for the "Added!" pop-up.
     * <p>
     * Every card has two "Add to cart" links: one always visible and one in a hover overlay.
     * The visible one is used, resolved to its product id first so the click goes through a
     * unique locator (same approach as {@link #viewProduct(String)}).
     *
     * @throws NoSuchElementException if no listed product has that name
     */
    public AddedToCartModal addToCart(String productName) {
        String productId = findWrapper(productName)
                .findElement(wrapperAddToCartLink)
                .getDomAttribute("data-product-id");
        click(By.cssSelector("div.features_items div.productinfo a.add-to-cart[data-product-id='" + productId + "']"));
        return new AddedToCartModal().waitUntilDisplayed();
    }

    /**
     * Adds every product currently listed to the cart, one by one, closing the "Added!" pop-up
     * after each so the next click is not intercepted by its overlay.
     * <p>
     * The listing is read once up front: adding to cart is an AJAX call that leaves the page in
     * place, so the list stays valid for the whole loop. Products are matched by name, which is
     * unique within a listing on this site.
     *
     * @return the products that were added, in listing order, for comparison with the cart
     */
    public List<ProductSummary> addAllToCart() {
        List<ProductSummary> listed = getProducts();
        for (ProductSummary product : listed) {
            addToCart(product.name()).continueShopping();
        }
        return listed;
    }

    private WebElement findWrapper(String productName) {
        return driver.findElements(productWrappers).stream()
                .filter(wrapper -> wrapper.findElement(wrapperCardName).getText().trim().equals(productName))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(
                        "No product named '" + productName + "' on the page. Listed: " + getProductNames()));
    }

    private ProductSummary toProductSummary(WebElement card) {
        return new ProductSummary(
                card.findElement(cardName).getText().trim(),
                card.findElement(cardPrice).getText().trim());
    }
}
