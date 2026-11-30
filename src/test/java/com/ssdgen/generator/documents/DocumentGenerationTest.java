package com.ssdgen.generator.documents;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.PayslipModel;
import com.ssdgen.generator.documents.data.model.ReceiptModel;
import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.layout.amazon.AmazonLayout;
import com.ssdgen.generator.documents.layout.bdmobilier.BDmobilierLayout;
import com.ssdgen.generator.documents.layout.cdiscount.CdiscountLayout;
import com.ssdgen.generator.documents.layout.ldlc.LDLCLayout;
import com.ssdgen.generator.documents.layout.naturedecouvertes.NatureDecouvertesLayout;
import com.ssdgen.generator.documents.layout.payslip.GenericPayslipLayout;
import com.ssdgen.generator.documents.layout.receipt.GenericReceiptLayout;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;

/**
 * Regression tests that make whole documents with a fixed seed and time:
 * <ul>
 * <li>the same seed gives the same XML and JSON files (IMP-4),</li>
 * <li>the zone ids of each XML file start at 1 (ANN-5),</li>
 * <li>documents that threads make at the same time do not change each other (STAB-2),</li>
 * <li>the XML header shows the time of the generation (VAL-3),</li>
 * <li>the JSON has the text that the page shows (ANN-2),</li>
 * <li>the barcode annotation is the barcode on the page image (ANN-6),</li>
 * <li>the total in words spells the total that the page shows (VAL-2),</li>
 * <li>the LDLC totals show cents and are the JSON values (VAL-8).</li>
 * </ul>
 * The tests that make documents use the resource bundle. Without the bundle, JUnit skips them.
 */
public class DocumentGenerationTest {

    private static final ZonedDateTime NOW = ZonedDateTime.of(2019, 12, 30, 15, 4, 5, 0, ZoneOffset.UTC);

    private enum Type { AMAZON, BDMOBILIER, CDISCOUNT, NATURE_DECOUVERTES, PAYSLIP, RECEIPT }

    // As in the app, all the documents of a layout use the same layout object
    private static final Map<Type, InvoiceLayout> INVOICE_LAYOUTS = new EnumMap<>(Map.of(
            Type.AMAZON, new AmazonLayout(),
            Type.BDMOBILIER, new BDmobilierLayout(),
            Type.CDISCOUNT, new CdiscountLayout(),
            Type.NATURE_DECOUVERTES, new NatureDecouvertesLayout()));

    private static final Pattern ZONE_ID = Pattern.compile("<DL_ZONE gedi_type=\"[^\"]*\" id=\"(\\d+)\"");
    private static final Pattern BARCODE_ZONE = Pattern.compile("<DL_ZONE gedi_type=\"ocr_carea\" id=\"\\d+\" "
            + "col=\"(\\d+)\" row=\"(\\d+)\" width=\"(\\d+)\" height=\"(\\d+)\" contents=\"barcode:(\\d+)\"");

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** The text of the XML file and of the JSON file of a document. Payslips and receipts have no JSON file. */
    private record Output(String xml, String json) {
    }

    @Test
    public void sameSeedGivesSameDocumentAndOtherSeedGivesOtherDocument() throws Exception {
        requireBundle();
        for (Type type : Type.values()) {
            Output first = generate(type, 7, folder(type + "_a"));
            Output second = generate(type, 7, folder(type + "_b"));
            Output other = generate(type, 8, folder(type + "_c"));
            assertEquals(type + " XML", first.xml(), second.xml());
            assertEquals(type + " JSON", first.json(), second.json());
            assertNotEquals(type + " XML", first.xml(), other.xml());
        }
    }

    @Test
    public void zoneIdsOfEachXmlFileStartAtOneAndAreUnique() throws Exception {
        requireBundle();
        // Before the fix, the ids continued from the earlier document
        for (Type type : List.of(Type.AMAZON, Type.AMAZON, Type.PAYSLIP, Type.RECEIPT)) {
            List<Integer> ids = new ArrayList<>();
            Matcher id = ZONE_ID.matcher(generate(type, 3, folder("ids")).xml());
            while (id.find()) {
                ids.add(Integer.parseInt(id.group(1)));
            }
            assertFalse(type.toString(), ids.isEmpty());
            assertEquals(type.toString(), IntStream.rangeClosed(1, ids.size()).boxed().toList(), ids);
        }
    }

