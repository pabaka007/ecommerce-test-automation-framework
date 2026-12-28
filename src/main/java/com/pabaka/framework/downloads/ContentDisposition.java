package com.pabaka.framework.downloads;

import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.nio.charset.IllegalCharsetNameException;
import java.nio.charset.StandardCharsets;
import java.nio.charset.UnsupportedCharsetException;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the {@code Content-Disposition} response header that tells a browser to save a response as a file,
 * e.g. {@code attachment; filename="invoice.txt"}.
 * <p>
 * Handles the three forms servers actually send (RFC 6266): a plain token ({@code filename=invoice.txt}),
 * a quoted string ({@code filename="my invoice.txt"}) and the encoded form for non-ASCII names
 * ({@code filename*=UTF-8''r%C3%A9sum%C3%A9.txt}), which wins when both are present. Any directory part is
 * stripped from the name, as browsers do, so a header like {@code filename="../../etc/passwd"} can never
 * point a test outside the folder it saves to.
 * <p>
 * Pure string logic with no HTTP or browser dependency, so it is unit-tested in milliseconds.
 */
public final class ContentDisposition {

    private static final Pattern EXTENDED_FILENAME =
            Pattern.compile("(?i)(?:^|;)\\s*filename\\*\\s*=\\s*([^']*)'[^']*'([^;]+)");
    private static final Pattern QUOTED_FILENAME =
            Pattern.compile("(?i)(?:^|;)\\s*filename\\s*=\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern TOKEN_FILENAME =
            Pattern.compile("(?i)(?:^|;)\\s*filename\\s*=\\s*([^;\\s\"]+)");

    private ContentDisposition() {
    }

    /**
     * {@code true} when the header asks the browser to download rather than display the response.
     */
    public static boolean isAttachment(String header) {
        if (header == null) {
            return false;
        }
        String type = header.split(";", 2)[0].trim();
        return type.equalsIgnoreCase("attachment");
    }

    /**
     * The suggested file name without any directory part, or empty when the header is missing or names no file.
     */
    public static Optional<String> fileName(String header) {
        if (header == null || header.isBlank()) {
            return Optional.empty();
        }
        Matcher extended = EXTENDED_FILENAME.matcher(header);
        if (extended.find()) {
            return clean(percentDecode(extended.group(2).trim(), charsetOrUtf8(extended.group(1))));
        }
        Matcher quoted = QUOTED_FILENAME.matcher(header);
        if (quoted.find()) {
            return clean(quoted.group(1).replaceAll("\\\\(.)", "$1"));
        }
        Matcher token = TOKEN_FILENAME.matcher(header);
        if (token.find()) {
            return clean(token.group(1));
        }
        return Optional.empty();
    }

    private static Optional<String> clean(String name) {
        String withoutPath = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1).trim();
        return withoutPath.isEmpty() || withoutPath.equals(".") || withoutPath.equals("..")
                ? Optional.empty()
                : Optional.of(withoutPath);
    }

    private static Charset charsetOrUtf8(String name) {
        try {
            return name == null || name.isBlank() ? StandardCharsets.UTF_8 : Charset.forName(name.trim());
        } catch (IllegalCharsetNameException | UnsupportedCharsetException e) {
            return StandardCharsets.UTF_8;
        }
    }

    /**
     * RFC 5987 percent-decoding. {@link URLDecoder} is for form data and would turn {@code +} into a space,
     * so a literal plus is protected first. A malformed escape keeps the raw value instead of failing.
     */
    private static String percentDecode(String value, Charset charset) {
        try {
            return URLDecoder.decode(value.replace("+", "%2B"), charset);
        } catch (IllegalArgumentException e) {
            return value;
        }
    }
}
