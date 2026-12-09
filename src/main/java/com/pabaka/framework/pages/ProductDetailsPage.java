package com.pabaka.framework.pages;

import com.pabaka.framework.models.ProductDetails;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;

/**
 * A single product's page ("/product_details/&lt;id&gt;"): name, category, price, stock
 * information, a quantity box with "Add to cart", and a "Write Your Review" form.
 * <p>
 * The info block has no data-qa hooks and its fields are plain {@code <p>} elements
 * ("Availability: In Stock", "Brand: Polo", ...). Instead of depending on their order,
 * each field is located by the label it starts with, so a reordered or newly added
 * field does not break the page object.
 */
public class ProductDetailsPage extends BasePage {

    private static final String PATH = "/product_details/";
    public static final String REVIEW_THANK_YOU_MESSAGE = "Thank you for your review.";

    private final By productInfo = By.cssSelector("div.product-information");
    private final By productName = By.cssSelector("div.product-information h2");
    private final By productPrice = By.cssSelector("div.product-information > span > span");
    private final By quantityInput = By.id("quantity");
    private final By addToCartButton = By.cssSelector("div.product-information button.cart");

    // "Write Your Review" form
    private final By writeReviewTab = By.cssSelector("a[href='#reviews']");
    private final By reviewNameInput = By.id("name");
    private final By reviewEmailInput = By.id("email");
    private final By reviewTextArea = By.id("review");
    private final By submitReviewButton = By.id("button-review");
    private final By reviewSuccessMessage = By.cssSelector("#review-section span");

    /**
     * Info paragraph starting with the given label, e.g. {@code "Brand:"}.
     * Labels are constants of this class, never user input, so building XPath from them is safe.
     */
    private By infoField(String label) {
        return By.xpath("//div[contains(@class,'product-information')]/p[starts-with(normalize-space(), '"
                + label + "')]");
    }

    public ProductDetailsPage waitUntilLoaded() {
        WaitUtils.waitForUrlContains(PATH);
        waitForVisible(productInfo);
        return this;
    }

    public boolean isLoaded() {
        return driver.getCurrentUrl().contains(PATH) && isDisplayed(productInfo);
    }

    public String getName() {
        return getText(productName);
    }

    public String getPrice() {
        return getText(productPrice);
    }

    /** e.g. {@code "Women > Tops"}. */
    public String getCategory() {
        return getInfoValue("Category:");
    }

    public String getAvailability() {
        return getInfoValue("Availability:");
    }

    public String getCondition() {
        return getInfoValue("Condition:");
    }

    public String getBrand() {
        return getInfoValue("Brand:");
    }

    /**
     * Reads the whole info block in one go, so tests can assert on a single value object.
     */
    public ProductDetails getProductDetails() {
        return new ProductDetails(
                getName(),
                getCategory(),
                getPrice(),
                getAvailability(),
                getCondition(),
                getBrand());
    }

    public String getQuantity() {
        return getValue(quantityInput);
    }

    public ProductDetailsPage setQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1, was " + quantity);
        }
        type(quantityInput, String.valueOf(quantity));
        return this;
    }

    /**
     * Adds the product to the cart with the quantity currently in the quantity box
     * (call {@link #setQuantity(int)} first to change it) and waits for the "Added!" pop-up.
     */
    public AddedToCartModal addToCart() {
        click(addToCartButton);
        return new AddedToCartModal().waitUntilDisplayed();
    }

    public boolean isWriteReviewSectionDisplayed() {
        return isDisplayed(writeReviewTab);
    }

    /**
     * Fills in and submits the review form. The form posts via AJAX and the page stays the same,
     * so the thank-you message (hidden until then) is the signal that the review was accepted.
     */
    public ProductDetailsPage submitReview(String name, String email, String review) {
        type(reviewNameInput, name);
        type(reviewEmailInput, email);
        type(reviewTextArea, review);
        click(submitReviewButton);
        return this;
    }

    public String getReviewSuccessMessage() {
        return getText(reviewSuccessMessage);
    }

    /** Strips the "Label:" prefix, so "Brand: Polo" becomes "Polo". */
    private String getInfoValue(String label) {
        return getText(infoField(label)).substring(label.length()).trim();
    }
}
