package com.pabaka.tests.ui;

import com.pabaka.framework.models.TestCaseEntry;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.TestCasesPage;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * UI tests for the site's "Test Cases" page (scenario 7 of the site's own catalogue): it is reachable from the
 * header and from the hero carousel, it lists every scenario numbered 1..N, and each scenario's accordion panel
 * opens to show its steps and closes again.
 */
public class TestCasesPageTest extends BaseTest {

    /** The site documented 26 scenarios when this test was written; more may be added, none removed. */
    private static final int DOCUMENTED_CASES = 26;

    @Test(groups = {"smoke"},
            description = "The header link opens the Test Cases page, which lists every scenario numbered 1..N")
    public void headerLinkShouldListAllNumberedTestCases() {
        TestCasesPage page = new HomePage().goToTestCases();

        Assert.assertTrue(page.getHeading().equalsIgnoreCase("Test Cases"), "Unexpected heading: " + page.getHeading());
        List<TestCaseEntry> cases = page.getTestCases();
        Assert.assertTrue(cases.size() >= DOCUMENTED_CASES,
                "Expected at least " + DOCUMENTED_CASES + " test cases, found " + cases.size() + ": " + cases);

        List<Integer> numbers = cases.stream().map(TestCaseEntry::number).toList();
        List<Integer> expected = IntStream.rangeClosed(1, cases.size()).boxed().toList();
        Assert.assertEquals(numbers, expected, "Test cases should be numbered 1..N in order, without gaps or repeats");

        List<String> titles = cases.stream().map(c -> c.title().toLowerCase(Locale.ROOT)).toList();
        Assert.assertEquals(new HashSet<>(titles).size(), titles.size(), "Every test case should have its own title");
        Assert.assertEquals(titles.get(0), "register user", "The catalogue should start with user registration");
    }

    @Test(groups = {"regression"},
            description = "The Test Cases button on the hero carousel opens the same Test Cases page")
    public void heroButtonShouldOpenTestCasesPage() {
        TestCasesPage page = new HomePage().goToTestCasesFromHero();

        Assert.assertTrue(page.isLoaded(), "The Test Cases page should be open");
        Assert.assertFalse(page.getTestCases().isEmpty(), "The Test Cases page should list scenarios");
    }

    @Test(groups = {"regression"},
            description = "A test case opens to reveal its steps and closes again to hide them")
    public void testCaseShouldExpandToShowStepsAndCollapseAgain() {
        TestCasesPage page = new HomePage().goToTestCases();
        Assert.assertTrue(page.isCollapsed(1), "Test case 1 should start collapsed");

        List<String> steps = page.expand(1);

        Assert.assertTrue(page.isExpanded(1), "Test case 1 should be open after clicking its heading");
        Assert.assertFalse(steps.isEmpty(), "An open test case should list its steps");
        Assert.assertTrue(steps.get(0).toLowerCase(Locale.ROOT).contains("launch browser"),
                "Every scenario starts by launching the browser, but step 1 was: " + steps.get(0));

        page.collapse(1);

        Assert.assertTrue(page.isCollapsed(1), "Test case 1 should be closed after clicking its heading again");
    }
}
