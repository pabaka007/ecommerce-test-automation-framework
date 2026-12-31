package com.pabaka.framework.pages;

import com.pabaka.framework.utils.ViewportUtils;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.interactions.Actions;

public class HomePage extends BasePage {

    public static final String HERO_TEXT = "Full-Fledged practice website for Automation Engineers";

    private final By logo = By.cssSelector("div.logo img");
    private final By signupLoginLink = By.cssSelector("a[href='/login']");
    private final By productsLink = By.cssSelector("a[href='/products']");
    private final By contactUsLink = By.cssSelector("a[href='/contact_us']");
    private final By testCasesLink = By.cssSelector("ul.navbar-nav a[href='/test_cases']");
    /** "Test Cases" button on the slide currently shown in the hero carousel. */
    private final By heroTestCasesButton = By.cssSelector("#slider-carousel .item.active a.test_cases_list");
    private final By cartLink = By.cssSelector("ul.navbar-nav a[href='/view_cart']");
    private final By logoutLink = By.cssSelector("a[href='/logout']");
    private final By deleteAccountLink = By.cssSelector("a[href='/delete_account']");
    private final By loggedInAsUsername = By.xpath("//a[contains(normalize-space(), 'Logged in as')]/b");
    /** Heading of the slide currently shown in the hero carousel at the top of the page. */
    private final By heroHeading = By.cssSelector("#slider-carousel .item.active h2");
    /** Fixed "back to top" arrow injected by the site's jQuery scrollUp plugin once the page is scrolled down. */
    private final By scrollUpArrow = By.id("scrollUp");

    public boolean isLoaded() {
        return isDisplayed(logo);
    }

    public LoginPage goToSignupLogin() {
        click(signupLoginLink);
        return new LoginPage().waitUntilLoaded();
    }

    public ProductsPage goToProducts() {
        click(productsLink);
        return new ProductsPage().waitUntilLoaded();
    }

    public CartPage goToCart() {
        click(cartLink);
        return new CartPage().waitUntilLoaded();
    }

    /**
     * The Category / Brands sidebar shown next to the "Features Items" grid.
     */
    public CatalogSidebar sidebar() {
        return new CatalogSidebar();
    }

    /**
     * The "Recommended Items" carousel at the bottom of the home page.
     */
    public RecommendedItemsCarousel recommendedItems() {
        return new RecommendedItemsCarousel();
    }

    /**
     * The newsletter "Subscription" box in the footer.
     */
    public SubscriptionFooter footer() {
        return new SubscriptionFooter();
    }

    /**
     * Opens the "Test Cases" page from the header navigation.
     */
    public TestCasesPage goToTestCases() {
        click(testCasesLink);
        return new TestCasesPage().waitUntilLoaded();
    }

    /**
     * Opens the "Test Cases" page from the button on the hero carousel's current slide.
     */
    public TestCasesPage goToTestCasesFromHero() {
        click(heroTestCasesButton);
        return new TestCasesPage().waitUntilLoaded();
    }

    public ContactUsPage goToContactUs() {
        click(contactUsLink);
        return new ContactUsPage().waitUntilLoaded();
    }

    /**
     * Blocks until the "Logged in as &lt;name&gt;" header entry is visible.
     */
    public HomePage waitUntilLoggedIn() {
        waitForVisible(loggedInAsUsername);
        return this;
    }

    public boolean isUserLoggedIn() {
        return isDisplayed(loggedInAsUsername);
    }

    public String getLoggedInUsername() {
        return getText(loggedInAsUsername);
    }

    /**
     * Deletes the logged-in user's account (available in the header only while logged in).
     */
    public AccountConfirmationPage deleteAccount() {
        click(deleteAccountLink);
        return new AccountConfirmationPage().waitUntilLoaded();
    }

    public LoginPage logout() {
        click(logoutLink);
        return new LoginPage().waitUntilLoaded();
    }

    // ---------------------------------------------------------------- scrolling

    /**
     * Scrolls down to the footer at the bottom of the page.
     */
    public SubscriptionFooter scrollDownToFooter() {
        return footer().scrollIntoView();
    }

    public String getHeroText() {
        return getText(heroHeading);
    }

    /**
     * Whether the hero banner at the top of the page is inside the visible window. Unlike
     * {@code isDisplayed()}, this is {@code false} once the user has scrolled past it.
     */
    public boolean isHeroInViewport() {
        return ViewportUtils.isInViewport(WaitUtils.waitForPresence(heroHeading));
    }

    /**
     * Waits for the "back to top" arrow to fade in (the plugin shows it after a scroll event).
     */
    public boolean isScrollUpArrowShown() {
        return isDisplayed(scrollUpArrow);
    }

    /**
     * Waits for the "back to top" arrow to fade out (or never to have appeared).
     */
    public boolean isScrollUpArrowHidden() {
        try {
            return WaitUtils.waitForInvisible(scrollUpArrow);
        } catch (TimeoutException e) {
            return false;
        }
    }

    /**
     * Clicks the "back to top" arrow and waits for its animated scroll to reach the top of the page.
     */
    public HomePage scrollUpWithArrow() {
        click(scrollUpArrow);
        WaitUtils.waitUntil(d -> ViewportUtils.isAtTop(), "the scroll-up arrow to bring the page back to the top");
        return this;
    }

    /**
     * Scrolls back to the top without the arrow, with the mouse wheel, and waits until the page is there.
     * The wheel delta is the current offset plus a margin; the browser clamps it at the top.
     */
    public HomePage scrollUpWithMouseWheel() {
        int delta = Math.toIntExact(ViewportUtils.getScrollY()) + 100;
        new Actions(driver).scrollByAmount(0, -delta).perform();
        WaitUtils.waitUntil(d -> ViewportUtils.isAtTop(), "the mouse wheel to bring the page back to the top");
        return this;
    }
}
