package com.pabaka.tests.unit;

import com.pabaka.framework.config.ConfigReader;
import com.pabaka.framework.retry.NoRetry;
import com.pabaka.framework.retry.RetryAnalyzer;
import com.pabaka.framework.retry.RetryTransformer;
import com.pabaka.tests.unit.fixtures.RetryFixtures;
import io.qameta.allure.testng.AllureTestNg;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.TestListenerAdapter;
import org.testng.TestNG;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Browser-free checks for the retry mechanism.
 * <p>
 * The first group pins down the {@link RetryAnalyzer} policy directly. The second runs the fixture
 * classes in {@link RetryFixtures} through a nested, programmatic TestNG run with {@link RetryTransformer}
 * registered, proving the wiring end to end: what gets retried, how often, and how it is reported.
 */
@NoRetry("deterministic unit tests: a failure here is always a real bug")
public class RetryAnalyzerTest {

    @BeforeMethod(alwaysRun = true)
    public void resetFixtureCounters() {
        RetryFixtures.resetCounters();
    }

    // ---------- RetryAnalyzer policy ----------

    @Test(groups = {"unit"}, description = "A failure is retried exactly retry.max.count times, then reported")
    public void retriesUpToTheLimitThenStops() {
        RetryAnalyzer analyzer = new RetryAnalyzer(2);
        AssertionError failure = new AssertionError("boom");

        Assert.assertTrue(analyzer.shouldRetry(failure), "1st failure should be retried");
        Assert.assertTrue(analyzer.shouldRetry(failure), "2nd failure should be retried");
        Assert.assertFalse(analyzer.shouldRetry(failure), "3rd failure should be final");
        Assert.assertFalse(analyzer.shouldRetry(failure), "Budget must stay used up");
        Assert.assertEquals(analyzer.getRetriesUsed(), 2, "Retries used must never exceed the limit");
    }

    @Test(groups = {"unit"}, description = "retry.max.count=0 turns retries off")
    public void zeroBudgetDisablesRetries() {
        RetryAnalyzer analyzer = new RetryAnalyzer(0);

        Assert.assertFalse(analyzer.shouldRetry(new AssertionError("boom")));
        Assert.assertEquals(analyzer.getRetriesUsed(), 0);
    }

    @Test(groups = {"unit"}, description = "Skips and missing failures are never retried and use no budget")
    public void skipsAreNotRetried() {
        RetryAnalyzer analyzer = new RetryAnalyzer(1);

        Assert.assertFalse(analyzer.shouldRetry(new SkipException("credentials not supplied")));
        Assert.assertFalse(analyzer.shouldRetry(null));
        Assert.assertEquals(analyzer.getRetriesUsed(), 0, "A skip must not use up the retry budget");
        Assert.assertTrue(analyzer.shouldRetry(new AssertionError("boom")), "A real failure can still be retried");
    }

    @Test(groups = {"unit"}, description = "A negative retry budget is rejected with the config key in the message",
            expectedExceptions = IllegalArgumentException.class,
            expectedExceptionsMessageRegExp = ".*retry\\.max\\.count.*")
    public void negativeBudgetIsRejected() {
        new RetryAnalyzer(-1);
    }

    @Test(groups = {"unit"}, description = "The analyzer TestNG creates reads its budget from config")
    public void defaultBudgetComesFromConfig() {
        int configured = ConfigReader.getInt(RetryAnalyzer.MAX_RETRIES_KEY);

        Assert.assertEquals(new RetryAnalyzer().getMaxRetries(), configured);
    }

    // ---------- RetryTransformer wiring (nested TestNG run) ----------

    @Test(groups = {"unit"}, description = "A test that fails once passes on retry, and the retried attempt stays visible")
    public void flakyTestPassesOnRetryAndIsReportedAsRetried() {
        requireRetriesEnabled();

        TestListenerAdapter results = runWithRetryTransformer(RetryFixtures.FlakyOnceTest.class);

        Assert.assertEquals(RetryFixtures.flakyAttempts(), 2, "Flaky test should run twice");
        Assert.assertEquals(results.getPassedTests().size(), 1, "Final attempt should pass");
        Assert.assertTrue(results.getFailedTests().isEmpty(), "Nothing should be reported as failed");
        assertAllRetried(results.getSkippedTests(), 1);
    }

    @Test(groups = {"unit"}, description = "A test that always fails is retried retry.max.count times, then fails")
    public void persistentFailureStillFailsAfterRetries() {
        int maxRetries = RetryAnalyzer.configuredMaxRetries();

        TestListenerAdapter results = runWithRetryTransformer(RetryFixtures.AlwaysFailingTest.class);

        Assert.assertEquals(RetryFixtures.alwaysFailingAttempts(), maxRetries + 1,
                "Test should run once plus one time per allowed retry");
        Assert.assertEquals(results.getFailedTests().size(), 1, "A real bug must still fail the run");
        Assert.assertTrue(results.getPassedTests().isEmpty());
        assertAllRetried(results.getSkippedTests(), maxRetries);
    }

    @Test(groups = {"unit"}, description = "@NoRetry tests fail on the first attempt without being retried")
    public void noRetryTestIsNotRetried() {
        requireRetriesEnabled();

        TestListenerAdapter results = runWithRetryTransformer(RetryFixtures.NoRetryTest.class);

        Assert.assertEquals(RetryFixtures.noRetryAttempts(), 1, "@NoRetry test should run exactly once");
        Assert.assertEquals(results.getFailedTests().size(), 1);
        Assert.assertTrue(results.getSkippedTests().isEmpty(), "No retried attempts expected");
    }

    private static TestListenerAdapter runWithRetryTransformer(Class<?> testClass) {
        TestListenerAdapter results = new TestListenerAdapter();
        TestNG testng = new TestNG(false); // no default reporters: this run is only for assertions
        testng.setVerbose(0);
        // The Allure adapter registers itself through ServiceLoader; keep the deliberately failing
        // fixture tests of this nested run out of the real Allure report.
        testng.setListenersToSkipFromBeingWiredInViaServiceLoaders(AllureTestNg.class.getName());
        testng.setTestClasses(new Class<?>[] {testClass});
        testng.addListener(new RetryTransformer());
        testng.addListener(results);
        testng.run();
        return results;
    }

    private static void assertAllRetried(List<ITestResult> skipped, int expectedCount) {
        Assert.assertEquals(skipped.size(), expectedCount, "Each retried attempt is reported as skipped");
        for (ITestResult attempt : skipped) {
            Assert.assertTrue(attempt.wasRetried(), "Skipped attempt should be flagged as retried: " + attempt.getName());
        }
    }

    /** The wiring tests that need at least one retry are skipped when a run turns retries off (-Dretry.max.count=0). */
    private static void requireRetriesEnabled() {
        if (RetryAnalyzer.configuredMaxRetries() == 0) {
            throw new SkipException("Retries are disabled (" + RetryAnalyzer.MAX_RETRIES_KEY + "=0)");
        }
    }
}
