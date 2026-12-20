package com.pabaka.framework.driver;

import com.pabaka.framework.config.ConfigReader;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Locale;
import java.util.Optional;

/**
 * Decides where browsers run: locally (no grid URL) or on a Selenium Grid (a grid URL is set).
 * <p>
 * The address comes from the {@value #CONFIG_KEY} key, so one flag switches a whole run:
 * {@code -Dgrid.url=http://localhost:4444}. A blank or absent value means "start browsers locally".
 * <p>
 * The value is validated up front: a typo such as {@code localhost:4444} (no scheme) would otherwise
 * surface as a confusing connection error from deep inside Selenium on every single test.
 */
public final class GridUrl {

    public static final String CONFIG_KEY = "grid.url";

    private GridUrl() {
    }

    /**
     * The grid address configured for this run, or empty to run browsers locally.
     */
    public static Optional<URL> fromConfig() {
        return parse(ConfigReader.getOptional(CONFIG_KEY).orElse(null));
    }

    /**
     * @param raw an absolute http(s) URL such as {@code http://localhost:4444}; null or blank = no grid
     * @throws IllegalArgumentException if the value is set but is not an absolute http(s) URL with a host
     */
    public static Optional<URL> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String value = raw.trim();
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!scheme.equals("http") && !scheme.equals("https")) {
                throw invalid(value, "it must start with http:// or https://", null);
            }
            if (uri.getHost() == null) {
                throw invalid(value, "it has no valid host name", null);
            }
            return Optional.of(uri.toURL());
        } catch (URISyntaxException | MalformedURLException e) {
            throw invalid(value, "it is not a valid URL", e);
        }
    }

    private static IllegalArgumentException invalid(String value, String reason, Exception cause) {
        return new IllegalArgumentException("Invalid " + CONFIG_KEY + " '" + value + "': " + reason
                + ". Example: -D" + CONFIG_KEY + "=http://localhost:4444 (leave it blank to run browsers locally)",
                cause);
    }
}
