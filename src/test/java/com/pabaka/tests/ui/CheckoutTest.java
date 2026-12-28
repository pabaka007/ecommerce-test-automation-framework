package com.pabaka.tests.ui;

import com.pabaka.framework.config.ConfigReader;
import com.pabaka.framework.downloads.DownloadedFile;
import com.pabaka.framework.driver.DriverManager;
import com.pabaka.framework.models.AddressDetails;
import com.pabaka.framework.models.CartItem;
import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.pages.CartPage;
import com.pabaka.framework.pages.CheckoutLoginModal;
import com.pabaka.framework.pages.CheckoutPage;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.LoginPage;
import com.pabaka.framework.pages.OrderPlacedPage;
import com.pabaka.framework.pages.ProductsPage;
import com.pabaka.framework.reporting.AllureAttachments;
import com.pabaka.framework.utils.PriceUtils;
import com.pabaka.framework.utils.TestDataUtils;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;
import java.util.regex.Pattern;

/**
 * UI tests for the checkout flow: cart -> checkout (address + order review) -> payment -> order placed.
 * <p>
 * Checkout needs a logged-in user, so tests that go past the cart register a fresh user first and
 * delete it in {@link #deleteRegisteredUser()}. The user is kept in a {@link ThreadLocal} because
 * TestNG shares one instance of this class between test methods, and with {@code parallel="methods"}
 * a plain field would be overwritten by another thread's user.
 */
public class CheckoutTest extends BaseTest {

    private static final String CHECKOUT_LOGIN_PROMPT = "Register / Login account to proceed on checkout.";

    private final ThreadLocal<UserAccount> registeredUser = new ThreadLocal<>();

    /**
     * Registers a brand-new user (who is logged in automatically) and remembers it for clean-up.
     */
    private HomePage registerNewUser() {
        UserAccount user = TestDataUtils.newUser();
        HomePage home = new HomePage().goToSignupLogin()
                .signupAs(user.name(), user.email())
                .createAccount(user)
                .clickContinue()
                .waitUntilLoggedIn();
        registeredUser.set(user);
        return home;
    }

    /**
     * Deletes the account created by the test, pass or fail. TestNG runs a subclass's
     * {@code @AfterMethod} before the inherited one, so the browser from {@link BaseTest} is still open.
     * A failed clean-up is logged, not thrown, so it can never hide the real test result.
     */
    @AfterMethod(alwaysRun = true)
    public void deleteRegisteredUser() {
        UserAccount user = registeredUser.get();
        registeredUser.remove();
        if (user == null || !DriverManager.hasDriver()) {
            return;
        }
        try {
            DriverManager.getDriver().get(ConfigReader.get("base.url"));
            new HomePage().deleteAccount();
            log.info("Deleted test account {}", user.email());
        } catch (RuntimeException e) {
            log.warn("Could not delete test account {}: {}", user.email(), e.getMessage());
        }
    }

    @Test(groups = {"regression"},
            description = "A guest who proceeds to checkout is asked to register or log in first")
    public void guestCheckoutShouldPromptToRegisterOrLogin() {
        ProductsPage productsPage = new HomePage().goToProducts();
        CartPage cartPage = productsPage.addToCart(productsPage.getProductNames().get(0)).viewCart();

        CheckoutLoginModal modal = cartPage.proceedToCheckoutAsGuest();
        Assert.assertTrue(modal.getMessage().contains(CHECKOUT_LOGIN_PROMPT),
                "Unexpected checkout pop-up message: " + modal.getMessage());

        LoginPage loginPage = modal.clickRegisterLogin();
        Assert.assertTrue(loginPage.isLoaded(), "'Register / Login' should open the login page");
    }

    @Test(groups = {"regression"},
            description = "Checkout shows the address the user registered with as both delivery and billing address")
    public void checkoutShouldShowRegisteredAddressForDeliveryAndBilling() {
        HomePage home = registerNewUser();
        ProductsPage productsPage = home.goToProducts();
        CheckoutPage checkoutPage = productsPage.addToCart(productsPage.getProductNames().get(0))
                .viewCart()
                .proceedToCheckout();

        AddressDetails expected = AddressDetails.expectedFor(registeredUser.get());
        SoftAssert soft = new SoftAssert();
        soft.assertEquals(checkoutPage.getDeliveryAddress(), expected, "Delivery address");
        soft.assertEquals(checkoutPage.getBillingAddress(), expected, "Billing address");
        soft.assertAll();
    }

