package com.pabaka.framework.listeners;

import com.pabaka.framework.reporting.AllureAttachments;
import com.pabaka.framework.utils.ScreenshotUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.Reporter;
import org.testng.SkipException;

/**
 * Logs the test lifecycle and collects evidence whenever a test fails: a screenshot (saved to
 * {@code screenshots/}, linked in the TestNG report and attached to the Allure report) plus the page URL
 * and HTML source as Allure attachments.
 * Attempts that {@code RetryAnalyzer} re-runs are logged as RETRIED instead of SKIP, and counted
 * separately in the summary, so flaky tests are easy to spot in the log.
 * <p>
 * The screenshot is taken in {@link #afterInvocation}, which TestNG calls right after the
 * test method and <b>before</b> any {@code @AfterMethod}. That matters because
 * {@code BaseTest.tearDown()} quits the browser in {@code @AfterMethod}; capturing in
 * {@code onTestFailure} instead could run after the driver is already gone. It is also the last point
 * where the Allure test case is still open: Allure's own listener closes it in {@code onTestFailure}.
 * <p>
 * Registered in the suite XML files under {@code <listeners>}.
 */
public class TestListener implements ITestListener, IInvokedMethodListener {

    private static final Logger LOG = LogManager.getLogger(TestListener.class);

    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult result) {
        if (method.isTestMethod() && isFailure(result)) {
            String name = result.getTestClass().getRealClass().getSimpleName() + "_" + result.getName();
            ScreenshotUtil.capture(name).ifPresent(path -> {
                result.setAttribute("screenshot", path.toAbsolutePath().toString());
                Reporter.log("Screenshot: <a href='" + path.toUri() + "'>" + path.getFileName() + "</a>");
                AllureAttachments.screenshot("Screenshot on failure", path);
            });
            AllureAttachments.currentPage();
        }
    }

    private static boolean isFailure(ITestResult result) {
        Throwable error = result.getThrowable();
        return result.getStatus() == ITestResult.FAILURE
                || (error != null && !(error instanceof SkipException) && result.getStatus() != ITestResult.SUCCESS);
    }

    @Override
    public void onStart(ITestContext context) {
        LOG.info("===== Starting <test> '{}' =====", context.getName());
    }

    @Override
    public void onTestStart(ITestResult result) {
        LOG.info("START  {}", fullName(result));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        LOG.info("PASS   {} ({} ms)", fullName(result), duration(result));
    }

    @Override
    public void onTestFailure(ITestResult result) {
        LOG.error("FAIL   {} ({} ms): {}", fullName(result), duration(result), result.getThrowable());
        Object screenshot = result.getAttribute("screenshot");
        if (screenshot != null) {
            LOG.error("       screenshot: {}", screenshot);
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        if (result.wasRetried()) {
            // A failed attempt that RetryAnalyzer is about to run again; TestNG reports it as skipped.
            LOG.warn("RETRIED {} ({} ms): attempt failed with {}", fullName(result), duration(result),
                    result.getThrowable());
            return;
        }
        LOG.warn("SKIP   {}: {}", fullName(result),
                result.getThrowable() != null ? result.getThrowable().getMessage() : "no reason given");
    }

    @Override
    public void onFinish(ITestContext context) {
        long retried = context.getSkippedTests().getAllResults().stream()
                .filter(ITestResult::wasRetried)
                .count();
        LOG.info("===== Finished <test> '{}': {} passed, {} failed, {} skipped, {} retried =====",
                context.getName(),
                context.getPassedTests().size(),
                context.getFailedTests().size(),
                context.getSkippedTests().size() - retried,
                retried);
    }

    private static String fullName(ITestResult result) {
        return result.getTestClass().getRealClass().getSimpleName() + "." + result.getName();
    }

    private static long duration(ITestResult result) {
        return result.getEndMillis() - result.getStartMillis();
    }
}
