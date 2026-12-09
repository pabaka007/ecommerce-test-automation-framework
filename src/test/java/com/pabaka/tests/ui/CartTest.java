package com.pabaka.tests.ui;

import com.pabaka.framework.models.CartItem;
import com.pabaka.framework.models.ProductSummary;
import com.pabaka.framework.pages.AddedToCartModal;
import com.pabaka.framework.pages.CartPage;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.ProductDetailsPage;
import com.pabaka.framework.pages.ProductsPage;
import com.pabaka.framework.utils.PriceUtils;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;

/**
 * UI tests for adding products to the cart and removing them again.
 * <p>
 * The cart of an anonymous visitor is tied to the browser session, and {@link BaseTest} starts a
 * fresh browser per test, so every test begins with an empty cart and needs no clean-up.
 * Expected prices are taken from the listing card the user clicked, not hard-coded, so the tests
 * check that the cart agrees with the catalogue rather than with a snapshot of it.
 */
public class CartTest extends BaseTest {

    private ProductsPage openProductsPage() {
        return new HomePage().goToProducts();
    }

    @Test(groups = {"smoke"}, description = "A new visitor's cart is empty")
    public void newVisitorShouldSeeEmptyCart() {
        CartPage cartPage = new HomePage().goToCart();

        Assert.assertTrue(cartPage.isLoaded(), "Cart page should be loaded");
        Assert.assertTrue(cartPage.getItems().isEmpty(), "Cart should have no items: " + cartPage.getItems());
        Assert.assertTrue(cartPage.isEmptyMessageDisplayed(), "'Cart is empty!' message should be shown");
        Assert.assertTrue(cartPage.getEmptyCartMessage().contains(CartPage.EMPTY_CART_TEXT),
                "Unexpected empty-cart message: " + cartPage.getEmptyCartMessage());
    }

    @Test(groups = {"smoke"},
            description = "Two products added from the listing appear in the cart with the listed price, quantity 1 and a correct total")
    public void addedProductsShouldAppearInCartWithListedPriceAndCorrectTotal() {
        ProductsPage productsPage = openProductsPage();
        List<ProductSummary> listed = productsPage.getProducts();
        Assert.assertTrue(listed.size() >= 2, "Need at least two products in the catalogue, found " + listed);
        List<ProductSummary> chosen = listed.subList(0, 2);

        AddedToCartModal modal = productsPage.addToCart(chosen.get(0).name());
        Assert.assertEquals(modal.getHeading(), "Added!", "Pop-up should confirm the product was added");
        modal.continueShopping();
        CartPage cartPage = productsPage.addToCart(chosen.get(1).name()).viewCart();

        List<CartItem> items = cartPage.getItems();
        Assert.assertEquals(items.stream().map(CartItem::toSummary).toList(), chosen,
                "Cart should hold exactly the added products, in order, at the listed prices");

        SoftAssert soft = new SoftAssert();
        for (CartItem item : items) {
            soft.assertEquals(item.quantity(), 1, "Quantity of " + item.name());
            soft.assertTrue(item.hasConsistentTotal(), "Total should equal price x quantity: " + item);
        }
        soft.assertTrue(cartPage.isProceedToCheckoutDisplayed(), "'Proceed To Checkout' should be visible");
        soft.assertAll();
    }

    @Test(groups = {"regression"}, description = "Quantity chosen on the product details page is carried into the cart")
    public void quantityFromDetailsPageShouldBeCarriedIntoCart() {
        int quantity = 4;
        String productName = "Blue Top";

        ProductDetailsPage detailsPage = openProductsPage().viewProduct(productName);
        String unitPrice = detailsPage.getPrice();
        CartPage cartPage = detailsPage.setQuantity(quantity).addToCart().viewCart();

        CartItem item = cartPage.findItem(productName)
                .orElseThrow(() -> new AssertionError(productName + " should be in the cart: " + cartPage.getItems()));
        Assert.assertEquals(item.quantity(), quantity, "Quantity in cart");
        Assert.assertEquals(item.price(), unitPrice, "Unit price in cart should match the details page");
        Assert.assertEquals(PriceUtils.parseAmount(item.total()), PriceUtils.parseAmount(unitPrice) * quantity,
                "Line total should be unit price x " + quantity + ": " + item);
    }

    @Test(groups = {"regression"}, description = "Adding the same product twice increases its quantity instead of adding a second row")
    public void addingSameProductTwiceShouldIncreaseQuantity() {
        ProductsPage productsPage = openProductsPage();
        String productName = productsPage.getProductNames().get(0);

        productsPage.addToCart(productName).continueShopping();
        CartPage cartPage = productsPage.addToCart(productName).viewCart();

        List<CartItem> items = cartPage.getItems();
        Assert.assertEquals(items.size(), 1, "Cart should have a single row: " + items);
        Assert.assertEquals(items.get(0).quantity(), 2, "Quantity of " + productName);
        Assert.assertTrue(items.get(0).hasConsistentTotal(), "Total should equal price x quantity: " + items.get(0));
    }

    @Test(groups = {"regression"},
            description = "Removing products deletes only the chosen row, and removing the last one shows the empty-cart message")
    public void removingProductsShouldUpdateCartAndFinallyEmptyIt() {
        ProductsPage productsPage = openProductsPage();
        List<String> names = productsPage.getProductNames();
        Assert.assertTrue(names.size() >= 2, "Need at least two products in the catalogue, found " + names);
        String first = names.get(0);
        String second = names.get(1);

        productsPage.addToCart(first).continueShopping();
        CartPage cartPage = productsPage.addToCart(second).viewCart();
        Assert.assertEquals(cartPage.getItemNames(), List.of(first, second), "Cart before removal");

        cartPage.removeItem(first);
        Assert.assertEquals(cartPage.getItemNames(), List.of(second), "Only the other product should remain");

        cartPage.removeItem(second);
        Assert.assertTrue(cartPage.getItems().isEmpty(), "Cart should be empty: " + cartPage.getItems());
        Assert.assertTrue(cartPage.isEmptyMessageDisplayed(), "'Cart is empty!' message should be shown");
    }
}
