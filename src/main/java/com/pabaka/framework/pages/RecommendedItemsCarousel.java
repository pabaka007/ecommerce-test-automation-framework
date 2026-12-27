package com.pabaka.framework.pages;

import com.pabaka.framework.models.ProductSummary;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;

import java.util.List;
import java.util.Optional;

/**
 * The "Recommended Items" carousel at the bottom of the home page: a Bootstrap 3 carousel whose
 * slides each hold a few product cards with their own "Add to cart" button.
 * <p>
 * A carousel is one of the classic sources of flaky UI tests, for three reasons, and this
 * component handles each of them explicitly:
 * <ol>
 *     <li><b>It moves on its own.</b> The slides rotate every few seconds, so a card found visible
 *     can be gone a moment later. Bootstrap pauses the rotation while the mouse is over the carousel,
 *     so {@link #pause()} hovers it before anything is read or clicked, exactly like a user who is
 *     looking at it.</li>
 *     <li><b>Only one slide is visible.</b> Cards on the other slides are in the DOM but hidden, so
 *     Selenium cannot click them and {@code getText()} returns an empty string for them.
 *     {@link #getAllProducts()} therefore reads {@code textContent}, while {@link #getVisibleProducts()}
 *     reads only the active slide, i.e. what the user actually sees.</li>
 *     <li><b>Slides animate.</b> During the slide transition two slides are on screen and Bootstrap
 *     ignores further arrow clicks. Every navigation waits until the transition has finished
 *     ({@link #waitUntilSettled()}) before the next step, instead of sleeping for a guessed time.</li>
 * </ol>
 * Like {@link SubscriptionFooter} it is a page component, reached through {@link HomePage#recommendedItems()}.
 */
public class RecommendedItemsCarousel extends BasePage {

    private static final String CAROUSEL = "#recommended-item-carousel";
    private static final String SLIDE = CAROUSEL + " .carousel-inner > .item";

    private final By heading = By.cssSelector("div.recommended_items h2.title");
    private final By carousel = By.cssSelector(CAROUSEL);
    private final By slides = By.cssSelector(SLIDE);
    private final By activeSlide = By.cssSelector(SLIDE + ".active");
    /** Bootstrap 3 adds next/prev/left/right to the two slides involved while a transition is running. */
    private final By slidesInTransition = By.cssSelector(
            SLIDE + ".next, " + SLIDE + ".prev, " + SLIDE + ".left, " + SLIDE + ".right");
    private final By nextArrow = By.cssSelector(CAROUSEL + " a.right.recommended-item-control");
    private final By previousArrow = By.cssSelector(CAROUSEL + " a.left.recommended-item-control");

    // Relative to a slide / a card
    private final By slideCards = By.cssSelector("div.productinfo");
    private final By cardName = By.tagName("p");
    private final By cardPrice = By.tagName("h2");
    private final By cardAddToCart = By.cssSelector("a.add-to-cart");

    public boolean isDisplayed() {
        return isDisplayed(carousel);
    }

    /**
     * Section heading as rendered. The theme upper-cases it, so compare case-insensitively.
     */
    public String getHeading() {
        return getText(heading);
    }

    public int getSlideCount() {
        return driver.findElements(slides).size();
    }

    /**
     * Index (0-based) of the slide currently shown, read once the carousel is paused and settled.
     */
    public int getActiveSlideIndex() {
        pause();
        WebElement active = driver.findElement(activeSlide);
        return driver.findElements(slides).indexOf(active);
    }

    /**
     * Products on the slide the user currently sees, in display order.
     */
    public List<ProductSummary> getVisibleProducts() {
        pause();
        return driver.findElement(activeSlide).findElements(slideCards).stream()
                .map(card -> new ProductSummary(card.findElement(cardName).getText().trim(),
                        card.findElement(cardPrice).getText().trim()))
                .toList();
    }

    public List<String> getVisibleProductNames() {
        return getVisibleProducts().stream().map(ProductSummary::name).toList();
    }