    @Test
    public void xmlHeaderShowsTheTimeOfTheGeneration() throws Exception {
        requireBundle();
        for (Type type : List.of(Type.CDISCOUNT, Type.PAYSLIP, Type.RECEIPT)) {
            String xml = generate(type, 5, folder(type.toString())).xml();
            assertTrue(type + " " + xml.substring(0, 300),
                    xml.contains("date=\"12/30/2019 15:04\" dateFormat=\"MM/dd/yyyy HH:mm\""));
        }
    }

    @Test
    public void documentsMadeAtTheSameTimeAreTheSameAsDocumentsMadeOneByOne() throws Exception {
        requireBundle();
        int count = 12;
        Type[] types = Type.values();
        List<Output> expected = new ArrayList<>();
        List<Path> folders = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            expected.add(generate(types[i % types.length], 100 + i, folder("one_by_one_" + i)));
            folders.add(folder("same_time_" + i));
        }
        ExecutorService threads = Executors.newFixedThreadPool(6);
        try {
            List<Future<Output>> results = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                int n = i;
                results.add(threads.submit(() -> generate(types[n % types.length], 100 + n, folders.get(n))));
            }
            for (int i = 0; i < count; i++) {
                // get() throws if the generation of the document threw
                assertEquals("document " + i, expected.get(i), results.get(i).get(5, TimeUnit.MINUTES));
            }
        } finally {
            threads.shutdownNow();
        }
    }

    @Test
    public void filterKeepsWinAnsiCharactersAndRemovesOtherCharacters() throws Exception {
        // Before the fix, the filter removed "–", "€", "’" and "™" (WinAnsi characters above U+00FF)
        assertEquals("A–B€C’D™ ", VerifCharEncoding.shownText("A–B€C’D™ Жук", StandardFonts.HELVETICA));
    }

    @Test
    public void filterRemovesCharactersThatTheFontHasNoGlyphFor() throws Exception {
        requireBundle();
        try (PDDocument document = new PDDocument()) {
            // Univers has no "€"
            assertEquals("100 – 200 ", VerifCharEncoding.shownText("100 – 200 €",
                    HelperCommon.loadFont(document, "Univers.ttf")));
            // The bold Bookman font has no "·". Before the fix, the filter kept it, and the font failed to draw it.
            assertEquals("ab", VerifCharEncoding.shownText("a·b",
                    HelperCommon.loadFont(document, "bookman old style Bold.ttf")));
        }
    }

    @Test
    public void jsonHasTheTextThatThePageShows() throws Exception {
        requireBundle();
        Path folder = folder("json");
        InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(11, NOW));
        model.getClient().setBillingName("Олена – O’Brien");
        InvoiceGenerator.getInstance().generateInvoice(INVOICE_LAYOUTS.get(Type.AMAZON), model,
                folder.resolve("d.pdf"), folder.resolve("d.xml"), folder.resolve("d.jpg"), folder.resolve("d.json"));

        // The page cannot show the Cyrillic letters. Before the fix, the JSON had the full name.
        String name = JsonParser.parseString(Files.readString(folder.resolve("d.json"))).getAsJsonObject()
                .getAsJsonObject("billto").get("customer_name").getAsString();
        assertEquals(" – O’Brien", name);
        try (PDDocument pdf = Loader.loadPDF(folder.resolve("d.pdf").toFile())) {
            assertTrue(new PDFTextStripper().getText(pdf).contains("– O’Brien"));
        }
        assertFalse(Files.readString(folder.resolve("d.xml")).contains("Олена"));
    }

    @Test
    public void barcodeAnnotationIsTheBarcodeOnThePageImage() throws Exception {
        requireBundle();
        int barcodes = 0;
        for (long seed = 1; barcodes == 0 && seed <= 20; seed++) {
            Path folder = folder("barcode_" + seed);
            Matcher zone = BARCODE_ZONE.matcher(generate(Type.AMAZON, seed, folder).xml());
            BufferedImage page = ImageIO.read(folder.resolve("d.jpg").toFile());
            while (zone.find()) {
                int margin = 20;
                int x = Math.max(0, Integer.parseInt(zone.group(1)) - margin);
                int y = Math.max(0, Integer.parseInt(zone.group(2)) - margin);
                int width = Math.min(page.getWidth() - x, Integer.parseInt(zone.group(3)) + 2 * margin);
                int height = Math.min(page.getHeight() - y, Integer.parseInt(zone.group(4)) + 2 * margin);
                // Before the fix, the annotation had 12 digits and the barcode 13
                assertEquals("seed " + seed, zone.group(5), decodeEan13(page.getSubimage(x, y, width, height)));
                barcodes++;
            }
        }
        assertTrue(barcodes > 0);
    }

    @Test
    public void totalInWordsSpellsThePrintedTotal() throws Exception {
        requireBundle();
        // Before the fix, the words spelled a float sum, for example "... Point Two One Nine Seven", and the table
        // showed another total (VAL-2)
        Path folder = folder("words");
        generateInvoices(INVOICE_LAYOUTS.get(Type.AMAZON), 8, folder);
        generateInvoices(INVOICE_LAYOUTS.get(Type.BDMOBILIER), 8, folder);
        long withWords = 0;
        try (Stream<Path> files = Files.list(folder)) {
            for (Path xml : files.filter(f -> f.toString().endsWith(".xml")).toList()) {
                withWords += Files.readString(xml).toLowerCase(Locale.ROOT).contains("contents=\"words:\"") ? 1 : 0;
            }
        }
        assertTrue(withWords > 0);
        // Rule 5 of the validator compares the words with the total of the JSON, which is the total on the page
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.MONEY, "invoice"));
    }

    @Test
    public void ldlcTotalsShowCentsAndMatchTheJson() throws Exception {
        requireBundle();
        // Before the fix, LDLC cut the subtotal and the discount to whole units, for example "1234.0" (VAL-8)
        Path folder = folder("ldlc");
        generateInvoices(new LDLCLayout(), 6, folder);
        try (Stream<Path> files = Files.list(folder)) {
            for (Path json : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                JsonObject total = JsonParser.parseString(Files.readString(json)).getAsJsonObject()
                        .getAsJsonObject("total");
                String page;
                try (PDDocument pdf = Loader.loadPDF(Path.of(json.toString().replace(".json", ".pdf")).toFile())) {
                    page = new PDFTextStripper().getText(pdf);
                }
                for (String key : List.of("subtotal_price", "discount_price", "tax_price", "total_price")) {
                    String value = total.get(key).getAsString();
                    assertTrue(json.getFileName() + " " + key + " " + value, value.matches("\\d+\\.\\d{2}"));
                    assertTrue(json.getFileName() + " " + key + " " + value, page.contains(value));
                }
            }
        }
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.MONEY, "invoice"));
    }

    // Makes invoices with the seeds 1 to count. The files have the names of the web API, which the validator needs.
    private static void generateInvoices(InvoiceLayout layout, int count, Path folder) throws Exception {
        for (int seed = 1; seed <= count; seed++) {
            String stem = "invoice_" + layout.name() + "_" + seed;
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            InvoiceGenerator.getInstance().generateInvoice(layout, model, folder.resolve(stem + ".pdf"),
                    folder.resolve(stem + ".xml"), folder.resolve(stem + ".jpg"), folder.resolve(stem + ".json"));
        }
    }

    private Path folder(String name) throws Exception {
        Path folder = tmp.getRoot().toPath().resolve(name);
        Files.createDirectories(folder);
        return folder;
    }

    // Makes one document with the files d.pdf, d.xml, d.jpg and d.json in the folder
    private static Output generate(Type type, long seed, Path folder) throws Exception {
        GenerationContext ctx = GenerationContext.generate(seed, NOW);
        Path pdf = folder.resolve("d.pdf");
        Path xml = folder.resolve("d.xml");
        Path jpg = folder.resolve("d.jpg");
        Path json = folder.resolve("d.json");
        switch (type) {
            case PAYSLIP -> PayslipGenerator.getInstance().generatePayslip(new GenericPayslipLayout(),
                    new PayslipModel.Generator().generate(ctx), pdf, xml, jpg, null);
            case RECEIPT -> ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(),
                    new ReceiptModel.Generator().generate(ctx), pdf, xml, jpg, null);
            default -> InvoiceGenerator.getInstance().generateInvoice(INVOICE_LAYOUTS.get(type),
                    new InvoiceModel.Generator().generate(ctx), pdf, xml, jpg, json);
        }
        return new Output(Files.readString(xml), Files.exists(json) ? Files.readString(json) : "");
    }

    private static String decodeEan13(BufferedImage image) throws Exception {
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
        return new MultiFormatReader().decode(bitmap, Map.of(
                DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.EAN_13),
                DecodeHintType.TRY_HARDER, Boolean.TRUE)).getText();
    }

    private static void requireBundle() {
        assumeNotNull(DocumentGenerationTest.class.getClassLoader().getResource("common"));
    }
}
