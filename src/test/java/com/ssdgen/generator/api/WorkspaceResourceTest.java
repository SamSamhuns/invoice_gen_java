package com.ssdgen.generator.api;

import com.ssdgen.generator.documents.PageImage;
import com.ssdgen.generator.job.entity.Job;
import com.ssdgen.generator.support.Fixtures;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jakarta.inject.Inject;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static com.ssdgen.generator.support.Fixtures.as;
import static com.ssdgen.generator.support.Fixtures.workspaceId;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The workspace API: file names that leave the workspace, the files of the workspace page, the HTTP status of the
 * expected errors, the zip download and the purge form. The users of the workspaces stay apart.
 */
@QuarkusTest
class WorkspaceResourceTest {

    @Inject
    Fixtures fixtures;

    long penny;
    Path pennyDir;

    @BeforeEach
    void setUp() throws IOException {
        penny = workspaceId("penny");
        pennyDir = fixtures.emptyWorkspace("penny");
    }

    @Test
    void fileNamesThatLeaveTheWorkspaceAreNotFound() throws IOException {
        Path secret = pennyDir.getParent().getParent().resolve("secret.txt"); // where the database was before
        Files.writeString(secret, "secret");
        Files.createDirectories(fixtures.workspaceDir("admin"));
        Files.writeString(fixtures.workspaceDir("admin").resolve("admin.pdf"), "secret");
        Files.writeString(pennyDir.resolve("invoice_Amazon_1.pdf"), "%PDF penny");
        Files.writeString(pennyDir.resolve("invoice_Nature&Decouvertes_2.json"), "{}"); // name of an earlier version

        String content = "/api/ws/" + penny + "/content/";
        for (String name : List.of("..%2F..%2Fsecret.txt", "%2E%2E%2F%2E%2E%2Fsecret.txt", "..%2Fadmin%2Fadmin.pdf",
                "%2Fetc%2Fpasswd", URLEncoder.encode(secret.toAbsolutePath().toString(), StandardCharsets.UTF_8))) {
            as("penny").urlEncodingEnabled(false).get(content + name).then().statusCode(404).body(equalTo("Not found.\n"));
        }

        as("penny").get(content + "invoice_Amazon_1.pdf").then().statusCode(200).body(equalTo("%PDF penny"));
        as("penny").queryParam("download", true).get(content + "invoice_Amazon_1.pdf").then().statusCode(200)
                .header("Content-Disposition", "attachment; filename=invoice_Amazon_1.pdf");
        as("penny").urlEncodingEnabled(false).get(content + "invoice_Nature%26Decouvertes_2.json")
                .then().statusCode(200).body(equalTo("{}"));
    }

    @Test
    void expectedErrorsGetTheirStatusAndAShortMessage() throws IOException {
        long admin = workspaceId("admin");
        String denied = "Access denied. You can use only your own workspace.\n";
        as("penny").get("/api/ws/" + admin).then().statusCode(403).body(equalTo(denied));
        as("admin").get("/api/ws/" + penny).then().statusCode(403).body(equalTo(denied)); // also admin
        as("penny").get("/api/ws/987654").then().statusCode(404).body(equalTo("Not found.\n"));

        for (String qty : List.of("abc", "", "0", "-3", "10001")) {
            as("penny").formParam("qty", qty).post("/api/ws/" + penny + "/jobs")
                    .then().statusCode(400).body(equalTo("qty must be a whole number from 1 to 10000.\n"));
        }

        Long active = fixtures.insertJob("penny", Job.Status.RUNNING, null);
        as("penny").formParam("qty", "1").post("/api/ws/" + penny + "/payslip/jobs").then().statusCode(409)
                .body(equalTo("A job is active in this workspace. Wait until it ends, then submit again.\n"));
        fixtures.setStatus(active, Job.Status.DONE);

        Files.writeString(pennyDir.resolve("receipt_1.xml"), "<xml/>");
        as("penny").formParam("wsname", "admin").post("/api/ws/" + penny + "/purge").then().statusCode(400)
                .body(equalTo("Purge not confirmed. Type the workspace name (penny) to confirm.\n"));
        as("penny").formParam("wsname", "penny").post("/api/ws/" + penny + "/purge").then().statusCode(200);
        assertEquals(List.of(), Fixtures.fileNames(pennyDir));

        // the workspace page shows why a job failed
        fixtures.insertJob("penny", Job.Status.FAILED, "Generated 0 of 2 invoices. 2 failed: #1 <b>x</b>");
        as("penny").get("/api/ws/" + penny).then().statusCode(200)
                .body(containsString("Generated 0 of 2 invoices. 2 failed: #1 &lt;b&gt;x&lt;/b&gt;"))
                .body(not(containsString("<b>x</b>")));
    }

    @Test
    void theRendererIsPdfboxWithoutAValueAndElseAKnownValue() throws Exception {
        for (String jobs : List.of("/jobs", "/payslip/jobs", "/receipt/jobs")) {
            for (String renderer : List.of("", "PDFBox", "ghostscript")) {
                as("penny").formParam("qty", "1").formParam("renderer", renderer).post("/api/ws/" + penny + jobs)
                        .then().statusCode(400).body(equalTo("renderer must be pdfbox or pdfium.\n"));
            }
        }
        // The job keeps the renderer in its parameters, also when the request has no renderer
        assertEquals(Map.of("qty", "1", "renderer", "pdfbox"), submitReceiptJob(Map.of("qty", "1")));
        assertEquals(Map.of("qty", "1", "renderer", "pdfbox"),
                submitReceiptJob(Map.of("qty", "1", "renderer", "pdfbox")));
        // Each job form selects PDFBox
        String page = as("penny").get("/api/ws/" + penny).then().statusCode(200).extract().asString();
        assertEquals(3, count(page, "<option value=\"pdfbox\" selected>PDFBox (default)</option>"), page);
    }