    /**
     * Every recommended product across all slides, including the hidden ones. Hidden elements have
     * no rendered text, so {@code textContent} (the DOM text, visible or not) is read instead.
     */
    public List<ProductSummary> getAllProducts() {
        WaitUtils.waitForPresence(slides);
        return driver.findElements(slides).stream()
                .flatMap(slide -> slide.findElements(slideCards).stream())
                .map(card -> new ProductSummary(textContent(card.findElement(cardName)),
                        textContent(card.findElement(cardPrice))))
                .toList();
    }

    /**
     * Clicks the right arrow and waits until the following slide is fully shown.
     */
    public RecommendedItemsCarousel showNext() {
        return navigate(nextArrow, +1);
    }

    /**
     * Clicks the left arrow and waits until the preceding slide is fully shown.
     */
    public RecommendedItemsCarousel showPrevious() {
        return navigate(previousArrow, -1);
    }

    /**
     * Adds a recommended product to the cart, first moving the carousel with the arrows until the
     * product's slide is the one shown (a hidden card cannot be clicked, just as a user cannot click it).
     *
     * @throws NoSuchElementException if no slide contains a product with that name
     */
    public AddedToCartModal addToCart(String productName) {
        WebElement card = showSlideContaining(productName);
        String productId = card.findElement(cardAddToCart).getDomAttribute("data-product-id");
        click(By.cssSelector(SLIDE + ".active a.add-to-cart[data-product-id='" + productId + "']"));
        return new AddedToCartModal().waitUntilDisplayed();
    }

    /**
     * Scrolls the carousel into view and rests the mouse on it, which makes Bootstrap stop the
     * automatic rotation, then waits for any slide transition that was already running to finish.
     */
    public RecommendedItemsCarousel pause() {
        WebElement element = waitForVisible(carousel);
        new Actions(driver).scrollToElement(element).moveToElement(element).perform();
        return waitUntilSettled();
    }

    /**
     * Waits until no transition is running and exactly one slide is active.
     */
    private RecommendedItemsCarousel waitUntilSettled() {
        WaitUtils.waitUntil(d -> d.findElements(slidesInTransition).isEmpty()
                        && d.findElements(activeSlide).size() == 1,
                "the recommended items carousel to finish its slide transition");
        return this;
    }

    private RecommendedItemsCarousel navigate(By arrow, int step) {
        int count = getSlideCount();
        if (count < 2) {
            throw new IllegalStateException("The carousel has " + count + " slide(s), there is nothing to navigate to");
        }
        int expected = Math.floorMod(getActiveSlideIndex() + step, count);
        click(arrow);
        WaitUtils.waitUntil(d -> {
                    List<WebElement> all = d.findElements(slides);
                    List<WebElement> active = d.findElements(activeSlide);
                    return d.findElements(slidesInTransition).isEmpty()
                            && active.size() == 1
                            && all.indexOf(active.get(0)) == expected;
                },
                "recommended items slide " + expected + " to be shown");
        return this;
    }

    private WebElement showSlideContaining(String productName) {
        if (getAllProducts().stream().noneMatch(product -> product.name().equals(productName))) {
            throw new NoSuchElementException("No recommended item named '" + productName
                    + "'. Recommended: " + getAllProducts().stream().map(ProductSummary::name).toList());
        }
        for (int moves = 0; moves < getSlideCount(); moves++) {
            Optional<WebElement> card = findCardOnActiveSlide(productName);
            if (card.isPresent()) {
                return card.get();
            }
            showNext();
        }
        throw new IllegalStateException("'" + productName + "' is recommended but its slide was never shown");
    }

    private Optional<WebElement> findCardOnActiveSlide(String productName) {
        pause();
        return driver.findElement(activeSlide).findElements(slideCards).stream()
                .filter(card -> card.findElement(cardName).getText().trim().equals(productName))
                .findFirst();
    }

    private static String textContent(WebElement element) {
        String text = element.getDomProperty("textContent");
        return text == null ? "" : text.trim();
    }
}
