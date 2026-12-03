package com.pabaka.tests.ui;

import com.pabaka.framework.pages.HomePage;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

public class HomePageTest extends BaseTest {

    @Test(groups = {"smoke"}, description = "Home page loads with logo and correct title")
    public void homePageShouldLoad() {
        HomePage home = new HomePage();

        Assert.assertTrue(home.isLoaded(), "Home page logo should be visible");
        Assert.assertEquals(home.getTitle(), "Automation Exercise", "Unexpected page title");
    }
}
