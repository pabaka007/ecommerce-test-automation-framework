package com.pabaka.framework.pages;

import org.openqa.selenium.By;

public class HomePage extends BasePage {

    private final By logo = By.cssSelector("div.logo img");
    private final By signupLoginLink = By.cssSelector("a[href='/login']");
    private final By productsLink = By.cssSelector("a[href='/products']");
    private final By cartLink = By.cssSelector("ul.navbar-nav a[href='/view_cart']");

    public boolean isLoaded() {
        return isDisplayed(logo);
    }

    public void goToSignupLogin() {
        click(signupLoginLink);
    }

    public void goToProducts() {
        click(productsLink);
    }

    public void goToCart() {
        click(cartLink);
    }
}
