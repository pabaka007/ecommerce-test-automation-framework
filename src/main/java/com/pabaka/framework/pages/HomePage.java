package com.pabaka.framework.pages;

import org.openqa.selenium.By;

public class HomePage extends BasePage {

    private final By logo = By.cssSelector("div.logo img");
    private final By signupLoginLink = By.cssSelector("a[href='/login']");
    private final By productsLink = By.cssSelector("a[href='/products']");
    private final By contactUsLink = By.cssSelector("a[href='/contact_us']");
    private final By cartLink = By.cssSelector("ul.navbar-nav a[href='/view_cart']");
    private final By logoutLink = By.cssSelector("a[href='/logout']");
    private final By deleteAccountLink = By.cssSelector("a[href='/delete_account']");
    private final By loggedInAsUsername = By.xpath("//a[contains(normalize-space(), 'Logged in as')]/b");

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
}
