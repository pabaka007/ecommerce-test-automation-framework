package com.pabaka.tests.unit.fixtures;

import com.pabaka.framework.retry.NoRetry;
import org.testng.annotations.Test;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tiny test classes that {@code RetryAnalyzerTest} runs in a nested, programmatic TestNG run to
 * check the retry wiring end to end.
 * <p>
 * They live in a sub-package that no suite XML scans ({@code <package name="com.pabaka.tests.unit"/>}
 * does not include sub-packages), so their deliberate failures never show up in a real run.
 * Each class counts how many times its test ran; call {@link #resetCounters()} before each nested run.
 */
public final class RetryFixtures {

    private static final AtomicInteger FLAKY_ATTEMPTS = new AtomicInteger();
    private static final AtomicInteger ALWAYS_FAILING_ATTEMPTS = new AtomicInteger();
    private static final AtomicInteger NO_RETRY_ATTEMPTS = new AtomicInteger();

    private RetryFixtures() {
    }

    public static void resetCounters() {
        FLAKY_ATTEMPTS.set(0);
        ALWAYS_FAILING_ATTEMPTS.set(0);
        NO_RETRY_ATTEMPTS.set(0);
    }

    public static int flakyAttempts() {
        return FLAKY_ATTEMPTS.get();
    }

    public static int alwaysFailingAttempts() {
        return ALWAYS_FAILING_ATTEMPTS.get();
    }

    public static int noRetryAttempts() {
        return NO_RETRY_ATTEMPTS.get();
    }

    /** Fails on its first attempt only, like a test hit by a one-off timeout. */
    public static class FlakyOnceTest {
        @Test
        public void failsOnceThenPasses() {
            if (FLAKY_ATTEMPTS.incrementAndGet() == 1) {
                throw new AssertionError("Simulated transient failure");
            }
        }
    }

    /** Fails on every attempt, like a real bug. */
    public static class AlwaysFailingTest {
        @Test
        public void alwaysFails() {
            ALWAYS_FAILING_ATTEMPTS.incrementAndGet();
            throw new AssertionError("Simulated real defect");
        }
    }

    /** Fails on every attempt but has opted out of retries. */
    @NoRetry("fixture: proves the opt-out works")
    public static class NoRetryTest {
        @Test
        public void failsWithoutRetry() {
            NO_RETRY_ATTEMPTS.incrementAndGet();
            throw new AssertionError("Simulated failure in a test that must not be retried");
        }
    }
}
