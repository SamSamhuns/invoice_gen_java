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
import com.ssdgen.generator.documents.PageImage.Renderer;
import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.model.EmployeeInformation;
import com.ssdgen.generator.documents.data.model.IDNumbers;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.LeaveInformation;
import com.ssdgen.generator.documents.data.model.Model;
import com.ssdgen.generator.documents.data.model.PayslipAnnotModel;
import com.ssdgen.generator.documents.data.model.PayslipModel;
import com.ssdgen.generator.documents.data.model.Product;
import com.ssdgen.generator.documents.data.model.ProductContainer;
import com.ssdgen.generator.documents.data.model.ReceiptAnnotModel;
import com.ssdgen.generator.documents.data.model.ReceiptModel;
import com.ssdgen.generator.documents.data.model.SalaryCotisationTable;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.footer.SumUpSalaryPayslipBox;
import com.ssdgen.generator.documents.element.head.EmployeeInfoPayslipBox;
import com.ssdgen.generator.documents.element.head.LeaveInfoPayslipBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.layout.InvoiceSSDGenerator;
import com.ssdgen.generator.documents.layout.PayslipLayout;
import com.ssdgen.generator.documents.layout.ReceiptLayout;
import com.ssdgen.generator.documents.layout.amazon.AmazonLayout;
import com.ssdgen.generator.documents.layout.bdmobilier.BDmobilierLayout;
import com.ssdgen.generator.documents.layout.cdiscount.CdiscountLayout;
import com.ssdgen.generator.documents.layout.darty.DartyLayout;
import com.ssdgen.generator.documents.layout.invoiceSSD.InvoiceSSDLayout;
import com.ssdgen.generator.documents.layout.ldlc.LDLCLayout;
import com.ssdgen.generator.documents.layout.macomp.MACOMPLayout;
import com.ssdgen.generator.documents.layout.materielnet.MaterielnetLayout;
import com.ssdgen.generator.documents.layout.naturedecouvertes.NatureDecouvertesLayout;
import com.ssdgen.generator.documents.layout.payslip.GenericPayslipLayout;
import com.ssdgen.generator.documents.layout.receipt.GenericReceiptLayout;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TemporaryFolder;

