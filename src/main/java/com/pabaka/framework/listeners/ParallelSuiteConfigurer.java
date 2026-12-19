package com.pabaka.framework.listeners;

import com.pabaka.framework.config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.IAlterSuiteListener;
import org.testng.xml.XmlSuite;
import org.testng.xml.XmlSuite.ParallelMode;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Lets a run change how the suite is parallelised without editing the suite XML.
 * <p>
 * The suite files hold the defaults ({@code parallel="methods" thread-count="4"} for regression);
 * {@code -Dparallel.mode=none} or {@code -Dthread.count=1} runs everything serially while hunting a
 * suspected race, and CI can raise the thread count to match the runner's cores. Both keys go
 * through {@link ConfigReader}, so they can also be set per environment in the properties file.
 * Blank or absent keys leave the XML values untouched.
 * <p>
 * Implemented as an {@link IAlterSuiteListener}: TestNG calls it after parsing the suite XML and
 * before anything runs, which is the only point where the parallel settings can still change.
 * TestNG only picks up this kind of listener from the suite XML {@code <listeners>} section (not
 * from {@code @Listeners}), so it is registered there. Settings on an individual {@code <test>},
 * such as the unit tests pinned to {@code parallel="none"}, take precedence and are left alone.
 * <p>
 * Invalid values fail the run before the first test starts, naming the key, rather than silently
 * falling back to a serial run.
 */
public class ParallelSuiteConfigurer implements IAlterSuiteListener {

    public static final String PARALLEL_MODE_KEY = "parallel.mode";
    public static final String THREAD_COUNT_KEY = "thread.count";

    private static final Logger LOG = LogManager.getLogger(ParallelSuiteConfigurer.class);

    /** Null means "keep what the suite XML says". */
    private final ParallelMode parallelMode;
    private final Integer threadCount;

    /** Used by TestNG: reads the overrides from -D system properties / config. */
    public ParallelSuiteConfigurer() {
        this(ConfigReader.getOptional(PARALLEL_MODE_KEY).orElse(null),
                ConfigReader.getOptional(THREAD_COUNT_KEY).orElse(null));
    }

    /**
     * @param parallelMode e.g. "methods", "classes", "tests" or "none" (case-insensitive); null or blank = no override
     * @param threadCount  a whole number of at least 1; null or blank = no override
     */
    public ParallelSuiteConfigurer(String parallelMode, String threadCount) {
        this.parallelMode = isBlank(parallelMode) ? null : parseMode(parallelMode);
        this.threadCount = isBlank(threadCount) ? null : parseThreadCount(threadCount);
    }

    @Override
    public void alter(List<XmlSuite> suites) {
        suites.forEach(this::apply);
    }

    /**
     * Applies the overrides to one suite and logs the settings it will actually run with.
     */
    public void apply(XmlSuite suite) {
        if (parallelMode != null) {
            suite.setParallel(parallelMode);
        }
        if (threadCount != null) {
            suite.setThreadCount(threadCount);
        }
        boolean overridden = parallelMode != null || threadCount != null;
        LOG.info("Suite '{}' runs with parallel={} thread-count={} ({})",
                suite.getName(),
                suite.getParallel().name().toLowerCase(Locale.ROOT),
                suite.getThreadCount(),
                overridden ? "overridden by " + PARALLEL_MODE_KEY + " / " + THREAD_COUNT_KEY : "from suite XML");
    }

    static ParallelMode parseMode(String value) {
        String wanted = value.trim();
        return Arrays.stream(ParallelMode.values())
                .filter(mode -> mode.name().equalsIgnoreCase(wanted))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(PARALLEL_MODE_KEY + " must be one of "
                        + validModes() + " but was '" + value + "'"));
    }

    static int parseThreadCount(String value) {
        int count;
        try {
            count = Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(THREAD_COUNT_KEY + " must be a whole number but was '" + value + "'", e);
        }
        if (count < 1) {
            throw new IllegalArgumentException(THREAD_COUNT_KEY + " must be at least 1 but was " + count);
        }
        return count;
    }

    private static String validModes() {
        return Arrays.stream(ParallelMode.values())
                .map(mode -> mode.name().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(", "));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
