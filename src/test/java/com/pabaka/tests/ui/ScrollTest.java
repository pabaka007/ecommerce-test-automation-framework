package com.pabaka.tests.ui;

import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.SubscriptionFooter;
import com.pabaka.framework.utils.ViewportUtils;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * UI tests for scrolling the home page down to the footer and back to the top, with the site's
 * "back to top" arrow and without it.
 * <p>
 * The assertions are about the <i>viewport</i> (what the user can see right now), not about
 * {@code isDisplayed()}: the hero banner and the footer are both "displayed" all the time, whatever the
 * scroll position, so only {@link ViewportUtils} can tell whether a scroll actually happened.
 * Scrolling is done with Selenium 4 wheel actions rather than {@code window.scrollTo}, so the page
 * receives the same events a real user's scroll produces (the arrow only appears in reaction to them).
 */
public class ScrollTest extends BaseTest {

    @Test(groups = {"smoke"},
            description = "The back-to-top arrow is hidden at the top and appears once the user scrolls down to the footer")
    public void scrollingDownShouldRevealFooterAndScrollUpArrow() {
        HomePage home = new HomePage();
        Assert.assertTrue(ViewportUtils.isAtTop(), "A freshly loaded page should start at the top");
        Assert.assertTrue(home.isHeroInViewport(), "The hero banner should be visible at the top");
        Assert.assertTrue(home.isScrollUpArrowHidden(), "The back-to-top arrow should be hidden at the top");

        SubscriptionFooter footer = home.scrollDownToFooter();

        Assert.assertTrue(footer.getHeading().equalsIgnoreCase("Subscription"),
                "Unexpected footer heading: " + footer.getHeading());
        Assert.assertFalse(home.isHeroInViewport(), "The hero banner should be scrolled out of view");
        Assert.assertTrue(home.isScrollUpArrowShown(), "The back-to-top arrow should appear after scrolling down");
    }

    @Test(groups = {"regression"},
            description = "The back-to-top arrow scrolls the page back up to the hero banner and then hides itself")
    public void scrollUpArrowShouldReturnToTop() {
        HomePage home = new HomePage();
        SubscriptionFooter footer = home.scrollDownToFooter();

        home.scrollUpWithArrow();

        Assert.assertTrue(ViewportUtils.isAtTop(), "The page should be scrolled all the way to the top");
        Assert.assertTrue(home.isHeroInViewport(), "The hero banner should be back in view");
        Assert.assertTrue(home.getHeroText().equalsIgnoreCase(HomePage.HERO_TEXT),
                "Unexpected hero text: " + home.getHeroText());
        Assert.assertFalse(footer.isInViewport(), "The footer should be out of view again");
        Assert.assertTrue(home.isScrollUpArrowHidden(), "The back-to-top arrow should hide once back at the top");
    }

    @Test(groups = {"regression"},
            description = "Scrolling up with the mouse wheel, without the arrow, also brings the hero banner back into view")
    public void mouseWheelScrollUpShouldReturnToTop() {
        HomePage home = new HomePage();
        SubscriptionFooter footer = home.scrollDownToFooter();

        home.scrollUpWithMouseWheel();

        Assert.assertTrue(home.isHeroInViewport(), "The hero banner should be back in view");
        Assert.assertTrue(home.getHeroText().equalsIgnoreCase(HomePage.HERO_TEXT),
                "Unexpected hero text: " + home.getHeroText());
        Assert.assertFalse(footer.isInViewport(), "The footer should be out of view again");
    }
}