import javax.imageio.ImageIO;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.awt.image.BufferedImage;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.Assert.assertArrayEquals;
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
 * <li>PDFium changes only the page image: the XML, the JSON and the image size do not change, also for documents
 * that threads make at the same time,</li>
 * <li>the XML header shows the time of the generation (VAL-3),</li>
 * <li>the JSON has the text that the page shows (ANN-2),</li>
 * <li>the barcode annotation is the barcode on the page image (ANN-6),</li>
 * <li>the total in words spells the total that the page shows (VAL-2),</li>
 * <li>the LDLC totals show cents and are the JSON values (VAL-8),</li>
 * <li>BDMobilier draws its title at the top right, and the JSON has each drawn title (VAL-5),</li>
 * <li>the text of the invoices is in the page, text, logos, signatures and barcodes do not overlap, and the words on
 * one line do not touch (VAL-7, VAL-10, TEST-4),</li>
 * <li>the Amazon signature, note and bottom logo are not drawn over a long body (VAL-7),</li>
 * <li>Cdiscount draws no shipping box without a shipping name (VAL-14),</li>
 * <li>the Materielnet delivery line tags the company name,</li>
 * <li>the totals of the SSD layout show the tax rate of the invoice,</li>
 * <li>the receipt image shows the receipt and has the XML page size (RCPT-2),</li>
 * <li>each receipt shows its date, its title and each info item (RCPT-3),</li>
 * <li>the receipt JSON has the values that the page shows (DATA-1),</li>
 * <li>a document that fails closes its files and its PDF document, and a layout that fails closes its content
 * stream (STAB-6),</li>
 * <li>the shared standard fonts keep their caches while documents are made (STAB-9),</li>
 * <li>the ID row of a receipt shows no label without a value (RCPT-5),</li>
 * <li>the payslip totals are the sums of their printed lines (PAY-9),</li>
 * <li>the payslip zones are in the page and do not overlap (PAY-5), and the words of the salary table do not touch
 * (PAY-14),</li>
 * <li>the text of the payslip tables does not touch the lines of the tables (PAY-15, TEST-7),</li>
 * <li>no head word of the salary table breaks (VAL-11),</li>
 * <li>the payslip hourly rate, monthly hours and reference salary have a JSON key and a tag (PAY-11),</li>
 * <li>the main methods of the generators write each evaluation XML file to the xmlEval folder, with the name of its
 * XML file,</li>
 * <li>the amounts and the upper and lower case of the text do not depend on the default locale of the JVM.</li>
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
    // The text and the tag of a word
    private static final Pattern WORD_TAG = Pattern.compile("gedi_type=\"ocrx_word\" [^>]*contents=\"([^\"]*)\" "
            + "correctclass=\"([^\"]*)\"");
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
    public void pdfiumChangesOnlyTheImageAlsoForDocumentsMadeAtTheSameTime() throws Exception {
        requireBundle();
        assumeTrue("PDFium is not available", PageImage.pdfiumAvailable());
        int count = 12;
        Type[] types = Type.values();
        List<byte[]> oneByOne = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Type type = types[i % types.length];
            Path pdfbox = folder("pdfbox_" + i);
            Path pdfium = folder("pdfium_" + i);
            Output expected = generate(type, 100 + i, pdfbox, Renderer.PDFBOX);
            // The XML and the JSON come from the layout and the PDF, not from the renderer
            assertEquals(type + " " + i, expected, generate(type, 100 + i, pdfium, Renderer.PDFIUM));
            // The image has the XML page size, also for a receipt, which shows the crop box of the page
            Matcher page = PAGE_SIZE.matcher(expected.xml());
            assertTrue(page.find());
            for (Path folder : List.of(pdfbox, pdfium)) {
                BufferedImage image = ImageIO.read(folder.resolve("d.jpg").toFile());
                assertEquals(folder + " width", Integer.parseInt(page.group(1)), image.getWidth());
                assertEquals(folder + " height", Integer.parseInt(page.group(2)), image.getHeight());
            }
            oneByOne.add(Files.readAllBytes(pdfium.resolve("d.jpg")));
        }
        // PDFium is not thread-safe. Thus, the documents that threads make at the same time must have the images of
        // the documents made one by one.
        ExecutorService threads = Executors.newFixedThreadPool(6);
        try {
            List<Future<Path>> results = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                int n = i;
                Path folder = folder("pdfium_same_time_" + n);
                results.add(threads.submit(() -> {
                    generate(types[n % types.length], 100 + n, folder, Renderer.PDFIUM);
                    return folder.resolve("d.jpg");
                }));
            }
            for (int i = 0; i < count; i++) {
                assertArrayEquals("document " + i, oneByOne.get(i),
                        Files.readAllBytes(results.get(i).get(5, TimeUnit.MINUTES)));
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
                folder.resolve("d.pdf"), folder.resolve("d.xml"), folder.resolve("d.jpg"), folder.resolve("d.json"),
                Renderer.PDFBOX);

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
    public void amountsAndLetterCaseDoNotDependOnTheDefaultLocale() throws Exception {
        requireBundle();
        // The pages, the JSON files and the validator use a decimal point. Before the fix, the amounts of the invoices
        // and of the receipts used the default locale of the JVM, thus a French or a Turkish locale made "12,50". The
        // upper case and the lower case also used it: in Turkish, "i" becomes "İ" and "I" becomes "ı". Thus the
        // Cdiscount e-mail of the client "IRIS Dupont" was not "iris@gmail.com", and the receipt did not show the
        // company "Digital Imports" as "DIGITAL IMPORTS".
        Locale locale = Locale.getDefault();
        Locale format = Locale.getDefault(Locale.Category.FORMAT);
        Locale display = Locale.getDefault(Locale.Category.DISPLAY);
        // An amount of a JSON file or a word of an XML file, with a decimal point or with a decimal comma
        Pattern point = Pattern.compile("\"-?\\d+\\.\\d{2}%?\"");
        Pattern comma = Pattern.compile("\"-?\\d+,\\d{2}%?\"");
        for (Locale test : List.of(Locale.FRANCE, Locale.forLanguageTag("tr-TR"))) {
            Path folder = folder("locale_" + test);
            Locale.setDefault(test);
            try {
                for (int seed = 1; seed <= 3; seed++) {
                    String stem = "invoice_Cdiscount_" + seed;
                    InvoiceModel invoice = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
                    invoice.getClient().setBillingName("IRIS Dupont");
                    InvoiceGenerator.getInstance().generateInvoice(INVOICE_LAYOUTS.get(Type.CDISCOUNT), invoice,
                            folder.resolve(stem + ".pdf"), folder.resolve(stem + ".xml"), folder.resolve(stem + ".jpg"),
                            folder.resolve(stem + ".json"), Renderer.PDFBOX);
                    stem = "receipt_" + seed;
                    ReceiptModel receipt = new ReceiptModel.Generator().generate(GenerationContext.generate(seed, NOW));
                    receipt.getCompany().setName("Digital Imports");
                    ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(), receipt,
                            folder.resolve(stem + ".pdf"), folder.resolve(stem + ".xml"), folder.resolve(stem + ".jpg"),
                            folder.resolve(stem + ".json"), null, Renderer.PDFBOX);
                    stem = "payslip_" + seed;
                    PayslipModel payslip = new PayslipModel.Generator().generate(GenerationContext.generate(seed, NOW));
                    PayslipGenerator.getInstance().generatePayslip(new GenericPayslipLayout(), payslip,
                            folder.resolve(stem + ".pdf"), folder.resolve(stem + ".xml"), folder.resolve(stem + ".jpg"),
                            folder.resolve(stem + ".json"), null, Renderer.PDFBOX);
                }
            } finally {
                Locale.setDefault(locale);
                Locale.setDefault(Locale.Category.FORMAT, format);
                Locale.setDefault(Locale.Category.DISPLAY, display);
            }
            try (Stream<Path> files = Files.list(folder)) {
                for (Path file : files.filter(f -> f.toString().matches(".*\\.(json|xml)")).sorted().toList()) {
                    String text = Files.readString(file);
                    String where = test + ", " + file.getFileName();
                    Matcher wrong = comma.matcher(text);
                    boolean found = wrong.find();
                    assertFalse(where + ": " + (found ? wrong.group() : ""), found);
                    assertTrue(where + " has no amount", point.matcher(text).find());
                    if (file.getFileName().toString().startsWith("invoice") && file.toString().endsWith(".xml")) {
                        assertTrue(where, text.contains("contents=\"iris@gmail.com\""));
                    }
                    if (file.getFileName().toString().startsWith("receipt") && file.toString().endsWith(".xml")) {
                        assertTrue(where, text.contains("contents=\"DIGITAL\"")
                                && text.contains("contents=\"IMPORTS\""));
                    }
                }
            }
            // Rule 5 compares the amounts of the pages and of the JSON files
            OutputValidator.Report report = OutputValidator.validate(folder);
            assertEquals(9, report.documents());
            for (String type : OutputValidator.TYPES) {
                assertEquals(test + ", " + type, List.of(), report.violations(OutputValidator.Rule.MONEY, type));
            }
        }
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
    public void invoicesOfEachLayoutHaveTheirTextInThePageAndApart() throws Exception {
        requireBundle();
        // Before the fix (06651bd), 147 of 400 random invoices had text over text, a signature, a logo or a barcode
        // over text, and some invoices had text past the page edge (VAL-7, VAL-10). Fixed seeds lose their layout form
        // when the random draws change (TEST-3). Thus the test lays out the seeds 1 to 30 of each layout.
        Path folder = folder("overlaps");
        for (InvoiceLayout layout : List.of(new AmazonLayout(), new BDmobilierLayout(), new CdiscountLayout(),
                new NatureDecouvertesLayout(), new DartyLayout(), new LDLCLayout(), new MACOMPLayout(),
                new MaterielnetLayout())) {
            for (long seed = 1; seed <= 30; seed++) {
                String stem = "invoice_" + layout.name().replaceAll("[^A-Za-z0-9]", "") + "_" + seed;
                InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
                Files.writeString(folder.resolve(stem + ".xml"), layOutInvoice(layout, model));
            }
        }
        OutputValidator.Report report = OutputValidator.validate(folder);
        assertEquals(240, report.documents());
        assertEquals(List.of(), report.violations(OutputValidator.Rule.IN_PAGE, "invoice"));
        assertEquals(List.of(), report.violations(OutputValidator.Rule.NO_OVERLAP, "invoice"));
        // Before the fix, LDLC drew the comma after the website as a word of its own, with no gap: OCR reads one word
        // (TEST-4, rule 3d). 375 of 400 LDLC invoices had it.
        assertEquals(List.of(), report.violations(OutputValidator.Rule.WORD_GAP, "invoice"));
    }

    @Test
    public void amazonBottomBlocksStayBelowALongBody() throws Exception {
        requireBundle();
        // Product names of 100 characters make long product tables. In the bundle, 0.3 % of the names are longer than
        // 80 characters. Amazon draws the signature, the note and the bottom logo at fixed places. Before the fix, a
        // long table went over them (VAL-7). The wider table columns of VAL-13 make some tables longer.
        Path folder = folder("amazon_long");
        String name = "Stainless steel kitchen storage containers with lids ".repeat(2).substring(0, 100);
        for (long seed = 1; seed <= 100; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            for (Product product : model.getProductContainer().getProducts()) {
                product.setName(name);
            }
            Files.writeString(folder.resolve("invoice_Amazon_" + seed + ".xml"),
                    layOutInvoice(new AmazonLayout(), model));
        }
        OutputValidator.Report report = OutputValidator.validate(folder);
        assertEquals(List.of(), report.violations(OutputValidator.Rule.NO_OVERLAP, "invoice"));
        assertEquals(List.of(), report.violations(OutputValidator.Rule.IN_PAGE, "invoice"));
    }

    @Test
    public void cdiscountDrawsNoShippingBoxWithoutAShippingName() throws Exception {
        requireBundle();
        // Before the fix, Cdiscount drew an empty bordered box when the client had no shipping name (VAL-14). The
        // border of each address box is a rectangle of 227 pt width.
        int with = 0;
        int without = 0;
        for (long seed = 1; with < 3 || without < 3; seed++) {
            assertTrue("fewer than 3 clients without a shipping name in " + seed + " seeds", seed <= 300);
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            boolean shipping = !model.getClient().getShippingName().isEmpty();
            try (PDDocument document = new PDDocument()) {
                XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(new StringWriter());
                model.getContext().runLayout(() -> new CdiscountLayout().buildInvoice(model, document, writer,
                        new InvoiceAnnotModel(true)));
                long boxes = TextMeasurementTest.operands(document.getPage(0), "re").stream()
                        .filter(rectangle -> rectangle[2] == 227).count();
                assertEquals("seed " + seed, shipping ? 2 : 1, boxes);
            }
            with += shipping ? 1 : 0;
            without += shipping ? 0 : 1;
        }
    }

    @Test
    public void layoutThatFailsClosesItsContentStream() throws Exception {
        requireBundle();
        // The XML writer fails at the fifth zone. The layouts write their zones while their content stream is open.
        // Before the fix, the content stream stayed open when the layout failed (STAB-6).
        List<InvoiceLayout> invoices = List.of(new AmazonLayout(), new BDmobilierLayout(), new CdiscountLayout(),
                new NatureDecouvertesLayout(), new DartyLayout(), new LDLCLayout(), new MACOMPLayout(),
                new MaterielnetLayout());
        for (int i = 0; i <= invoices.size() + 1; i++) {
            GenerationContext ctx = GenerationContext.generate(i, NOW);
            PDDocument document = new PDDocument();
            XMLStreamWriter writer = failingWriter(5);
            String name;
            GenerationContext.Step layout;
            if (i < invoices.size()) {
                InvoiceLayout invoice = invoices.get(i);
                InvoiceModel model = new InvoiceModel.Generator().generate(ctx);
                name = invoice.name();
                layout = () -> invoice.buildInvoice(model, document, writer, new InvoiceAnnotModel(true));
            } else if (i == invoices.size()) {
                PayslipModel model = new PayslipModel.Generator().generate(ctx);
                name = "payslip";
                layout = () -> new GenericPayslipLayout().builtPayslip(model, document, writer, null,
                        new PayslipAnnotModel());
            } else {
                ReceiptModel model = new ReceiptModel.Generator().generate(ctx);
                name = "receipt";
                layout = () -> new GenericReceiptLayout().builtReceipt(model, document, writer, null,
                        new ReceiptAnnotModel());
            }
            try (document) {
                Exception failure = assertThrows(name, Exception.class, () -> ctx.runLayout(layout));
                assertEquals(name, "simulated failure", failure.getMessage());
                // getContents fails while the content stream is open
                assertTrue(name, document.getPage(0).getContents().readAllBytes().length > 0);
            }
        }
    }

    // An XML writer that throws at the zone with the number failAt
    private static XMLStreamWriter failingWriter(int failAt) throws Exception {
        XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(new StringWriter());
        int[] zones = {0};
        return (XMLStreamWriter) Proxy.newProxyInstance(XMLStreamWriter.class.getClassLoader(),
                new Class<?>[] {XMLStreamWriter.class}, (proxy, method, args) -> {
                    if (method.getName().equals("writeStartElement") && "DL_ZONE".equals(args[args.length - 1])
                            && ++zones[0] == failAt) {
                        throw new XMLStreamException("simulated failure");
                    }
                    return method.invoke(writer, args);
                });
    }

    @Test
    public void sharedFontsKeepTheirCachesWhileDocumentsAreMade() throws Exception {
        requireBundle();
        // The documents that the threads make at the same time share the standard fonts. A PDType1Font keeps the
        // encoded characters in a HashMap, which is not thread-safe. Before the fix, the maps of the shared fonts got
        // new entries while the documents were made (STAB-9).
        List<PDType1Font> fonts = List.of(StandardFonts.HELVETICA, StandardFonts.HELVETICA_BOLD,
                StandardFonts.HELVETICA_OBLIQUE, StandardFonts.COURIER, StandardFonts.COURIER_BOLD,
                StandardFonts.COURIER_OBLIQUE, StandardFonts.TIMES_ROMAN, StandardFonts.TIMES_BOLD,
                StandardFonts.TIMES_ITALIC);
        Field bytes = PDType1Font.class.getDeclaredField("codeToBytesMap");
        Field widths = PDFont.class.getDeclaredField("codeToWidthMap");
        bytes.setAccessible(true);
        widths.setAccessible(true);
        List<Integer> before = new ArrayList<>();
        for (PDType1Font font : fonts) {
            before.add(((Map<?, ?>) bytes.get(font)).size());
            before.add(((Map<?, ?>) widths.get(font)).size());
        }
        // Receipts use the standard fonts. The text of all the characters of the Basic Multilingual Plane goes through
        // the filter of the text boxes, and the shown characters are measured.
        for (long seed = 1; seed <= 3; seed++) {
            layOutReceipt(new ReceiptModel.Generator().generate(GenerationContext.generate(seed, NOW)));
        }
        StringBuilder all = new StringBuilder();
        for (char c = 1; c < Character.MAX_VALUE; c++) {
            if (!Character.isSurrogate(c)) {
                all.append(c);
            }
        }
        for (PDType1Font font : fonts) {
            font.getStringWidth(VerifCharEncoding.shownText(all.toString(), font));
        }
        List<Integer> after = new ArrayList<>();
        for (PDType1Font font : fonts) {
            after.add(((Map<?, ?>) bytes.get(font)).size());
            after.add(((Map<?, ?>) widths.get(font)).size());
        }
        // the number of entries of the two maps of each font
        assertEquals(before, after);
    }

    @Test
    public void ssdTotalsShowTheTaxRateOfTheInvoice() throws Exception {
        requireBundle();
        // The products have tax rates from 0 % to 20 %. Before the fix, the totals of the SSD layout (tests only) showed
        // the tax rate of the first product as the tax rate of the invoice.
        int checked = 0;
        for (long seed = 1; checked < 3; seed++) {
            assertTrue("fewer than 3 invoices with mixed tax rates in " + seed + " seeds", seed <= 100);
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            ProductContainer products = model.getProductContainer();
            if (products.getProducts().get(0).getFmtTaxRate().equals(products.getFmtTotalTaxRate())) {
                continue;
            }
            StringWriter xml = new StringWriter();
            XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(xml);
            XMLStreamWriter evaluation = XMLOutputFactory.newInstance().createXMLStreamWriter(new StringWriter());
            try (PDDocument document = new PDDocument()) {
                model.getContext().runLayout(() -> new InvoiceSSDLayout().builtSSD(model, document, writer, evaluation));
            }
            writer.close();
            // The tax rate of the totals is the only word with the tag TXR
            List<String> rates = new ArrayList<>();
            Matcher word = WORD_TAG.matcher(xml.toString());
            while (word.find()) {
                if (word.group(2).equals("TXR")) {
                    rates.add(word.group(1));
                }
            }
            assertEquals("seed " + seed, List.of(products.getFmtTotalTaxRate()), rates);
            checked++;
        }
    }

    @Test
    public void materielnetDeliveryLineTagsTheCompanyName() throws Exception {
        requireBundle();
        InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(1, NOW));
        model.getCompany().setName("Gulf Trading LLC");
        List<String> words = new ArrayList<>();
        Matcher word = WORD_TAG.matcher(layOutInvoice(new MaterielnetLayout(), model));
        while (word.find()) {
            words.add(word.group(1) + "/" + word.group(2));
        }
        // Before the fix, the line was "Delivery byGulf Trading LLC": no space after "by", and no tag on the name
        int at = IntStream.range(0, words.size() - 1).filter(i -> words.get(i).equals("Delivery/undefined")
                && words.get(i + 1).startsWith("by")).findFirst().orElseThrow();
        assertEquals(List.of("Delivery/undefined", "by/undefined", "Gulf/SN", "Trading/SN", "LLC/SN"),
                words.subList(at, at + 5));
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
        // The SSD generator (tests only) had the same open streams (STAB-6)
        InvoiceSSDLayout ssd = new InvoiceSSDLayout() {
            @Override
            public void builtSSD(Model model, PDDocument document, XMLStreamWriter writer, XMLStreamWriter writerEval)
                    throws Exception {
                documents.add(document);
                throw failure;
            }
        };
        GenerationContext ctx = GenerationContext.generate(1, NOW);
        List<ThrowingRunnable> generations = List.of(
                () -> InvoiceGenerator.getInstance().generateInvoice(invoice, new InvoiceModel.Generator()
                        .generate(ctx), folder.resolve("i.pdf"), folder.resolve("i.xml"), folder.resolve("i.jpg"),
                        folder.resolve("i.json"), Renderer.PDFBOX),
                () -> PayslipGenerator.getInstance().generatePayslip(payslip, new PayslipModel.Generator()
                        .generate(ctx), folder.resolve("p.pdf"), folder.resolve("p.xml"), folder.resolve("p.jpg"),
                        folder.resolve("p.json"), folder.resolve("p_eval.xml"), Renderer.PDFBOX),
                () -> ReceiptGenerator.getInstance().generateReceipt(receipt, new ReceiptModel.Generator()
                        .generate(ctx), folder.resolve("r.pdf"), folder.resolve("r.xml"), folder.resolve("r.jpg"),
                        folder.resolve("r.json"), folder.resolve("r_eval.xml"), Renderer.PDFBOX),
                () -> InvoiceSSDGenerator.getInstance().generateInvoice(ssd, new InvoiceModel.Generator()
                        .generate(ctx), folder.resolve("s.pdf"), folder.resolve("s.xml"), folder.resolve("s.jpg"),
                        folder.resolve("s_eval.xml")));
        for (ThrowingRunnable generation : generations) {
            assertSame(failure, assertThrows(Exception.class, generation));
        }
        assertEquals("open files", List.of(), openFilesIn(folder));
        assertEquals(4, documents.size());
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
            Files.writeString(folder.resolve("payslip_" + seed + ".xml"), xmlFile(layOutPayslip(seed).xml()));
        }
        OutputValidator.Report report = OutputValidator.validate(folder);
        // Before the fix, a long salary table pushed the last lines past the page bottom, and a label and its value in
        // a column of the employee table went into the next column (PAY-5)
        assertEquals(List.of(), report.violations(OutputValidator.Rule.IN_PAGE, "payslip"));
        assertEquals(List.of(), report.violations(OutputValidator.Rule.NO_OVERLAP, "payslip"));
        // Before the fix, the cells of the salary table had no padding, and a value that filled its column touched
        // the value in the next column, for example a base of 2164.34 and the rate after it (PAY-14)
        assertEquals(List.of(), report.violations(OutputValidator.Rule.WORD_GAP, "payslip"));
    }

    @Test
    public void payslipTableTextDoesNotTouchTheTableLines() throws Exception {
        requireBundle();
        // The case: each value of the employee information has descenders, in Helvetica, whose descenders go down to
        // 0.05 pt above the bottom of the font box. The labels and the amounts of the seed do not change the case.
        GenerationContext ctx = GenerationContext.generate(1, NOW);
        PayslipModel model = new PayslipModel.Generator().generate(ctx);
        String v = "gypsy";
        model.setEmployeeInformation(new EmployeeInformation(v, v, v, v, v, v, v, v, v, v, v, v, v, v, v, v, v, v, v,
                v, NOW.toLocalDate(), v, ctx.getRandom()));
        PDFont font = StandardFonts.HELVETICA_OBLIQUE;
        PDFont bold = StandardFonts.HELVETICA_BOLD;
        PayslipAnnotModel annot = new PayslipAnnotModel();
        EmployeeInfoPayslipBox employee = new EmployeeInfoPayslipBox(font, bold, 9.5f, model, annot);
        SumUpSalaryPayslipBox sumUp = new SumUpSalaryPayslipBox(font, bold, 9.5f, model, annot);
        LeaveInfoPayslipBox leave = new LeaveInfoPayslipBox(font, bold, 9.5f, model);
        // The tables that draw lines. In the layout, the employee tables 7 and 8 are directly below a text, and the
        // other tables are below a space.
        List<ElementBox> tables = List.of(employee.getEmployeeInformationTable7(),
                employee.getEmployeeInformationTable8(), sumUp.getSumUpSalaryTable1(), sumUp.getSumUpSalaryTable2(),
                leave.getLeaveInformationTable4());
        Path folder = folder("payslip_tables");
        for (int i = 0; i < tables.size(); i++) {
            VerticalContainer page = new VerticalContainer(0, 0, 0);
            if (i < 2) {
                page.addElement(new SimpleTextBox(font, 9.5f, 0, 0, v));
            }
            page.addElement(tables.get(i));
            page.translate(30, 800);
            OutputValidatorTest.writePage(folder.resolve("payslip_" + i), page::build);
        }
        OutputValidator.Report report = OutputValidator.validate(folder);
        // Before the fix, the first letter of each cell was on the line at the left of its column (PAY-15)
        assertEquals(List.of(), report.violations(OutputValidator.Rule.ON_LINE, "payslip"));
        // Before the fix, the descenders of a row touched the line below the row, and the top line of the tables 7 and
        // 8 touched the descenders of the text above the table (TEST-7)
        assertEquals(List.of(), report.violations(OutputValidator.Rule.ON_OTHER_LINE, "payslip"));
    }

    @Test
    public void employeeTable8HeadsAreLabelsAndItsCellsAreModelValues() throws Exception {
        // Each value of the employee information is a different word. Thus the test can find the values on the page.
        String[] v = IntStream.range(0, 21).mapToObj(i -> "value" + i).toArray(String[]::new);
        GenerationContext ctx = GenerationContext.generate(1, NOW);
        EmployeeInformation info = new EmployeeInformation(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8],
                v[9], v[10], v[11], v[12], v[13], v[14], v[15], v[16], v[17], v[18], v[19], NOW.toLocalDate(), v[20],
                ctx.getRandom());
        PayslipModel model = new PayslipModel(ctx);
        model.setEmployeeInformation(info);
        EmployeeInfoPayslipBox employee = new EmployeeInfoPayslipBox(StandardFonts.HELVETICA_OBLIQUE,
                StandardFonts.HELVETICA_BOLD, 9.5f, model, new PayslipAnnotModel());
        List<String> words = wordsOf(employee.getEmployeeInformationTable8());
        // The row of the heads comes first, then the row of the cells. Before the fix, the last cell was a random
        // number from 0 to 34.
        List<String> cells = List.of(info.getMincoef(), info.getSocialSecurityNumber(), info.getEmployment(),
                info.getEchelon(), info.getTimetable(), info.getHourlyRate());
        assertEquals(cells, words.subList(words.size() - cells.size(), words.size()));
        // Before the fix, the head of the job column was the category of the job, which is a value
        for (String head : words.subList(0, words.size() - cells.size())) {
            assertFalse(head + " is a value", List.of(v).contains(head));
        }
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

    @Test
    public void leaveTableWordsDoNotBreak() throws Exception {
        // The leave tables use the italic font of the font family of the payslip
        for (PDFont font : List.of(StandardFonts.HELVETICA_OBLIQUE, StandardFonts.COURIER_OBLIQUE,
                StandardFonts.TIMES_ITALIC)) {
            // The index i gives the label i of each label list, or the last label of a shorter list. The lists have
            // less than 10 labels.
            for (int i = 0; i < 10; i++) {
                int index = i;
                Random labelIndex = new Random() {
                    @Override
                    public int nextInt(int bound) {
                        return Math.min(index, bound - 1);
                    }
                };
                LeaveInformation info = new LeaveInformation(NOW.toLocalDate(), new int[] {33, 21, 12},
                        new int[] {30, 10, 20}, labelIndex);
                PayslipModel model = new PayslipModel(GenerationContext.generate(1, NOW));
                model.setLeaveInformation(info);
                LeaveInfoPayslipBox leave = new LeaveInfoPayslipBox(font, font, 9.5f, model);
                List<String> earned = List.of(info.getAquisLabel().split(" "));
                List<String> taken = List.of(info.getPrisLabel().split(" "));
                List<String> balance = List.of(info.getSoldeLabel().split(" "));
                // Table 2: the heads, then one row for each label, with the values of the years N-1 and N. Before
                // the fix, the row label "Remaining" broke in Courier: "Remainin" and "g".
                List<String> table2 = new ArrayList<>(List.of("Leave", "N-1", "Leave", "N"));
                table2.addAll(earned);
                table2.addAll(List.of("33", "30"));
                table2.addAll(taken);
                table2.addAll(List.of("21", "10"));
                table2.addAll(balance);
                table2.addAll(List.of("12", "20"));
                assertEquals(font.getName(), table2, wordsOf(leave.getLeaveInformationTable2()));
                // Tables 3 and 4: the heads, then the rows EARNED and CURRENT. Before the fix, a head word that was
                // wider than its column of 30 pt broke, for example "Remai" and "ning".
                List<String> table34 = new ArrayList<>(List.of("Paid", "leave"));
                table34.addAll(earned);
                table34.addAll(taken);
                table34.addAll(balance);
                table34.addAll(List.of("EARNED", "33", "21", "12", "CURRENT", "30", "10", "20"));
                assertEquals(font.getName(), table34, wordsOf(leave.getLeaveInformationTable3()));
                assertEquals(font.getName(), table34, wordsOf(leave.getLeaveInformationTable4()));
            }
        }
    }

    @Test
    public void longJobWordsDoNotBreakInTheEmployeeTables() throws Exception {
        // "Psychotherapist" (85.5 pt in Courier) is the widest job word that the job column of each table holds in
        // each font: in Courier, the column of table 4 leaves 86.5 pt for the value. The widest job word,
        // "Translator-interpreter" (125.4 pt in Courier), is wider than the job columns of tables 3 to 6 in Courier.
        for (PDFont font : List.of(StandardFonts.HELVETICA_OBLIQUE, StandardFonts.COURIER_OBLIQUE,
                StandardFonts.TIMES_ITALIC)) {
            for (String job : List.of("Psychotherapist", "Senior government administrator", "Administrative officer",
                    "Translator-interpreter")) {
                String v = "value";
                GenerationContext ctx = GenerationContext.generate(1, NOW);
                PayslipModel model = new PayslipModel(ctx);
                model.setEmployeeInformation(new EmployeeInformation(v, v, v, v, v, job, v, v, v, v, v, v, v, v, v, v,
                        v, v, v, v, NOW.toLocalDate(), v, ctx.getRandom()));
                EmployeeInfoPayslipBox employee = new EmployeeInfoPayslipBox(font, font, 9.5f, model,
                        new PayslipAnnotModel());
                List<ElementBox> tables = new ArrayList<>(List.of(employee.getEmployeeInformationTable1(),
                        employee.getEmployeeInformationTable2(), employee.getEmployeeInformationTable7()));
                if (font != StandardFonts.COURIER_OBLIQUE || !job.equals("Translator-interpreter")) {
                    tables.addAll(List.of(employee.getEmployeeInformationTable3(),
                            employee.getEmployeeInformationTable4(), employee.getEmployeeInformationTable5(),
                            employee.getEmployeeInformationTable6()));
                }
                for (ElementBox table : tables) {
                    List<String> words = wordsOf(table);
                    // Before the fix, the value had 100 pt minus the width of the label, for example 69.5 pt in
                    // Courier. Thus "Psychotherapist" broke in Courier, and "Translator-interpreter" in each font.
                    assertTrue(font.getName() + ": " + words,
                            Collections.indexOfSubList(words, List.of(job.split(" "))) >= 0);
                }
            }
        }
    }

    @Test
    public void payslipHourlyRateHoursAndReferenceSalaryHaveAJsonKeyAndATag() throws Exception {
        requireBundle();
        // The JSON key in "employee" and the tag of each value
        Map<String, String> tags = Map.of("hourly_rate", "HR", "monthly_hours", "MH", "reference_salary", "RS");
        Set<String> shown = new TreeSet<>();
        for (int seed = 0; seed < 200; seed++) {
            LaidOutPayslip payslip = layOutPayslip(seed);
            EmployeeInformation info = payslip.model().getEmployeeInformation();
            Map<String, String> values = Map.of("hourly_rate", info.getHourlyRate(), "monthly_hours",
                    info.getTimetable(), "reference_salary", info.getMonthlyPayRef());
            JsonObject employee = new Gson().toJsonTree(payslip.annot()).getAsJsonObject().getAsJsonObject("employee");
            List<String[]> words = new ArrayList<>();
            Matcher word = WORD_TAG.matcher(payslip.xml());
            while (word.find()) {
                words.add(new String[] {word.group(1), word.group(2)});
            }
            for (Map.Entry<String, String> key : tags.entrySet()) {
                String value = values.get(key.getKey());
                boolean tagged = false;
                for (String[] w : words) {
                    // Before the fix, the words of the three values had the tag undefined, and the JSON had no key for
                    // them (PAY-11). The salary table shows the hours and the hourly rate with the class of the column.
                    if (w[0].equals(value)) {
                        assertNotEquals("seed " + seed + ": " + key.getKey() + " " + value, "undefined", w[1]);
                    }
                    if (w[1].equals(key.getValue())) {
                        assertEquals("seed " + seed + ": a word with the tag " + key.getValue(), value, w[0]);
                        tagged = true;
                    }
                }
                // The JSON has the value when the page shows it
                assertEquals("seed " + seed + ": " + key.getKey(), tagged ? value : null,
                        employee.has(key.getKey()) ? employee.get(key.getKey()).getAsString() : null);
                if (tagged) {
                    shown.add(key.getKey());
                }
            }
        }
        assertEquals(tags.keySet(), shown);
    }

    @Test
    public void mainMethodsWriteTheEvaluationXmlToTheXmlEvalFolder() throws Exception {
        requireBundle();
        // Before the fix, PayslipGenerator.main wrote the XML file and the evaluation XML file to one path.
        // ReceiptGenerator.main wrote the evaluation XML file of document 1 to basic-21.xml, the XML path of document
        // 21. InvoiceSSDGenerator.main wrote it to basicEval-1.jpg.
        String run = "mainPaths" + System.nanoTime();
        PayslipGenerator.main(new String[] {run + "/payslip", "1", "2"});
        ReceiptGenerator.main(new String[] {run + "/receipt", "1", "2"});
        InvoiceSSDGenerator.main(new String[] {run + "/ssd", "1", "2"});
        Path generated = Path.of("target/generated", run);
        Set<String> withJson = Set.of("basic-1.pdf", "basic-1.xml", "basic-1.jpg", "basic-1.json",
                "xmlEval/basic-1.xml");
        assertEquals(withJson, filesIn(generated.resolve("payslip")));
        assertEquals(withJson, filesIn(generated.resolve("receipt")));
        assertEquals(Set.of("basic-1.pdf", "basic-1.xml", "basic-1.jpg", "xmlEval/basic-1.xml"),
                filesIn(generated.resolve("ssd")));
    }

    // The paths of the files in the folder and in its subfolders, from the folder
    private static Set<String> filesIn(Path folder) throws Exception {
        try (Stream<Path> files = Files.walk(folder)) {
            return new HashSet<>(files.filter(Files::isRegularFile).map(file -> folder.relativize(file).toString())
                    .toList());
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

    // The words that the element writes to the XML file of a page, in the order of the build
    private List<String> wordsOf(ElementBox element) throws Exception {
        Path stem = folder("page").resolve("page");
        OutputValidatorTest.writePage(stem, element::build);
        List<String> words = new ArrayList<>();
        Matcher word = WORD_TAG.matcher(Files.readString(Path.of(stem + ".xml")));
        while (word.find()) {
            words.add(word.group(1));
        }
        return words;
    }

    // Makes the layout of the invoice without the image. Gives the text of its XML file.
    static String layOutInvoice(InvoiceLayout layout, InvoiceModel model) throws Exception {
        StringWriter xml = new StringWriter();
        XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(xml);
        try (PDDocument document = new PDDocument()) {
            model.getContext().runLayout(() -> layout.buildInvoice(model, document, writer,
                    new InvoiceAnnotModel(true)));
        }
        writer.close();
        return xmlFile(xml.toString());
    }

    /**
     * Makes the layout of the invoice and writes the files stem.pdf and stem.xml, which the validator reads. Gives the
     * names of the fonts of the page.
     */
    static Set<String> writeInvoice(Path stem, InvoiceLayout layout, InvoiceModel model) throws Exception {
        StringWriter xml = new StringWriter();
        XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(xml);
        Set<String> fonts = new HashSet<>();
        try (PDDocument document = new PDDocument()) {
            model.getContext().runLayout(() -> layout.buildInvoice(model, document, writer,
                    new InvoiceAnnotModel(true)));
            PDResources resources = document.getPage(0).getResources();
            for (COSName name : resources.getFontNames()) {
                fonts.add(resources.getFont(name).getName());
            }
            document.save(stem + ".pdf");
        }
        writer.close();
        Files.writeString(Path.of(stem + ".xml"), xmlFile(xml.toString()));
        return fonts;
    }

    // Makes the layout of the receipt without the image. Gives the text of its XML file.
    static String layOutReceipt(ReceiptModel model) throws Exception {
        StringWriter xml = new StringWriter();
        XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(xml);
        try (PDDocument document = new PDDocument()) {
            model.getContext().runLayout(() -> new GenericReceiptLayout().builtReceipt(model, document, writer, null,
                    new ReceiptAnnotModel()));
        }
        writer.close();
        return xmlFile(xml.toString());
    }

    // The XML file of a page that a layout wrote. The validator reads the date of the XML header.
    private static String xmlFile(String page) {
        return "<GEDI><USER date=\"12/30/2019 15:04\"/><DL_DOCUMENT>" + page + "</DL_DOCUMENT></GEDI>";
    }

    // Makes receipts with the seeds 1 to count, with the file names of the web API. With an eval folder, it also
    // writes the evaluation XML files there.
    private static void generateReceipts(int count, Path folder, Path eval) throws Exception {
        for (int seed = 1; seed <= count; seed++) {
            String stem = "receipt_" + seed;
            ReceiptModel model = new ReceiptModel.Generator().generate(GenerationContext.generate(seed, NOW));
            ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(), model,
                    folder.resolve(stem + ".pdf"), folder.resolve(stem + ".xml"), folder.resolve(stem + ".jpg"),
                    folder.resolve(stem + ".json"), eval == null ? null : eval.resolve(stem + ".xml"), Renderer.PDFBOX);
        }
    }

    // Makes invoices with the seeds 1 to count. The files have the names of the web API, which the validator needs.
    private static void generateInvoices(InvoiceLayout layout, int count, Path folder) throws Exception {
        for (int seed = 1; seed <= count; seed++) {
            String stem = "invoice_" + layout.name() + "_" + seed;
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            InvoiceGenerator.getInstance().generateInvoice(layout, model, folder.resolve(stem + ".pdf"),
                    folder.resolve(stem + ".xml"), folder.resolve(stem + ".jpg"), folder.resolve(stem + ".json"),
                    Renderer.PDFBOX);
        }
    }

    private Path folder(String name) throws Exception {
        Path folder = tmp.getRoot().toPath().resolve(name);
        Files.createDirectories(folder);
        return folder;
    }

    // Makes one document with the files d.pdf, d.xml, d.jpg and d.json in the folder. PDFBox renders the image.
    private static Output generate(Type type, long seed, Path folder) throws Exception {
        return generate(type, seed, folder, Renderer.PDFBOX);
    }

    // Makes one document with the files d.pdf, d.xml, d.jpg and d.json in the folder
    private static Output generate(Type type, long seed, Path folder, Renderer renderer) throws Exception {
        GenerationContext ctx = GenerationContext.generate(seed, NOW);
        Path pdf = folder.resolve("d.pdf");
        Path xml = folder.resolve("d.xml");
        Path jpg = folder.resolve("d.jpg");
        Path json = folder.resolve("d.json");
        switch (type) {
            case PAYSLIP -> PayslipGenerator.getInstance().generatePayslip(new GenericPayslipLayout(),
                    new PayslipModel.Generator().generate(ctx), pdf, xml, jpg, json, null, renderer);
            case RECEIPT -> ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(),
                    new ReceiptModel.Generator().generate(ctx), pdf, xml, jpg, json, null, renderer);
            default -> InvoiceGenerator.getInstance().generateInvoice(INVOICE_LAYOUTS.get(type),
                    new InvoiceModel.Generator().generate(ctx), pdf, xml, jpg, json, renderer);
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
