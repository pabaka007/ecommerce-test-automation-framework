package com.pabaka.tests.hybrid;

import com.pabaka.framework.models.CartItem;
import com.pabaka.framework.models.ProductSummary;
import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.pages.CartPage;
import com.pabaka.framework.pages.CheckoutLoginModal;
import com.pabaka.framework.pages.CheckoutPage;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.ProductsPage;
import com.pabaka.framework.utils.PriceUtils;
import com.pabaka.tests.base.BaseHybridTest;
import com.pabaka.tests.data.TestDataProviders;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.Comparator;
import java.util.List;

/**
 * Cart persistence across login: a visitor fills the cart as a guest and then logs in, and the
 * cart must survive the switch from an anonymous to an authenticated session.
 * <p>
 * This is a classic e-commerce regression: if the session is regenerated on login (a sensible
 * security measure against session fixation) and the cart is not carried over, the customer
 * silently loses everything they picked. Unit and API tests cannot see it; only a browser that
 * keeps its cookies across the login does.
 * <p>
 * The user is created through the API ({@link BaseHybridTest}) so the tests spend their time on
 * the cart, not on the signup form, and the account is always deleted afterwards.
 */
public class HybridCartTest extends BaseHybridTest {

    /** Order-independent comparison: the contract is "same rows", not "same row order". */
    private static final Comparator<CartItem> BY_NAME = Comparator.comparing(CartItem::name);

    private static List<CartItem> sortedByName(List<CartItem> items) {
        return items.stream().sorted(BY_NAME).toList();
    }

    @Test(dataProvider = TestDataProviders.SEARCH_TERMS, dataProviderClass = TestDataProviders.class,
            groups = {"hybrid", "regression"},
            description = "Products found by search and added as a guest are still in the cart after logging in")
    public void searchedProductsAddedAsGuestShouldStayInCartAfterLogin(String term) {
        UserAccount user = givenUserRegisteredViaApi();

        ProductsPage results = new HomePage().goToProducts().searchFor(term);
        Assert.assertEquals(results.getSectionHeading(), ProductsPage.SEARCHED_PRODUCTS_HEADING);
        Assert.assertTrue(results.getProductCount() > 0, "Search for '" + term + "' should find products to add");

        List<ProductSummary> added = results.addAllToCart();
        CartPage guestCart = new HomePage().goToCart();
        List<CartItem> itemsBeforeLogin = guestCart.getItems();
        Assert.assertEquals(itemsBeforeLogin.stream().map(CartItem::toSummary).toList(), added,
                "Guest cart should hold every search result, in order, at the listed price");

        HomePage home = logInViaUi(user);
        Assert.assertEquals(home.getLoggedInUsername(), user.name(), "Header should greet the logged-in user");

        List<CartItem> itemsAfterLogin = home.goToCart().getItems();
        Assert.assertEquals(sortedByName(itemsAfterLogin), sortedByName(itemsBeforeLogin),
                "Logging in must not drop, duplicate or re-price any cart row");
    }

    @Test(groups = {"hybrid", "regression"},
            description = "A guest sent to log in by the checkout prompt comes back to the same cart and can check it out")
    public void guestCartShouldCarryIntoCheckoutAfterLoggingInFromCheckoutPrompt() {
        UserAccount user = givenUserRegisteredViaApi();
        String productName = "Blue Top";
        int quantity = 3;

        CartPage guestCart = new HomePage().goToProducts()
                .viewProduct(productName)
                .setQuantity(quantity)
                .addToCart()
                .viewCart();
        List<CartItem> itemsBeforeLogin = guestCart.getItems();
        Assert.assertEquals(itemsBeforeLogin.size(), 1, "Guest cart should have one row: " + itemsBeforeLogin);
        Assert.assertEquals(itemsBeforeLogin.get(0).quantity(), quantity, "Quantity in guest cart");

        CheckoutLoginModal prompt = guestCart.proceedToCheckoutAsGuest();
        HomePage home = prompt.clickRegisterLogin().loginAs(user.email(), user.password());

        CartPage userCart = home.goToCart();
        List<CartItem> itemsAfterLogin = userCart.getItems();
        Assert.assertEquals(itemsAfterLogin, itemsBeforeLogin,
                "Cart after login should be the guest cart, quantity included");

        CheckoutPage checkoutPage = userCart.proceedToCheckout();
        SoftAssert soft = new SoftAssert();
        soft.assertEquals(checkoutPage.getOrderItems(), itemsBeforeLogin,
                "Order review should list the items picked before logging in");
        soft.assertEquals(PriceUtils.parseAmount(checkoutPage.getTotalAmount()),
                PriceUtils.parseAmount(itemsBeforeLogin.get(0).total()),
                "Total Amount should equal the single line total");
        soft.assertAll();
    }
}
