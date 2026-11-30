package com.ssdgen.generator.documents;

import com.google.gson.Gson;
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
import com.ssdgen.generator.documents.data.model.IDNumbers;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.PayslipAnnotModel;
import com.ssdgen.generator.documents.data.model.PayslipModel;
import com.ssdgen.generator.documents.data.model.ReceiptAnnotModel;
import com.ssdgen.generator.documents.data.model.ReceiptModel;
import com.ssdgen.generator.documents.data.model.SalaryCotisationTable;
import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.layout.PayslipLayout;
import com.ssdgen.generator.documents.layout.ReceiptLayout;
import com.ssdgen.generator.documents.layout.amazon.AmazonLayout;
import com.ssdgen.generator.documents.layout.bdmobilier.BDmobilierLayout;
import com.ssdgen.generator.documents.layout.cdiscount.CdiscountLayout;
import com.ssdgen.generator.documents.layout.darty.DartyLayout;
import com.ssdgen.generator.documents.layout.ldlc.LDLCLayout;
import com.ssdgen.generator.documents.layout.macomp.MACOMPLayout;
import com.ssdgen.generator.documents.layout.materielnet.MaterielnetLayout;
import com.ssdgen.generator.documents.layout.naturedecouvertes.NatureDecouvertesLayout;
import com.ssdgen.generator.documents.layout.payslip.GenericPayslipLayout;
import com.ssdgen.generator.documents.layout.receipt.GenericReceiptLayout;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TemporaryFolder;

import javax.imageio.ImageIO;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamWriter;
import java.awt.image.BufferedImage;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;
import static org.junit.Assume.assumeTrue;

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
 * <li>the LDLC totals show cents and are the JSON values (VAL-8),</li>
 * <li>BDMobilier draws its title at the top right, and the JSON has each drawn title (VAL-5),</li>
 * <li>the text of the invoices is in the page, and text, logos, signatures and barcodes do not overlap (VAL-7,
 * VAL-10),</li>
 * <li>the receipt image shows the receipt and has the XML page size (RCPT-2),</li>
 * <li>each receipt shows its date, its title and each info item (RCPT-3),</li>
 * <li>the receipt JSON has the values that the page shows (DATA-1),</li>
 * <li>a document that fails closes its files and its PDF document (STAB-6),</li>
 * <li>the ID row of a receipt shows no label without a value (RCPT-5),</li>
 * <li>the payslip totals are the sums of their printed lines (PAY-9),</li>
 * <li>the payslip zones are in the page and do not overlap (PAY-5),</li>
 * <li>no head word of the salary table breaks (VAL-11).</li>
 * </ul>
 * The tests that make documents use the resource bundle. Without the bundle, JUnit skips them.
 */
public class DocumentGenerationTest {

    private static final ZonedDateTime NOW = ZonedDateTime.of(2019, 12, 30, 15, 4, 5, 0, ZoneOffset.UTC);
    private static final Path OPEN_FILES = Path.of("/proc/self/fd");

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
    private static final Pattern PAGE_SIZE = Pattern.compile("<DL_PAGE [^>]*width=\"(\\d+)\" height=\"(\\d+)\"");
    // An element in the evaluation XML file of a receipt
    private static final Pattern EVAL_ITEM = Pattern.compile("optionalclass=\"([^\"]*)\"");
    // A word of a title: its column and its text
    private static final Pattern TITLE_WORD = Pattern.compile("<DL_ZONE gedi_type=\"ocrx_word\" id=\"\\d+\" "
            + "col=\"(\\d+)\" row=\"\\d+\" width=\"\\d+\" height=\"\\d+\" contents=\"([^\"]*)\" "
            + "correctclass=\"TITLE\"");
    // A word in a head cell of the salary table of a payslip
    private static final Pattern SALARY_HEAD_WORD = Pattern.compile(
            "contents=\"([^\"]*)\" correctclass=\"\\w+Header\"");

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** The text of the XML file and of the JSON file of a document. */
    private record Output(String xml, String json) {
    }

