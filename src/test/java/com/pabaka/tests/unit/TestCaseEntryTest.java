package com.pabaka.tests.unit;

import com.pabaka.framework.models.TestCaseEntry;
import com.pabaka.framework.retry.NoRetry;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.Optional;

/**
 * Browser-free checks for reading the Test Cases page's accordion headings into {@link TestCaseEntry}.
 * The UI test asserts on numbering and titles, so these pin down exactly which heading text counts.
 */
@NoRetry("deterministic unit tests: a failure here is always a real bug")
public class TestCaseEntryTest {

    @DataProvider(name = "headings")
    public Object[][] headings() {
        return new Object[][]{
                {"Test Case 1: Register User", 1, "Register User"},
                {"TEST CASE 26: Verify Scroll Up without 'Arrow' button", 26, "Verify Scroll Up without 'Arrow' button"},
                {"  Test  Case 7 :   Verify Test Cases Page  ", 7, "Verify Test Cases Page"},
                {"Test Case 12: Add Products in Cart: two items", 12, "Add Products in Cart: two items"},
        };
    }

    @Test(groups = {"unit"}, dataProvider = "headings",
            description = "Number and title are read from a heading, whatever its case and spacing")
    public void headingIsParsed(String heading, int number, String title) {
        Assert.assertEquals(TestCaseEntry.parse(heading), Optional.of(new TestCaseEntry(number, title)), heading);
    }

    @DataProvider(name = "notHeadings")
    public Object[][] notHeadings() {
        return new Object[][]{
                {null},
                {""},
                {"Below is the list of test Cases for you to practice the Automation"},
                {"Test Case: Register User"},
                {"Test Case 3 Register User"},
                {"Test Case 4:"},
                {"Test Case 5:    "},
                {"Test Case 0: Nothing"},
                {"Test Case 99999999999: Too big"},
                {"API 1: Get All Products List"},
        };
    }

    @Test(groups = {"unit"}, dataProvider = "notHeadings",
            description = "Text that is not a usable test case heading is skipped instead of failing")
    public void nonHeadingIsSkipped(String text) {
        Assert.assertEquals(TestCaseEntry.parse(text), Optional.empty(), String.valueOf(text));
    }

    @Test(groups = {"unit"}, description = "heading() writes the entry back in the site's format")
    public void headingRoundTrips() {
        TestCaseEntry entry = new TestCaseEntry(9, "Search Product");
        Assert.assertEquals(entry.heading(), "Test Case 9: Search Product");
        Assert.assertEquals(TestCaseEntry.parse(entry.heading()), Optional.of(entry));
    }

    @Test(groups = {"unit"}, expectedExceptions = IllegalArgumentException.class,
            description = "An entry cannot be built with a number below 1")
    public void numberMustBePositive() {
        new TestCaseEntry(0, "Register User");
    }

    @Test(groups = {"unit"}, expectedExceptions = IllegalArgumentException.class,
            description = "An entry cannot be built with a blank title")
    public void titleMustNotBeBlank() {
        new TestCaseEntry(1, "  ");
    }
}
