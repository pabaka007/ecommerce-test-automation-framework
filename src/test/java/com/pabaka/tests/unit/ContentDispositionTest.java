package com.pabaka.tests.unit;

import com.pabaka.framework.downloads.ContentDisposition;
import com.pabaka.framework.downloads.DownloadedFile;
import com.pabaka.framework.retry.NoRetry;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Browser-free checks for reading downloaded files: the {@code Content-Disposition} header that names them,
 * and the in-memory {@link DownloadedFile} the invoice test asserts on.
 * <p>
 * A UI test that downloads an invoice can only fail with "not a .txt file"; these tests pin down why, for
 * every header form servers send, without a browser or a network.
 */
@NoRetry("deterministic unit tests: a failure here is always a real bug")
public class ContentDispositionTest {

    @DataProvider(name = "fileNames")
    public Object[][] fileNames() {
        return new Object[][]{
                {"attachment; filename=invoice.txt", "invoice.txt"},
                {"attachment;filename=invoice.txt", "invoice.txt"},
                {"ATTACHMENT; FILENAME=invoice.txt", "invoice.txt"},
                {"attachment; filename=\"order invoice.txt\"", "order invoice.txt"},
                {"attachment; filename=\"say \\\"hi\\\".txt\"", "say \"hi\".txt"},
                {"attachment; filename=invoice.txt; size=42", "invoice.txt"},
                // the encoded form wins over the ASCII fallback, as in browsers
                {"attachment; filename=\"resume.txt\"; filename*=UTF-8''r%C3%A9sum%C3%A9.txt", "r\u00e9sum\u00e9.txt"},
                {"attachment; filename*=UTF-8''a+b%20c.txt", "a+b c.txt"},
                {"attachment; filename*=''plain.txt", "plain.txt"},
                {"attachment; filename*=NO-SUCH-CHARSET''plain.txt", "plain.txt"},
                {"attachment; filename*=UTF-8''bad%zzescape.txt", "bad%zzescape.txt"},
                // directory parts are stripped, so a header can never point outside the download folder
                {"attachment; filename=\"../../etc/passwd\"", "passwd"},
                {"attachment; filename=\"C:\\\\Users\\\\x\\\\invoice.txt\"", "invoice.txt"},
                {"inline; filename=preview.pdf", "preview.pdf"},
        };
    }

    @Test(groups = {"unit"}, dataProvider = "fileNames",
            description = "The suggested file name is read from token, quoted and RFC 5987 encoded forms")
    public void fileNameIsReadFromEveryHeaderForm(String header, String expected) {
        Assert.assertEquals(ContentDisposition.fileName(header), Optional.of(expected), header);
    }

    @DataProvider(name = "noFileName")
    public Object[][] noFileName() {
        return new Object[][]{{null}, {""}, {"   "}, {"attachment"}, {"attachment; filename=\"\""},
                {"attachment; filename=\"../\""}, {"attachment; filename=.."}, {"attachment; name=file"}};
    }

    @Test(groups = {"unit"}, dataProvider = "noFileName",
            description = "A missing header, a missing name or a name that is only a path yields no file name")
    public void noUsableFileNameIsEmpty(String header) {
        Assert.assertTrue(ContentDisposition.fileName(header).isEmpty(), String.valueOf(header));
    }

    @Test(groups = {"unit"}, description = "Only the 'attachment' disposition type means 'download this'")
    public void attachmentTypeIsRecognised() {
        Assert.assertTrue(ContentDisposition.isAttachment("attachment; filename=invoice.txt"));
        Assert.assertTrue(ContentDisposition.isAttachment(" Attachment "));
        Assert.assertFalse(ContentDisposition.isAttachment("inline; filename=invoice.txt"));
        Assert.assertFalse(ContentDisposition.isAttachment("attachments; filename=invoice.txt"));
        Assert.assertFalse(ContentDisposition.isAttachment(""));
        Assert.assertFalse(ContentDisposition.isAttachment(null));
    }

    @Test(groups = {"unit"}, description = "A downloaded file exposes its text, name and size, and cannot be changed afterwards")
    public void downloadedFileIsAnImmutableSnapshot() {
        byte[] body = "Hi Asha Rao, Your total purchase amount is 500. Thank you".getBytes(StandardCharsets.UTF_8);
        DownloadedFile file = new DownloadedFile("https://example.test/download_invoice/500", 200,
                "text/plain", "attachment; filename=invoice.txt", body);

        body[0] = 'X';
        file.content()[1] = 'X';

        Assert.assertTrue(file.text().startsWith("Hi Asha"), "Content must be copied in and out: " + file.text());
        Assert.assertEquals(file.size(), body.length);
        Assert.assertTrue(file.isAttachment());
        Assert.assertEquals(file.fileName(), Optional.of("invoice.txt"));
        Assert.assertFalse(file.toString().contains("purchase amount"), "toString() must not dump the content");
    }

    @Test(groups = {"unit"}, description = "Two downloads with the same headers and bytes are equal (content, not array identity)")
    public void downloadedFilesCompareByContent() {
        DownloadedFile first = new DownloadedFile("u", 200, "text/plain", null, new byte[]{1, 2, 3});
        DownloadedFile same = new DownloadedFile("u", 200, "text/plain", "", new byte[]{1, 2, 3});
        DownloadedFile other = new DownloadedFile("u", 200, "text/plain", "", new byte[]{1, 2, 4});

        Assert.assertEquals(first, same);
        Assert.assertEquals(first.hashCode(), same.hashCode());
        Assert.assertNotEquals(first, other);
        Assert.assertFalse(first.isAttachment(), "No Content-Disposition header means no attachment");
        Assert.assertEquals(new DownloadedFile("u", 200, null, null, null).size(), 0);
    }
}