    /** A payslip that the layout made without the image: the model, the XML zones and the annotation. */
    private record LaidOutPayslip(PayslipModel model, String xml, PayslipAnnotModel annot) {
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
    public void bdmobilierDrawsItsTopRightTitleAndTheJsonHasEachDrawnTitle() throws Exception {
        requireBundle();
        // Before the fix, the condition of the title at the top right was always false. Thus about 60 % of the
        // BDMobilier invoices had no title (VAL-5).
        int count = 30;
        Path folder = folder("bdmobilier_title");
        generateInvoices(INVOICE_LAYOUTS.get(Type.BDMOBILIER), count, folder);
        int topRight = 0;
        for (int seed = 1; seed <= count; seed++) {
            String stem = "invoice_BDMobilier_" + seed;
            List<String> words = new ArrayList<>();
            boolean right = false;
            Matcher title = TITLE_WORD.matcher(Files.readString(folder.resolve(stem + ".xml")));
            while (title.find()) {
                words.add(title.group(2));
                right |= Integer.parseInt(title.group(1)) > 1240; // the right half of the page
            }
            JsonObject json = JsonParser.parseString(Files.readString(folder.resolve(stem + ".json")))
                    .getAsJsonObject();
            // The JSON has the title that the page shows, and no title when the page shows none
            assertEquals(stem, words.isEmpty() ? null : String.join(" ", words),
                    json.has("title") ? json.get("title").getAsString() : null);
            topRight += right ? 1 : 0;
        }
        assertTrue("invoices with a title at the top right: " + topRight, topRight > 0);
    }

    @Test
    public void invoicesWithOverlapsBeforeTheFixHaveTheirTextInThePageAndApart() throws Exception {
        requireBundle();
        // Before the fix (06651bd), these seeds gave text over text, a signature, a logo or a barcode over text, or
        // text past the page edge (VAL-7, VAL-10). A change of the random values of the model can change the documents
        // of these seeds: then select new seeds.
        Map<InvoiceLayout, List<Long>> seeds = Map.of(
                new AmazonLayout(), List.of(100010L, 100044L, 100236L, 100769L),
                new CdiscountLayout(), List.of(100006L, 100106L, 100149L, 100286L),
                new NatureDecouvertesLayout(), List.of(100011L, 100105L, 100233L, 100415L),
                new DartyLayout(), List.of(100105L, 100312L, 100328L, 100364L),
                new LDLCLayout(), List.of(100024L, 100392L, 100824L),
                new MACOMPLayout(), List.of(100114L, 100187L, 100217L, 101000L),
                new MaterielnetLayout(), List.of(100020L, 100328L, 100816L));
        Path folder = folder("overlaps");
        for (Map.Entry<InvoiceLayout, List<Long>> layout : seeds.entrySet()) {
            for (long seed : layout.getValue()) {
                String stem = "invoice_" + layout.getKey().name().replaceAll("[^A-Za-z0-9]", "") + "_" + seed;
                InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
                InvoiceGenerator.getInstance().generateInvoice(layout.getKey(), model, folder.resolve(stem + ".pdf"),
                        folder.resolve(stem + ".xml"), folder.resolve(stem + ".jpg"), folder.resolve(stem + ".json"));
            }
        }
        OutputValidator.Report report = OutputValidator.validate(folder);
        assertEquals(List.of(), report.violations(OutputValidator.Rule.IN_PAGE, "invoice"));
        assertEquals(List.of(), report.violations(OutputValidator.Rule.NO_OVERLAP, "invoice"));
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

    @Test
    public void receiptImageShowsTheReceiptAndHasTheXmlPageSize() throws Exception {
        requireBundle();
        // Before the fix, the generator wrote no JPG file. It set a crop box after the save, and the XML had the page
        // size and the coordinates of the A4 page (RCPT-2).
        Path folder = folder("receipt_image");
        generateReceipts(10, folder, null);
        for (int seed = 1; seed <= 10; seed++) {
            String stem = "receipt_" + seed;
            BufferedImage image = ImageIO.read(folder.resolve(stem + ".jpg").toFile());
            Matcher page = PAGE_SIZE.matcher(Files.readString(folder.resolve(stem + ".xml")));
            assertTrue(stem, page.find());
            assertEquals(stem, Integer.parseInt(page.group(1)), image.getWidth());
            assertEquals(stem, Integer.parseInt(page.group(2)), image.getHeight());
            // The image shows the receipt, not the A4 page (2480 x 3507 pixels)
            assertTrue(stem + " " + image.getWidth() + "x" + image.getHeight(),
                    image.getWidth() < 2480 && image.getHeight() < 3507);
        }
        // The word boxes are at the PDF text in the crop
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.WORD_BOXES,
                "receipt"));
    }

