package com.pabaka.tests.ui;

import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.SubscriptionFooter;
import com.pabaka.framework.utils.TestDataUtils;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * UI tests for the newsletter subscription box in the site-wide footer.
 * <p>
 * The footer is one shared component ({@link SubscriptionFooter}), so the same page object is
 * exercised from two different pages: if the footer markup changes, one class is updated and both
 * tests follow. Every run subscribes a new, unique address, so the tests never depend on what
 * earlier runs left behind.
 */
public class SubscriptionTest extends BaseTest {

    private static String newSubscriberEmail() {
        return TestDataUtils.uniqueEmail("qa.newsletter");
    }

    @Test(groups = {"smoke"}, description = "Visitor can subscribe to the newsletter from the home page footer")
    public void subscribeFromHomePageShouldShowSuccess() {
        SubscriptionFooter footer = new HomePage().footer();
        Assert.assertTrue(footer.isDisplayed(), "Subscription box should be shown in the footer");
        Assert.assertTrue(footer.getHeading().equalsIgnoreCase("Subscription"),
                "Unexpected footer heading: " + footer.getHeading());

        footer.subscribe(newSubscriberEmail());

        Assert.assertEquals(footer.getSuccessMessage(), SubscriptionFooter.SUCCESS_TEXT);
    }

    @Test(groups = {"regression"}, description = "Visitor can subscribe to the newsletter from the cart page footer")
    public void subscribeFromCartPageShouldShowSuccess() {
        SubscriptionFooter footer = new HomePage().goToCart().footer();
        Assert.assertTrue(footer.isDisplayed(), "Subscription box should be shown on the cart page too");

        footer.subscribe(newSubscriberEmail());

        Assert.assertEquals(footer.getSuccessMessage(), SubscriptionFooter.SUCCESS_TEXT);
    }

    @Test(groups = {"regression"},
            description = "A malformed address is flagged by the browser's built-in email validation")
    public void malformedEmailShouldFailBrowserValidation() {
        SubscriptionFooter footer = new HomePage().footer().subscribe("not-an-email");

        Assert.assertFalse(footer.getEmailValidationMessage().isEmpty(),
                "The browser should reject 'not-an-email' as an email address");
        Assert.assertEquals(footer.getEnteredEmail(), "not-an-email", "The typed value should be kept for correction");
    }
}
