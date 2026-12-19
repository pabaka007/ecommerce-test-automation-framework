package com.pabaka.tests.unit;

import com.pabaka.framework.listeners.ParallelSuiteConfigurer;
import com.pabaka.framework.retry.NoRetry;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.xml.XmlSuite;
import org.testng.xml.XmlSuite.ParallelMode;

import java.util.List;

/**
 * Browser-free checks that {@code -Dparallel.mode} / {@code -Dthread.count} override the suite XML
 * exactly as documented, and that bad values stop the run with a clear message instead of
 * silently changing how the suite runs.
 */
@NoRetry("deterministic unit tests: a failure here is always a real bug")
public class ParallelSuiteConfigurerTest {

    @Test(groups = {"unit"}, description = "Without overrides the suite keeps the parallel settings from its XML")
    public void noOverridesKeepSuiteXmlSettings() {
        XmlSuite suite = suite("regression", ParallelMode.METHODS, 4);

        new ParallelSuiteConfigurer(null, "  ").apply(suite);

        Assert.assertEquals(suite.getParallel(), ParallelMode.METHODS);
        Assert.assertEquals(suite.getThreadCount(), 4);
    }

    @Test(groups = {"unit"}, description = "Overrides are applied to every suite in the run")
    public void overridesApplyToEverySuite() {
        XmlSuite regression = suite("regression", ParallelMode.METHODS, 4);
        XmlSuite crossBrowser = suite("cross-browser", ParallelMode.TESTS, 3);

        new ParallelSuiteConfigurer("classes", "8").alter(List.of(regression, crossBrowser));

        for (XmlSuite suite : List.of(regression, crossBrowser)) {
            Assert.assertEquals(suite.getParallel(), ParallelMode.CLASSES, suite.getName());
            Assert.assertEquals(suite.getThreadCount(), 8, suite.getName());
        }
    }

    @Test(groups = {"unit"}, description = "parallel.mode=none runs the suite serially, whatever the XML says")
    public void noneTurnsParallelExecutionOff() {
        XmlSuite suite = suite("regression", ParallelMode.METHODS, 4);

        new ParallelSuiteConfigurer("none", null).apply(suite);

        Assert.assertEquals(suite.getParallel(), ParallelMode.NONE);
        Assert.assertEquals(suite.getThreadCount(), 4, "Thread count was not overridden and must be kept");
    }

    @Test(groups = {"unit"}, description = "Mode names are case-insensitive and surrounding spaces are ignored")
    public void modeIsCaseInsensitive() {
        XmlSuite suite = suite("regression", ParallelMode.NONE, 1);

        new ParallelSuiteConfigurer(" Methods ", " 2 ").apply(suite);

        Assert.assertEquals(suite.getParallel(), ParallelMode.METHODS);
        Assert.assertEquals(suite.getThreadCount(), 2);
    }

    @DataProvider(name = "invalidModes")
    public static Object[][] invalidModes() {
        return new Object[][]{{"method"}, {"parallel"}, {"4"}};
    }

    @Test(groups = {"unit"}, dataProvider = "invalidModes",
            description = "An unknown parallel mode fails fast, naming the key and the bad value")
    public void unknownModeIsRejected(String mode) {
        IllegalArgumentException error = Assert.expectThrows(IllegalArgumentException.class,
                () -> new ParallelSuiteConfigurer(mode, null));

        Assert.assertTrue(error.getMessage().contains(ParallelSuiteConfigurer.PARALLEL_MODE_KEY), error.getMessage());
        Assert.assertTrue(error.getMessage().contains("'" + mode + "'"), error.getMessage());
        Assert.assertTrue(error.getMessage().contains("methods"), "Message should list the valid modes: " + error.getMessage());
    }

    @DataProvider(name = "invalidThreadCounts")
    public static Object[][] invalidThreadCounts() {
        return new Object[][]{{"0"}, {"-2"}, {"four"}, {"2.5"}};
    }

    @Test(groups = {"unit"}, dataProvider = "invalidThreadCounts",
            description = "A thread count that is not a positive whole number fails fast, naming the key")
    public void invalidThreadCountIsRejected(String threadCount) {
        IllegalArgumentException error = Assert.expectThrows(IllegalArgumentException.class,
                () -> new ParallelSuiteConfigurer(null, threadCount));

        Assert.assertTrue(error.getMessage().contains(ParallelSuiteConfigurer.THREAD_COUNT_KEY), error.getMessage());
    }

    private static XmlSuite suite(String name, ParallelMode parallel, int threadCount) {
        XmlSuite suite = new XmlSuite();
        suite.setName(name);
        suite.setParallel(parallel);
        suite.setThreadCount(threadCount);
        return suite;
    }
}