    @Test
    public void receiptShowsItsDateItsTitleAndEachInfoItem() throws Exception {
        requireBundle();
        // Before the fix, about 1 receipt in 3 had no date and 1 in 2 had no title. Only the receipts with the date in
        // the info block had the info block. In two columns, the info block lost one item. The cashier value was the
        // cashier label and a digit (RCPT-3).
        int count = 40;
        Path folder = folder("receipt_info");
        Path eval = folder("receipt_info_eval");
        generateReceipts(count, folder, eval);
        // Rule 7 needs a date with the tag IDATE on each receipt
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.DATES, "receipt"));
        int withReceiptNumber = 0;
        for (int seed = 1; seed <= count; seed++) {
            String stem = "receipt_" + seed;
            ReceiptModel model = new ReceiptModel.Generator().generate(GenerationContext.generate(seed, NOW));
            String text;
            try (PDDocument pdf = Loader.loadPDF(folder.resolve(stem + ".pdf").toFile())) {
                text = new PDFTextStripper().getText(pdf);
            }
            // The title is on a line of its own
            assertTrue(stem + ": " + model.getHeadTitle(), text.lines().map(String::strip).toList()
                    .contains(model.getHeadTitle()));
            // The evaluation file names each item of the info block. These items show their labels.
            Map<String, String> labels = Map.of("reference", model.getReference().getLabelInvoice(),
                    "clientRef", model.getReference().getLabelClient(),
                    "printedDate", model.getDate().getprintedDateLabel(),
                    "cashier", model.getCashierLabel());
            String page = text.replaceAll("\\s", "");
            Matcher item = EVAL_ITEM.matcher(Files.readString(eval.resolve(stem + ".xml")));
            while (item.find()) {
                String label = labels.get(item.group(1));
                if (label != null) {
                    assertTrue(stem + ": " + label, page.contains((label + ":").replaceAll("\\s", "")));
                }
            }
            String cashier = model.getCashierLabel().replaceAll("\\s", "");
            assertFalse(stem, page.contains(cashier + ":" + cashier));
            withReceiptNumber += page.contains((model.getReference().getLabelInvoice() + ":").replaceAll("\\s", ""))
                    ? 1 : 0;
        }
        // The receipt number has its own random choice: about 1 receipt in 2 shows it. Before, about 1 in 8 did.
        assertTrue("receipts with a receipt number: " + withReceiptNumber, withReceiptNumber > count / 3);
    }

    @Test
    public void receiptJsonHasTheValuesThatThePageShows() throws Exception {
        requireBundle();
        // Before the fix, the receipts had no JSON file (DATA-1)
        Path folder = folder("receipt_json");
        generateReceipts(20, folder, null);
        // The JSON files exist, their strings are on the page, and their amounts add up (rules 1, 4 and 5)
        OutputValidator.Report report = OutputValidator.validate(folder);
        for (OutputValidator.Rule rule : List.of(OutputValidator.Rule.FILES, OutputValidator.Rule.JSON_ON_PAGE,
                OutputValidator.Rule.MONEY)) {
            assertEquals(rule.toString(), List.of(), report.violations(rule, "receipt"));
        }
        for (int seed = 1; seed <= 20; seed++) {
            String stem = "receipt_" + seed;
            JsonObject json = JsonParser.parseString(Files.readString(folder.resolve(stem + ".json")))
                    .getAsJsonObject();
            // The keys of the invoice JSON. An amount is the number only, and total.currency has the currency.
            assertTrue(stem, json.getAsJsonObject("vendor").has("vendor_name"));
            assertTrue(stem, json.getAsJsonObject("invoice").has("invoice_date"));
            assertTrue(stem, json.getAsJsonArray("items").get(0).getAsJsonObject().has("sub_total"));
            JsonObject total = json.getAsJsonObject("total");
            assertTrue(stem, total.get("total_price").getAsString().matches("\\d+\\.\\d{2}"));
            assertTrue(stem, total.has("currency"));
        }
    }

    @Test
    public void failedDocumentClosesItsFilesAndItsPdfDocument() throws Exception {
        requireBundle();
        // Linux lists the open files of the process in /proc/self/fd
        assumeTrue(Files.isDirectory(OPEN_FILES));
        // Before the fix, the XML file stayed open and the PDF document was not closed when the layout failed, as in
        // STAB-5 (STAB-6)
        Path folder = folder("failed").toRealPath();
        List<PDDocument> documents = new ArrayList<>();
        Exception failure = new IllegalStateException("simulated failure of the layout");
        InvoiceLayout invoice = new InvoiceLayout() {
            @Override
            public String name() {
                return "Failing";
            }

            @Override
            public void buildInvoice(InvoiceModel model, PDDocument document, XMLStreamWriter writer,
                    InvoiceAnnotModel annot) throws Exception {
                documents.add(document);
                writer.writeStartElement("DL_PAGE");
                throw failure;
            }
        };
        PayslipLayout payslip = new PayslipLayout() {
            @Override
            public String name() {
                return "Failing";
            }

            @Override
            public void builtPayslip(PayslipModel model, PDDocument document, XMLStreamWriter writer,
                    XMLStreamWriter writerEval, PayslipAnnotModel annot) throws Exception {
                documents.add(document);
                throw failure;
            }
        };
        ReceiptLayout receipt = new ReceiptLayout() {
            @Override
            public String name() {
                return "Failing";
            }

            @Override
            public void builtReceipt(ReceiptModel model, PDDocument document, XMLStreamWriter writer,
                    XMLStreamWriter writerEval, ReceiptAnnotModel annot) throws Exception {
                documents.add(document);
                throw failure;
            }
        };
        GenerationContext ctx = GenerationContext.generate(1, NOW);
        List<ThrowingRunnable> generations = List.of(
                () -> InvoiceGenerator.getInstance().generateInvoice(invoice, new InvoiceModel.Generator()
                        .generate(ctx), folder.resolve("i.pdf"), folder.resolve("i.xml"), folder.resolve("i.jpg"),
                        folder.resolve("i.json")),
                () -> PayslipGenerator.getInstance().generatePayslip(payslip, new PayslipModel.Generator()
                        .generate(ctx), folder.resolve("p.pdf"), folder.resolve("p.xml"), folder.resolve("p.jpg"),
                        folder.resolve("p.json"), folder.resolve("p_eval.xml")),
                () -> ReceiptGenerator.getInstance().generateReceipt(receipt, new ReceiptModel.Generator()
                        .generate(ctx), folder.resolve("r.pdf"), folder.resolve("r.xml"), folder.resolve("r.jpg"),
                        folder.resolve("r.json"), folder.resolve("r_eval.xml")));
        for (ThrowingRunnable generation : generations) {
            assertSame(failure, assertThrows(Exception.class, generation));
        }
        assertEquals("open files", List.of(), openFilesIn(folder));
        assertEquals(3, documents.size());
        for (PDDocument document : documents) {
            assertTrue("PDF document closed", document.getDocument().isClosed());
        }
    }

    // The files in the folder that the process has open
    private static List<Path> openFilesIn(Path folder) throws Exception {
        List<Path> open = new ArrayList<>();
        try (Stream<Path> descriptors = Files.list(OPEN_FILES)) {
            for (Path descriptor : descriptors.toList()) {
                try {
                    Path file = Files.readSymbolicLink(descriptor);
                    if (file.startsWith(folder)) {
                        open.add(file);
                    }
                } catch (NoSuchFileException e) {
                    // the descriptor closed after the listing
                }
            }
        }
        return open;
    }

    @Test
    public void receiptIdRowShowsNoLabelWithoutAValue() throws Exception {
        requireBundle();
        // Before the fix, each ID row showed the labels Siret and NAF (or APE) without a value, because the companies
        // of the AE data have no Siret and no NAF number (RCPT-5)
        int count = 20;
        Path folder = folder("receipt_ids");
        generateReceipts(count, folder, null);
        int rows = 0;
        for (int seed = 1; seed <= count; seed++) {
            String stem = "receipt_" + seed;
            String xml = Files.readString(folder.resolve(stem + ".xml"));
            // The ID row is the only text of a receipt with the tag SVAT
            if (!xml.contains("correctclass=\"SVAT\"")) {
                continue;
            }
            rows++;
            IDNumbers ids = new ReceiptModel.Generator().generate(GenerationContext.generate(seed, NOW)).getCompany()
                    .getIdNumbers();
            for (String[] id : List.of(new String[] {ids.getSiretLabel(), ids.getSiretValue()},
                    new String[] {ids.getToaLabel(), ids.getToaValue()})) {
                if (id[1].isEmpty()) {
                    assertFalse(stem + ": " + id[0], xml.contains("contents=\"" + id[0] + "\""));
                }
            }
        }
        assertTrue("receipts with an ID row: " + rows, rows > 0);
    }

    @Test
    public void payslipTotalsAreTheSumsOfTheirPrintedLines() throws Exception {
        requireBundle();
        for (int seed = 0; seed < 200; seed++) {
            JsonObject json = new Gson().toJsonTree(layOutPayslip(seed).annot()).getAsJsonObject();
            // Before the fix, the salary table computed with floats: a total could be one cent different from the
            // sum of its printed lines, and the income tax used a rate with more decimals than the page shows (PAY-9)
            assertEquals("seed " + seed, List.of(), OutputValidator.payslipMoneyViolations(json));
        }
    }

    @Test
    public void payslipZonesAreInThePageAndDoNotOverlap() throws Exception {
        requireBundle();
        // The XML files of 200 layouts, without the images. The validator reads the date of the XML header, and the
        // layout writes the page only.
        Path folder = folder("payslips");
        for (int seed = 0; seed < 200; seed++) {
            Files.writeString(folder.resolve("payslip_" + seed + ".xml"), "<GEDI><USER date=\"12/30/2019 15:04\"/>"
                    + "<DL_DOCUMENT>" + layOutPayslip(seed).xml() + "</DL_DOCUMENT></GEDI>");
        }
        OutputValidator.Report report = OutputValidator.validate(folder);
        // Before the fix, a long salary table pushed the last lines past the page bottom, and a label and its value in
        // a column of the employee table went into the next column (PAY-5)
        assertEquals(List.of(), report.violations(OutputValidator.Rule.IN_PAGE, "payslip"));
        assertEquals(List.of(), report.violations(OutputValidator.Rule.NO_OVERLAP, "payslip"));
    }

    @Test
    public void salaryTableHeadWordsDoNotBreak() throws Exception {
        requireBundle();
        for (int seed = 0; seed < 30; seed++) {
            LaidOutPayslip payslip = layOutPayslip(seed);
            SalaryCotisationTable table = payslip.model().getSalaryTable();
            Set<String> words = new HashSet<>();
            for (String head : List.of(table.getCodeElementHead(), table.getHeadingHead(), table.getBaseHead(),
                    table.getSalaryRateHead(), table.getEmployeeContrHead(), table.getEmployerRateHead(),
                    table.getEmployerContrHead())) {
                words.addAll(List.of(head.split(" ")));
            }
            // Before the fix, a head word that was wider than its column broke, for example "Quantit" and "y" (VAL-11)
            Matcher word = SALARY_HEAD_WORD.matcher(payslip.xml());
            while (word.find()) {
                assertTrue("seed " + seed + ": " + word.group(1) + " is not a word of " + words,
                        words.contains(word.group(1)));
            }
        }
    }

    // Makes the layout of the payslip of the seed, without the image
    private static LaidOutPayslip layOutPayslip(long seed) throws Exception {
        GenerationContext ctx = GenerationContext.generate(seed, NOW);
        PayslipModel model = new PayslipModel.Generator().generate(ctx);
        PayslipAnnotModel annot = new PayslipAnnotModel();
        StringWriter xml = new StringWriter();
        XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(xml);
        try (PDDocument document = new PDDocument()) {
            ctx.runLayout(() -> new GenericPayslipLayout().builtPayslip(model, document, writer, null, annot));
        }
        writer.close();
        return new LaidOutPayslip(model, xml.toString(), annot);
    }

    // Makes receipts with the seeds 1 to count, with the file names of the web API. With an eval folder, it also
    // writes the evaluation XML files there.
    private static void generateReceipts(int count, Path folder, Path eval) throws Exception {
        for (int seed = 1; seed <= count; seed++) {
            String stem = "receipt_" + seed;
            ReceiptModel model = new ReceiptModel.Generator().generate(GenerationContext.generate(seed, NOW));
            ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(), model,
                    folder.resolve(stem + ".pdf"), folder.resolve(stem + ".xml"), folder.resolve(stem + ".jpg"),
                    folder.resolve(stem + ".json"), eval == null ? null : eval.resolve(stem + ".xml"));
        }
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
                    new PayslipModel.Generator().generate(ctx), pdf, xml, jpg, json, null);
            case RECEIPT -> ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(),
                    new ReceiptModel.Generator().generate(ctx), pdf, xml, jpg, json, null);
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
