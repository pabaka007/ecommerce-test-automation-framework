package com.pabaka.framework.listeners;

import com.pabaka.framework.reporting.AllureEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.ISuite;
import org.testng.ISuiteListener;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Writes the run's settings into the Allure results when a suite starts, so the report's Environment
 * widget shows where and how the tests ran (see {@link AllureEnvironment}).
 * <p>
 * Reporting must never stop the tests: if the file cannot be written, the problem is logged and the
 * suite runs anyway. Registered in the suite XML files under {@code <listeners>}.
 */
public class AllureEnvironmentListener implements ISuiteListener {

    private static final Logger LOG = LogManager.getLogger(AllureEnvironmentListener.class);

    @Override
    public void onStart(ISuite suite) {
        try {
            Path file = AllureEnvironment.write(AllureEnvironment.resultsDirectory(), AllureEnvironment.fromConfig());
            LOG.info("Allure environment for suite '{}' written to {}", suite.getName(), file.toAbsolutePath());
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not write Allure environment info for suite '{}': {}", suite.getName(), e.getMessage());
        }
    }
}