    @Test(groups = {"smoke"},
            description = "Registered user reviews the order (same items as the cart, correct total), pays and gets an order confirmation")
    public void registeredUserCanReviewOrderAndPlaceIt() {
        HomePage home = registerNewUser();
        ProductsPage productsPage = home.goToProducts();
        List<String> names = productsPage.getProductNames();
        Assert.assertTrue(names.size() >= 2, "Need at least two products in the catalogue, found " + names);

        productsPage.addToCart(names.get(0)).continueShopping();
        CartPage cartPage = productsPage.addToCart(names.get(1)).viewCart();
        List<CartItem> cartItems = cartPage.getItems();

        CheckoutPage checkoutPage = cartPage.proceedToCheckout();
        Assert.assertEquals(checkoutPage.getOrderItems(), cartItems, "Order review should list exactly the cart items");

        int expectedTotal = cartItems.stream()
                .mapToInt(item -> PriceUtils.parseAmount(item.total()))
                .sum();
        Assert.assertEquals(PriceUtils.parseAmount(checkoutPage.getTotalAmount()), expectedTotal,
                "Total Amount should be the sum of the line totals " + cartItems);

        OrderPlacedPage orderPlaced = checkoutPage
                .enterComment("Automated test order - please ignore.")
                .placeOrder()
                .payAndConfirmOrder(TestDataUtils.testCard(registeredUser.get()));

        SoftAssert soft = new SoftAssert();
        soft.assertTrue(OrderPlacedPage.ORDER_PLACED_HEADING.equalsIgnoreCase(orderPlaced.getHeading()),
                "Unexpected heading: " + orderPlaced.getHeading());
        soft.assertEquals(orderPlaced.getConfirmationMessage(), OrderPlacedPage.CONFIRMATION_MESSAGE);
        soft.assertTrue(orderPlaced.isDownloadInvoiceDisplayed(), "'Download Invoice' should be offered");
        soft.assertAll();

        Assert.assertTrue(orderPlaced.clickContinue().waitUntilLoggedIn().isUserLoggedIn(),
                "User should still be logged in after placing the order");
    }

    @Test(groups = {"regression"},
            description = "After placing an order, the downloaded invoice is a text file for this user with the amount paid")
    public void downloadedInvoiceShouldShowTheAmountPaid() {
        HomePage home = registerNewUser();
        UserAccount user = registeredUser.get();
        ProductsPage productsPage = home.goToProducts();
        CheckoutPage checkoutPage = productsPage.addToCart(productsPage.getProductNames().get(0))
                .viewCart()
                .proceedToCheckout();
        int amountPaid = PriceUtils.parseAmount(checkoutPage.getTotalAmount());

        OrderPlacedPage orderPlaced = checkoutPage
                .enterComment("Automated test order - please ignore.")
                .placeOrder()
                .payAndConfirmOrder(TestDataUtils.testCard(user));
        Assert.assertTrue(orderPlaced.getInvoiceUrl().endsWith("/" + amountPaid),
                "Invoice link should carry the amount paid (" + amountPaid + "): " + orderPlaced.getInvoiceUrl());

        DownloadedFile invoice = orderPlaced.downloadInvoice();
        AllureAttachments.downloadedFile(invoice);
        String text = invoice.text();

        SoftAssert soft = new SoftAssert();
        soft.assertEquals(invoice.statusCode(), 200, "HTTP status of " + invoice);
        soft.assertTrue(invoice.isAttachment(),
                "Invoice should be offered as a download, Content-Disposition was '" + invoice.contentDisposition() + "'");
        soft.assertTrue(invoice.fileName().map(name -> name.toLowerCase().endsWith(".txt")).orElse(false),
                "Invoice should be a .txt file: " + invoice);
        soft.assertTrue(Pattern.compile("\\b" + amountPaid + "\\b").matcher(text).find(),
                "Invoice should state the amount paid (" + amountPaid + "): " + text);
        soft.assertTrue(text.toLowerCase().contains(user.firstName().toLowerCase()),
                "Invoice should be addressed to " + user.firstName() + ": " + text);
        soft.assertAll();
    }
}
