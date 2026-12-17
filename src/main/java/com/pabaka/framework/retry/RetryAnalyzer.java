package com.pabaka.framework.retry;

import com.pabaka.framework.config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;
import org.testng.SkipException;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Re-runs a failed test up to {@code retry.max.count} times (from config, overridable with
 * {@code -Dretry.max.count=N}; {@code 0} turns retries off).
 * <p>
 * Retries are a safety net for transient problems (a slow page, a network blip on the shared
 * demo site), not a way to hide bugs, so the budget is small and every retry is logged as a
 * warning. TestNG reports each failed-then-retried attempt as SKIPPED with
 * {@link ITestResult#wasRetried()} set, which keeps flaky tests visible in the report even when
 * the final attempt passes.
 * <p>
 * TestNG creates one analyzer per test method (and per data-provider row), so the counter is
 * per test. It is an {@link AtomicInteger} so the analyzer stays correct under parallel runs.
 * <p>
 * Applied to every test automatically by {@link RetryTransformer}; it can also be set on a
 * single test with {@code @Test(retryAnalyzer = RetryAnalyzer.class)}.
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    public static final String MAX_RETRIES_KEY = "retry.max.count";

    private static final Logger LOG = LogManager.getLogger(RetryAnalyzer.class);

    private final int maxRetries;
    private final AtomicInteger retriesUsed = new AtomicInteger();

    /** Used by TestNG: reads the retry budget from config (default 0 if the key is absent). */
    public RetryAnalyzer() {
        this(configuredMaxRetries());
    }

    public RetryAnalyzer(int maxRetries) {
        if (maxRetries < 0) {
            throw new IllegalArgumentException(MAX_RETRIES_KEY + " must be >= 0 but was " + maxRetries);
        }
        this.maxRetries = maxRetries;
    }

    /** Reads {@code retry.max.count}, failing fast with the key name if it is not a number. */
    public static int configuredMaxRetries() {
        String value = ConfigReader.getOptional(MAX_RETRIES_KEY).orElse("0");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(MAX_RETRIES_KEY + " must be a whole number but was '" + value + "'", e);
        }
    }

    @Override
    public boolean retry(ITestResult result) {
        Throwable failure = result.getThrowable();
        if (!shouldRetry(failure)) {
            return false;
        }
        LOG.warn("RETRY  {}.{} - attempt {} of {} failed, running it again: {}",
                result.getTestClass().getRealClass().getSimpleName(),
                result.getName(),
                retriesUsed.get(),
                maxRetries + 1,
                failure);
        return true;
    }

    /**
     * Decides whether a failure should be retried, and if so uses up one retry.
     * Kept separate from {@link #retry(ITestResult)} so the policy can be unit tested without TestNG internals.
     *
     * @param failure the exception the test failed with
     * @return {@code true} if the test should run again
     */
    public boolean shouldRetry(Throwable failure) {
        if (failure == null || failure instanceof SkipException) {
            // Nothing to retry: a deliberate skip is not a failure and would just be skipped again.
            return false;
        }
        // Increment only while budget remains, so the counter never goes past maxRetries.
        return retriesUsed.getAndUpdate(used -> used < maxRetries ? used + 1 : used) < maxRetries;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public int getRetriesUsed() {
        return retriesUsed.get();
    }
}