    @Test
    void withPdfiumTheJobKeepsPdfiumAndTheFormsOfferIt() throws Exception {
        assumeTrue(PageImage.pdfiumAvailable(), "PDFium is not available");
        assertEquals(Map.of("qty", "1", "renderer", "pdfium"),
                submitReceiptJob(Map.of("qty", "1", "renderer", "pdfium")));
        String page = as("penny").get("/api/ws/" + penny).then().statusCode(200).extract().asString();
        assertEquals(3, count(page, "<option value=\"pdfium\">PDFium</option>"), page);
    }

    @Test
    void withoutPdfiumTheApiRefusesPdfiumAndTheFormsShowItAsNotAvailable() {
        assumeFalse(PageImage.pdfiumAvailable(), "PDFium is available");
        for (String jobs : List.of("/jobs", "/payslip/jobs", "/receipt/jobs")) {
            as("penny").formParam("qty", "1").formParam("renderer", "pdfium").post("/api/ws/" + penny + jobs)
                    .then().statusCode(400).body(equalTo("PDFium is not available on this server. Use pdfbox.\n"));
        }
        String page = as("penny").get("/api/ws/" + penny).then().statusCode(200).extract().asString();
        assertEquals(3, count(page, "<option value=\"pdfium\" disabled>PDFium (not available on this server)</option>"),
                page);
    }

    @Test
    void zipHasTheFilesOfTheUserOnly() throws IOException {
        Map<String, String> files = Map.of("invoice_Amazon_1.json", "{}", "invoice_Amazon_1.xml", "<GEDI/>",
                "payslip_2.pdf", "%PDF payslip");
        for (Map.Entry<String, String> file : files.entrySet()) {
            Files.writeString(pennyDir.resolve(file.getKey()), file.getValue());
        }
        Files.createDirectories(fixtures.workspaceDir("admin"));
        Files.writeString(fixtures.workspaceDir("admin").resolve("admin.pdf"), "secret");

        Response response = as("penny").get("/api/ws/" + penny + "/all_zip");
        response.then().statusCode(200).contentType("application/zip")
                .header("Content-Disposition", "attachment; filename=\"penny-documents.zip\"");
        Map<String, String> zipped = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(response.asByteArray()))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                zipped.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        assertEquals(files, zipped);
        try (Stream<Path> all = Files.walk(pennyDir.getParent().getParent())) {
            assertFalse(all.anyMatch(p -> p.toString().endsWith(".zip"))); // no zip file on disk
        }
    }

    @Test
    void theWorkspacePageShowsOnePageAndClosesTheFolder() throws IOException {
        for (int n = 1; n <= 7; n++) {
            Files.writeString(pennyDir.resolve("receipt_" + n + ".xml"), "<xml/>");
        }
        // 5 files on each page in the %test profile
        as("penny").get("/api/ws/" + penny).then().statusCode(200)
                .body(containsString("receipt_5.xml"), not(containsString("receipt_6.xml")))
                .body(containsString("Page 1 of 2 (7 files)"), containsString("<td>application/xml</td>"));
        as("penny").queryParam("page", 2).get("/api/ws/" + penny).then().statusCode(200)
                .body(containsString("receipt_7.xml"), not(containsString("receipt_5.xml")));

        Path fds = Paths.get("/proc/self/fd");
        assumeTrue(Files.isDirectory(fds), "counts open handles with /proc, so only on Linux");
        long before = openHandlesOn(fds, pennyDir.toRealPath());
        for (int i = 0; i < 20; i++) {
            as("penny").get("/api/ws/" + penny).then().statusCode(200);
        }
        assertEquals(before, openHandlesOn(fds, pennyDir.toRealPath()));
    }

    @Test
    void thePurgeFormDoesNotFillInTheWorkspaceName() throws IOException {
        // Before the fix, the form had value="admin", thus one click purged the workspace of admin
        long admin = workspaceId("admin");
        Path file = fixtures.emptyWorkspace("admin").resolve("invoice_Amazon_1.pdf");
        Files.writeString(file, "%PDF admin");
        String page = as("admin").get("/api/ws/" + admin).then().statusCode(200).extract().asString();
        Matcher input = Pattern.compile("<input[^>]*name=\"wsname\"[^>]*>").matcher(page);
        assertTrue(input.find());
        assertFalse(input.group().contains("value="), input.group());
        assertTrue(page.contains("Type the workspace name (admin) to confirm the purge."));

        as("admin").formParam("wsname", "").post("/api/ws/" + admin + "/purge").then().statusCode(400);
        assertTrue(Files.exists(file));
    }

    // Submits a receipt job of penny with the form values and waits until it ends. Gives the parameters of the job.
    private Map<String, String> submitReceiptJob(Map<String, String> form) throws InterruptedException {
        as("penny").formParams(form).redirects().follow(false).post("/api/ws/" + penny + "/receipt/jobs")
                .then().statusCode(303);
        Long id = fixtures.latestJob("penny").id;
        fixtures.awaitEnd(id, 120);
        return fixtures.jobParams(id);
    }

    // The number of times that the text occurs in the page
    private static int count(String page, String text) {
        return page.split(Pattern.quote(text), -1).length - 1;
    }

    private static long openHandlesOn(Path fds, Path dir) throws IOException {
        try (Stream<Path> links = Files.list(fds)) {
            return links.filter(link -> {
                try {
                    return Files.readSymbolicLink(link).equals(dir);
                } catch (IOException e) {
                    return false; // the handle closed after the listing
                }
            }).count();
        }
    }
}
