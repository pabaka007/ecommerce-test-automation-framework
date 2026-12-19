package com.pabaka.tests.unit;

import com.pabaka.framework.driver.DriverManager;
import com.pabaka.framework.retry.NoRetry;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Proves the guarantee parallel runs depend on: {@link DriverManager} gives every thread its own
 * browser, and quitting one never touches another thread's session.
 * <p>
 * No real browser is started: each "driver" is a JDK dynamic proxy that only counts
 * {@code quit()} calls, so the test runs in milliseconds and needs nothing installed.
 * Every check runs on worker threads it creates itself, so it never leaves a driver
 * behind on a TestNG thread.
 */
@NoRetry("deterministic unit tests: a failure here is always a real bug")
public class DriverManagerTest {

    private static final int THREADS = 6;
    private static final long TIMEOUT_SECONDS = 10;

    @Test(groups = {"unit"}, description = "Threads that hold drivers at the same time each see only their own")
    public void eachThreadSeesOnlyItsOwnDriver() throws Exception {
        CyclicBarrier allDriversSet = new CyclicBarrier(THREADS);
        List<FakeDriver> drivers = new ArrayList<>();
        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            FakeDriver driver = new FakeDriver("driver-" + i, false);
            drivers.add(driver);
            tasks.add(() -> {
                DriverManager.setDriver(driver.proxy());
                // Wait until every thread holds a driver, so all sessions are alive at the same time.
                allDriversSet.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
                Assert.assertSame(DriverManager.getDriver(), driver.proxy(),
                        Thread.currentThread().getName() + " got another thread's driver");
                DriverManager.quitDriver();
                Assert.assertFalse(DriverManager.hasDriver(), "quitDriver() must clear this thread's slot");
                return null;
            });
        }

        runConcurrently(tasks);

        for (FakeDriver driver : drivers) {
            Assert.assertEquals(driver.quitCalls(), 1, driver + " must be quit exactly once, by its own thread");
        }
    }

    @Test(groups = {"unit"}, description = "A thread without a browser fails with a clear message instead of an NPE")
    public void getDriverWithoutBrowserFailsClearly() throws Exception {
        Callable<Void> onThreadWithoutDriver = () -> {
            Assert.assertFalse(DriverManager.hasDriver());
            IllegalStateException error = Assert.expectThrows(IllegalStateException.class, DriverManager::getDriver);
            Assert.assertTrue(error.getMessage().contains(Thread.currentThread().getName()), error.getMessage());
            return null;
        };

        runConcurrently(List.of(onThreadWithoutDriver));
    }

    @Test(groups = {"unit"},
            description = "A browser that crashes on quit is still removed, so a pooled thread never reuses a dead session")
    public void quitFailureStillClearsTheSlot() throws Exception {
        FakeDriver crashed = new FakeDriver("crashed-driver", true);

        Callable<Void> quitCrashedBrowser = () -> {
            DriverManager.setDriver(crashed.proxy());
            Assert.expectThrows(WebDriverException.class, DriverManager::quitDriver);
            Assert.assertFalse(DriverManager.hasDriver(), "A failed quit() must not leave the dead driver behind");
            DriverManager.quitDriver(); // second call is a harmless no-op
            return null;
        };

        runConcurrently(List.of(quitCrashedBrowser));

        Assert.assertEquals(crashed.quitCalls(), 1);
    }

    /**
     * Runs each task on its own fresh thread and rethrows the first assertion failure as-is,
     * so a broken check reads like a normal test failure rather than an ExecutionException.
     */
    private static void runConcurrently(List<Callable<Void>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (Callable<Void> task : tasks) {
                futures.add(pool.submit(task));
            }
            for (Future<Void> future : futures) {
                try {
                    future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof Error error) {
                        throw error;
                    }
                    throw e;
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * A stand-in WebDriver that supports only {@code quit()} (plus the Object methods) and records
     * how often it was called. Any other call means the code under test did something unexpected.
     */
    private static final class FakeDriver implements InvocationHandler {

        private final String name;
        private final boolean crashOnQuit;
        private final AtomicInteger quitCalls = new AtomicInteger();
        private final WebDriver proxy;

        FakeDriver(String name, boolean crashOnQuit) {
            this.name = name;
            this.crashOnQuit = crashOnQuit;
            this.proxy = (WebDriver) Proxy.newProxyInstance(
                    WebDriver.class.getClassLoader(), new Class<?>[]{WebDriver.class}, this);
        }

        WebDriver proxy() {
            return proxy;
        }

        int quitCalls() {
            return quitCalls.get();
        }

        @Override
        public Object invoke(Object self, Method method, Object[] args) {
            return switch (method.getName()) {
                case "quit" -> {
                    quitCalls.incrementAndGet();
                    if (crashOnQuit) {
                        throw new WebDriverException("Session already gone (simulated browser crash)");
                    }
                    yield null;
                }
                case "toString" -> name;
                case "hashCode" -> System.identityHashCode(self);
                case "equals" -> self == args[0];
                default -> throw new UnsupportedOperationException(name + " does not support " + method.getName());
            };
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
