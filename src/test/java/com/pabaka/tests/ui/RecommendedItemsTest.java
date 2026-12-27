package com.pabaka.tests.ui;

import com.pabaka.framework.api.CatalogApiClient;
import com.pabaka.framework.models.CartItem;
import com.pabaka.framework.models.ProductSummary;
import com.pabaka.framework.pages.AddedToCartModal;
import com.pabaka.framework.pages.CartPage;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.RecommendedItemsCarousel;
import com.pabaka.framework.utils.PriceUtils;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * UI tests for the "Recommended Items" carousel on the home page.
 * <p>
 * Nothing about the carousel's content is hard-coded: the products are read from the page, and
 * the catalogue API is used as the oracle for their prices. The navigation tests depend only on
 * the number of slides the page actually renders, so they keep working if the site adds or
 * removes recommended products. All waiting happens inside {@link RecommendedItemsCarousel}, which
 * pauses the auto-rotation and waits for slide transitions to finish, so the tests stay readable
 * and free of timing logic.
 */
public class RecommendedItemsTest extends BaseTest {

    private RecommendedItemsCarousel openCarousel() {
        return new HomePage().recommendedItems();
    }

    private static void requireSeveralSlides(RecommendedItemsCarousel carousel) {
        if (carousel.getSlideCount() < 2) {
            throw new SkipException("Carousel has only " + carousel.getSlideCount() + " slide(s); navigation cannot be tested");
        }
    }

    @Test(groups = {"smoke"}, description = "Home page shows the Recommended Items carousel with products")
    public void recommendedItemsShouldBeShownOnHomePage() {
        RecommendedItemsCarousel carousel = openCarousel();

        Assert.assertTrue(carousel.isDisplayed(), "Recommended items carousel should be shown");
        Assert.assertTrue(carousel.getHeading().equalsIgnoreCase("Recommended items"),
                "Unexpected heading: " + carousel.getHeading());
        Assert.assertFalse(carousel.getVisibleProducts().isEmpty(), "The visible slide should show at least one product");

        List<String> allNames = carousel.getAllProducts().stream().map(ProductSummary::name).toList();
        Assert.assertEquals(new HashSet<>(allNames).size(), allNames.size(),
                "No product should be recommended twice: " + allNames);
    }

    @Test(groups = {"regression"},
            description = "Every recommended product exists in GET /productsList with the same price")
    public void recommendedProductsShouldMatchCatalogApi() {
        Map<String, Set<Integer>> apiPricesByName = CatalogApiClient.getAllProducts().products().stream()
                .collect(Collectors.groupingBy(product -> product.name().trim(),
                        Collectors.mapping(product -> PriceUtils.parseAmount(product.price()), Collectors.toSet())));

        List<ProductSummary> recommended = openCarousel().getAllProducts();
        Assert.assertFalse(recommended.isEmpty(), "The carousel should recommend at least one product");

        SoftAssert soft = new SoftAssert();
        for (ProductSummary product : recommended) {
            Set<Integer> apiPrices = apiPricesByName.get(product.name());
            soft.assertNotNull(apiPrices, "'" + product.name() + "' is recommended but missing from the catalogue API");
            if (apiPrices != null) {
                soft.assertTrue(apiPrices.contains(PriceUtils.parseAmount(product.price())),
                        "Price of '" + product.name() + "' is " + product.price() + " but the API says " + apiPrices);
            }
        }
        soft.assertAll();
    }

    @Test(groups = {"regression"},
            description = "The arrows step through every slide once, show different products and wrap around")
    public void arrowsShouldCycleThroughEverySlideAndWrapAround() {
        RecommendedItemsCarousel carousel = openCarousel();
        requireSeveralSlides(carousel);
        int slideCount = carousel.getSlideCount();
        int startIndex = carousel.getActiveSlideIndex();
        List<String> firstSlide = carousel.getVisibleProductNames();

        List<String> seen = new ArrayList<>(firstSlide);
        for (int step = 1; step < slideCount; step++) {
            List<String> shown = carousel.showNext().getVisibleProductNames();
            Assert.assertFalse(shown.isEmpty(), "Slide " + step + " should show products");
            Assert.assertTrue(shown.stream().noneMatch(seen::contains),
                    "Slide " + step + " repeats products already seen: " + shown + " vs " + seen);
            seen.addAll(shown);
        }

        Assert.assertEquals(seen.stream().sorted().toList(),
                carousel.getAllProducts().stream().map(ProductSummary::name).sorted().toList(),
                "Browsing every slide should reveal every recommended product");

        carousel.showNext();
        Assert.assertEquals(carousel.getActiveSlideIndex(), startIndex, "'Next' on the last slide should wrap to the first");
        Assert.assertEquals(carousel.getVisibleProductNames(), firstSlide);

        carousel.showPrevious();
        Assert.assertEquals(carousel.getActiveSlideIndex(), Math.floorMod(startIndex - 1, slideCount),
                "'Previous' on the first slide should wrap to the last");
    }

    @Test(groups = {"smoke"},
            description = "A recommended product from a later slide can be added to the cart at its shown price")
    public void recommendedItemShouldBeAddedToCart() {
        RecommendedItemsCarousel carousel = openCarousel();
        List<ProductSummary> recommended = carousel.getAllProducts();
        Assert.assertFalse(recommended.isEmpty(), "The carousel should recommend at least one product");
        // The last product sits on the last slide, so the carousel has to be navigated to reach it.
        ProductSummary chosen = recommended.get(recommended.size() - 1);

        AddedToCartModal modal = carousel.addToCart(chosen.name());
        Assert.assertEquals(modal.getHeading(), "Added!", "Pop-up should confirm the product was added");
        CartPage cartPage = modal.viewCart();

        List<CartItem> items = cartPage.getItems();
        Assert.assertEquals(items.stream().map(CartItem::toSummary).toList(), List.of(chosen),
                "Cart should hold exactly the recommended product at the price shown in the carousel");
        Assert.assertEquals(items.get(0).quantity(), 1, "Quantity of " + chosen.name());
        Assert.assertTrue(items.get(0).hasConsistentTotal(), "Total should equal price x quantity: " + items.get(0));
    }
}
