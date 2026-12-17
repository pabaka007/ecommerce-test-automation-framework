package com.pabaka.framework.retry;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.IAnnotationTransformer;
import org.testng.IRetryAnalyzer;
import org.testng.annotations.ITestAnnotation;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Attaches {@link RetryAnalyzer} to every {@code @Test} method while TestNG reads the annotations,
 * so no test has to remember {@code retryAnalyzer = ...}.
 * <p>
 * It leaves alone tests that are marked {@link NoRetry} (on the method or its class) and tests
 * that already declare their own retry analyzer.
 * <p>
 * An annotation transformer has to be known before TestNG builds the test methods, so register it
 * under {@code <listeners>} in the suite XML (or with {@code TestNG#addListener}), not with
 * {@code @Listeners} on a test class.
 */
public class RetryTransformer implements IAnnotationTransformer {

    private static final Logger LOG = LogManager.getLogger(RetryTransformer.class);

    /** TestNG's placeholder for "no retry analyzer"; it lives in an internal package, so it is matched by name. */
    private static final String TESTNG_DISABLED_ANALYZER = "DisabledRetryAnalyzer";

    @Override
    @SuppressWarnings("rawtypes") // raw types match TestNG's own signature for this method
    public void transform(ITestAnnotation annotation, Class testClass, Constructor testConstructor, Method testMethod) {
        if (testMethod == null) {
            // Class-level @Test: TestNG calls transform again for each public method, which is where we act.
            return;
        }
        String testName = testMethod.getDeclaringClass().getSimpleName() + "." + testMethod.getName();
        if (isOptedOut(testMethod)) {
            LOG.debug("Retries disabled by @NoRetry for {}", testName);
            return;
        }
        if (hasOwnRetryAnalyzer(annotation)) {
            LOG.debug("{} declares its own retry analyzer; leaving it unchanged", testName);
            return;
        }
        annotation.setRetryAnalyzer(RetryAnalyzer.class);
    }

    private static boolean isOptedOut(Method testMethod) {
        return testMethod.isAnnotationPresent(NoRetry.class)
                || testMethod.getDeclaringClass().isAnnotationPresent(NoRetry.class);
    }

    private static boolean hasOwnRetryAnalyzer(ITestAnnotation annotation) {
        Class<? extends IRetryAnalyzer> current = annotation.getRetryAnalyzerClass();
        return current != null
                && current != RetryAnalyzer.class
                && !TESTNG_DISABLED_ANALYZER.equals(current.getSimpleName());
    }
}
