package com.pabaka.framework.models;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One scenario listed on the site's "/test_cases" page, e.g. the accordion heading
 * {@code "Test Case 1: Register User"} becomes {@code TestCaseEntry(1, "Register User")}.
 */
public record TestCaseEntry(int number, String title) {

    /** "Test Case", a number, a colon, then the title; spacing and case are not trusted. */
    private static final Pattern HEADING = Pattern.compile("^\\s*test\\s+case\\s+(\\d+)\\s*:\\s*(.*?)\\s*$",
            Pattern.CASE_INSENSITIVE);

    public TestCaseEntry {
        Objects.requireNonNull(title, "title");
        if (number < 1) {
            throw new IllegalArgumentException("Test case numbers start at 1: " + number);
        }
        if (title.isBlank()) {
            throw new IllegalArgumentException("Test case " + number + " has a blank title");
        }
    }

    /**
     * Parses an accordion heading. Returns empty for text that is not a test case heading (e.g. the page's
     * introduction), so callers can filter, and also for a heading whose title is missing, since that is
     * not a usable test case either.
     */
    public static Optional<TestCaseEntry> parse(String heading) {
        if (heading == null) {
            return Optional.empty();
        }
        Matcher matcher = HEADING.matcher(heading);
        if (!matcher.matches() || matcher.group(2).isEmpty()) {
            return Optional.empty();
        }
        int number;
        try {
            number = Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException e) { // more digits than an int holds
            return Optional.empty();
        }
        return number < 1 ? Optional.empty() : Optional.of(new TestCaseEntry(number, matcher.group(2)));
    }

    /** The heading as the site writes it. */
    public String heading() {
        return "Test Case " + number + ": " + title;
    }
}
