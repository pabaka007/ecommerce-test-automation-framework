package com.pabaka.framework.downloads;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * A file downloaded by a test, held in memory: where it came from, what the server said about it and its bytes.
 * <p>
 * The byte array is copied on the way in and out, so a caller can never change a downloaded file after the
 * fact, and {@link #equals(Object)} compares content rather than array identity (the record default).
 * {@link #toString()} leaves the content out, so a large or binary file never floods a log line.
 *
 * @param url                the URL that was requested
 * @param statusCode         HTTP status of the final response (after redirects)
 * @param contentType        {@code Content-Type} header, or an empty string when the server sent none
 * @param contentDisposition {@code Content-Disposition} header, or an empty string when the server sent none
 * @param content            the response body
 */
public record DownloadedFile(String url, int statusCode, String contentType, String contentDisposition,
                             byte[] content) {

    public DownloadedFile {
        Objects.requireNonNull(url, "url");
        contentType = contentType == null ? "" : contentType;
        contentDisposition = contentDisposition == null ? "" : contentDisposition;
        content = content == null ? new byte[0] : content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }

    public int size() {
        return content.length;
    }

    /**
     * The content decoded as UTF-8 (ASCII is a subset, so plain-text invoices read correctly too).
     */
    public String text() {
        return new String(content, StandardCharsets.UTF_8);
    }

    /**
     * {@code true} when the server asked the browser to save the response as a file, not display it.
     */
    public boolean isAttachment() {
        return ContentDisposition.isAttachment(contentDisposition);
    }

    /**
     * The file name the server suggested, without any directory part.
     */
    public Optional<String> fileName() {
        return ContentDisposition.fileName(contentDisposition);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DownloadedFile that
                && statusCode == that.statusCode
                && url.equals(that.url)
                && contentType.equals(that.contentType)
                && contentDisposition.equals(that.contentDisposition)
                && Arrays.equals(content, that.content);
    }

    @Override
    public int hashCode() {
        return Objects.hash(url, statusCode, contentType, contentDisposition) * 31 + Arrays.hashCode(content);
    }

    @Override
    public String toString() {
        return "DownloadedFile[url=" + url + ", status=" + statusCode + ", contentType=" + contentType
                + ", fileName=" + fileName().orElse("<none>") + ", size=" + content.length + " bytes]";
    }
}
