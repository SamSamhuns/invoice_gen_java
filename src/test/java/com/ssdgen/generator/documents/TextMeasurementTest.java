package com.ssdgen.generator.documents;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.ProductContainer;
import com.ssdgen.generator.documents.data.model.ReceiptModel;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.payment.PaymentInfoBox;
import com.ssdgen.generator.documents.element.product.ProductTableBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.layout.amazon.AmazonLayout;
import com.ssdgen.generator.documents.layout.darty.DartyLayout;
import com.ssdgen.generator.documents.layout.naturedecouvertes.NatureDecouvertesLayout;
import com.ssdgen.generator.documents.layout.receipt.GenericReceiptLayout;
import org.apache.commons.csv.CSVFormat;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.apache.pdfbox.util.Matrix;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.awt.geom.Point2D;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;

/**
 * Regression tests of the text measurement (TODO.md IMP-5): the wrap and the padding (PAY-1), the word boxes (ANN-1,
 * ANN-9), the tags of a text with a label and a value (ANN-3), empty text (STAB-8), rows and boxes that are too wide
 * (STAB-5, VAL-10), receipt columns (RCPT-4) and product table header words (VAL-11). The tests that use the fonts or
 * the data of the resource bundle need the bundle. Without it, JUnit skips them.
 */
public class TextMeasurementTest {

    private static final ZonedDateTime NOW = ZonedDateTime.of(2019, 12, 30, 15, 4, 5, 0, ZoneOffset.UTC);
    private static final float PX_PER_PT = 300f / 72;
    private static final Pattern WORD_ZONE = Pattern.compile("<DL_ZONE gedi_type=\"ocrx_word\" id=\"\\d+\" "
            + "col=\"(-?\\d+)\" row=\"(-?\\d+)\" width=\"(\\d+)\" height=\"(\\d+)\" contents=\"([^\"]*)\" "
            + "correctclass=\"([^\"]*)\"");
    // The regular, bold and italic files of each TrueType family of the bundle
    private static final List<List<String>> TTF_FAMILIES = List.of(
            List.of("Arial.ttf", "Arial Bold.ttf", "Arial Italic.ttf"),
            List.of("Baskerville.ttf", "Baskerville Bold.ttf", "Baskerville Italic.ttf"),
            List.of("Century Gothic.ttf", "Century Gothic Bold.ttf", "Century Gothic Italic.ttf"),
            List.of("Futura.ttf", "Futura Bold.ttf", "Futura Italic.ttf"),
            List.of("Georgia.ttf", "Georgia Bold.ttf", "Georgia Italic.ttf"),
            List.of("Optima.ttf", "Optima Bold.ttf", "Optima Italic.ttf"),
            List.of("Palatino.ttf", "Palatino Bold.ttf", "Palatino Italic.ttf"),
            List.of("Univers.ttf", "UniversBlack.ttf", "Univers Italic.ttf"),
            List.of("Verdana.ttf", "Verdana Bold.ttf", "Verdana Italic.ttf"),
            List.of("bookman old style.ttf", "bookman old style Bold.ttf", "bookman old style Italic.ttf"));
    private static final List<List<PDFont>> STANDARD_FAMILIES = List.of(
            List.of(StandardFonts.HELVETICA, StandardFonts.HELVETICA_BOLD, StandardFonts.HELVETICA_OBLIQUE),
            List.of(StandardFonts.COURIER, StandardFonts.COURIER_BOLD, StandardFonts.COURIER_OBLIQUE),
            List.of(StandardFonts.TIMES_ROMAN, StandardFonts.TIMES_BOLD, StandardFonts.TIMES_ITALIC));

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** A word zone of the XML, in pixels. */
    private record Zone(int col, int row, int width, int height, String contents, String tag) {

        int right() {
            return col + width;
        }
    }

    /** The word zones that an element writes, and the glyphs of the saved page, one character for each glyph. */
    private record Page(List<Zone> zones, List<TextPosition> glyphs, String text) {

        /** The left side of the first PDF glyph of the word, in pixels. */
        float pdfCol(String word) {
            int at = text.indexOf(word);
            assertTrue("no PDF text '" + word + "' in '" + text + "'", at >= 0);
            return glyphs.get(at).getXDirAdj() * PX_PER_PT;
        }
    }

    @Test
    public void paddingAndColumnWidthDoNotWrapTextThatFits() throws Exception {
        for (String text : List.of("Siret / NAF / Siren", "29184", "31/05/2019", "Period")) {
            SimpleTextBox box = new SimpleTextBox(StandardFonts.HELVETICA, 9, 0, 0, text);
            float lineHeight = box.getBBox().getHeight();
            float width = box.getBBox().getWidth();
            box.setPadding(0, 0, 2, 0);
            // Before the fix, the padding wrapped the text again, for example "29184" to 29/18/4
            assertEquals(text, lineHeight, box.getBBox().getHeight(), 0.001);
            assertEquals(text, width + 2, box.getBBox().getWidth(), 0.001);
        }
        // Before the fix, a column 1 pt wider than "Quantity" wrapped it to Quan-/tity
        SimpleTextBox header = new SimpleTextBox(StandardFonts.HELVETICA_BOLD, 8, 0, 0, "Quantity");
        float lineHeight = header.getBBox().getHeight();
        header.setWidth(header.getBBox().getWidth() + 1);
        assertEquals(lineHeight, header.getBBox().getHeight(), 0.001);
        // A long text wraps at spaces, and each line fits. Before the fix, a line of capital letters was too wide.
        String text = "GOODS SOLD ARE NOT RETURNABLE OR EXCHANGEABLE";
        SimpleTextBox footnote = new SimpleTextBox(StandardFonts.HELVETICA, 9, 50, 700, text);
        footnote.setWidth(100);
        List<Zone> zones = build(footnote).zones();
        assertEquals(List.of(text.split(" ")), zones.stream().map(Zone::contents).toList());
        for (Zone z : zones) {
            assertTrue(z.toString(), z.right() <= (50 + 100) * PX_PER_PT + 1);
        }
    }

    @Test
    public void twoSpacesGiveNoEmptyWordZone() throws Exception {
        Page page = build(new SimpleTextBox(StandardFonts.HELVETICA, 20, 50, 700, "Total  12.50"));
        // Before the fix, the two spaces gave a zone with no text and the width 0
        assertEquals(List.of("Total", "12.50"), page.zones().stream().map(Zone::contents).toList());
        assertEquals(page.pdfCol("12.50"), page.zones().get(1).col(), 1.0);
    }

    @Test
    public void labelAndValueInOneTextGetTheirOwnTags() throws Exception {
        List<Part> parts = List.of(new Part("Registered Address for "), new Part("Gulf Trading LLC", EntityTag.SN),
                new Part(", "), new Part("12 Road, Dubai", EntityTag.SA), new Part(" by"), new Part("ACME", EntityTag.SN));
        String text = "Registered Address for Gulf Trading LLC, 12 Road, Dubai byACME";
        // Before the fix, one tag marked all the words of a box, the label words too
        List<Zone> zones = build(new SimpleTextBox(StandardFonts.HELVETICA, 9, 50, 700, parts)).zones();
        assertEquals(List.of("undefined", "undefined", "undefined", "SN", "SN", "SN", "SA", "SA", "SA", "undefined"),
                zones.stream().map(Zone::tag).toList());
        // The parts do not move the text
        List<Zone> plain = build(new SimpleTextBox(StandardFonts.HELVETICA, 9, 50, 700, text)).zones();
        assertEquals(plain.stream().map(Zone::col).toList(), zones.stream().map(Zone::col).toList());
        // A value that wraps to the next line keeps its tag
        SimpleTextBox wrapped = new SimpleTextBox(StandardFonts.HELVETICA, 9, 50, 700,
                List.of(new Part("Invoice No: "), new Part("INV-2019-0042", EntityTag.IN)));
        wrapped.setWidth(70);
        List<Zone> lines = build(wrapped).zones();
        assertEquals(List.of("Invoice", "No:", "INV-2019-0042"), lines.stream().map(Zone::contents).toList());
        assertEquals(List.of("undefined", "undefined", "IN"), lines.stream().map(Zone::tag).toList());
        assertTrue(lines.get(2).row() > lines.get(0).row());
    }

    @Test
    public void wordBoxesAfterALigatureAreAtTheirPdfText() throws Exception {
        requireBundle();
        try (PDDocument document = new PDDocument()) {
            // The GSUB table of Futura Bold has the ligatures fi, fl, ff and ffi
            PDFont futura = HelperCommon.loadFont(document, "Futura Bold.ttf");
            Page page = build(document, new SimpleTextBox(futura, 40, 50, 700, "Oilfield Traffic Products"));
            // Before the fix, the page had ligature glyphs, for example U+FB01 for "fi", and the boxes after them were
            // too far to the right
            assertEquals("Oilfield Traffic Products", page.text());
            for (Zone z : page.zones()) {
                assertEquals(z.contents(), page.pdfCol(z.contents()), z.col(), 1.0);
            }
        }
    }

    @Test
    public void rotatedWordBoxesAreOnTheRotatedText() throws Exception {
        requireBundle();
        Path folder = tmp.newFolder("darty").toPath();
        int words = 0;
        for (long seed = 1; seed <= 2; seed++) {
            String stem = "invoice_Darty_" + seed;
            Path pdf = folder.resolve(stem + ".pdf");
            Path xml = folder.resolve(stem + ".xml");
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            InvoiceGenerator.getInstance().generateInvoice(new DartyLayout(), model, pdf, xml,
                    folder.resolve(stem + ".jpg"), folder.resolve(stem + ".json"));
            List<Zone> zones = zones(Files.readString(xml));
            for (RotatedWord word : rotatedWords(pdf)) {
                Zone z = zones.stream().filter(c -> c.contents().equals(word.text()))
                        .min(Comparator.comparingDouble(c -> Math.abs(c.col() - word.left())
                                + Math.abs(c.row() - word.top())))
                        .orElseThrow(() -> new AssertionError("no zone for the rotated word " + word));
                // Before the fix, one horizontal box had the full rotated text
                String message = word + ", zone " + z;
                assertEquals(message, word.left(), z.col(), 3);
                assertEquals(message, word.right(), z.right(), 3);
                assertEquals(message, word.top(), z.row(), 3);
                assertEquals(message, word.bottom(), z.row() + z.height(), 3);
                words++;
            }
        }
        assertTrue("no rotated text", words > 0);
        // Rule 3b of the validator finds the PDF text of each word box. Before the fix, the rule read rotated text in
        // the coordinates of the text direction, and it found no PDF text for most rotated words.
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.WORD_BOXES,
                "invoice"));
    }

    @Test
    public void emptyTextInASubsetFontSaves() throws Exception {
        requireBundle();
        try (PDDocument document = new PDDocument()) {
            PDFont univers = HelperCommon.loadFont(document, "Univers.ttf");
            // build saves the document. Before the fix, the save failed with "The font has no glyphs".
            build(document, new SimpleTextBox(univers, 9, 50, 700, ""));
        }
    }

    @Test
    public void paymentBoxWithTheLongestCompanyNameFitsInEveryFont() throws Exception {
        requireBundle();
        float x = 50;
        float width = 250;
        for (String name : longestCompanyNames()) {
            for (int family = 0; family < TTF_FAMILIES.size() + STANDARD_FAMILIES.size(); family++) {
                for (boolean tabular : List.of(true, false)) {
                    try (PDDocument document = new PDDocument()) {
                        List<PDFont> fonts = family < TTF_FAMILIES.size()
                                ? List.of(HelperCommon.loadFont(document, TTF_FAMILIES.get(family).get(0)),
                                        HelperCommon.loadFont(document, TTF_FAMILIES.get(family).get(1)),
                                        HelperCommon.loadFont(document, TTF_FAMILIES.get(family).get(2)))
                                : STANDARD_FAMILIES.get(family - TTF_FAMILIES.size());
                        InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(1, NOW));
                        model.getPaymentInfo().setValueAccountName(name);
                        InvoiceAnnotModel annot = new InvoiceAnnotModel(true);
                        annot.setVendor(new InvoiceAnnotModel.Vendor());
                        Map<String, Boolean> proba = new HashMap<>();
                        for (String key : List.of("payment_account_number", "payment_branch_name",
                                "payment_routing_number", "payment_swift_number", "payment_vendor_tax_number",
                                "addresses_bordered")) {
                            proba.put(key, true);
                        }
                        proba.put("vendor_tax_number_top", false);
                        proba.put("payment_address_tabular", tabular);
                        // Before the fix, a table row more than 30 pt too wide threw "Not allowed", and the other
                        // rows went out of the box
                        PaymentInfoBox box = new PaymentInfoBox(fonts.get(0), fonts.get(1), fonts.get(2), 9, 10,
                                width, Color.BLACK, model, annot, proba);
                        box.translate(x, 700);
                        for (Zone z : build(document, box).zones()) {
                            assertTrue(fonts.get(0).getName() + ", table " + tabular + ": " + z,
                                    z.right() <= (x + width) * PX_PER_PT + 1);
                        }
                    }
                }
            }
        }
    }

    @Test
    public void productTableHeaderWordsDoNotBreak() throws Exception {
        requireBundle();
        int headers = 0;
        for (long seed = 1; seed <= 30; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            ProductContainer pc = model.getProductContainer();
            // the header label of each column class, as in ProductTableBox
            Map<String, String> labels = Map.ofEntries(Map.entry("SNHeader", pc.getsnHead()),
                    Map.entry("QtyHeader", pc.getQtyHead()), Map.entry("ItemCodeHeader", pc.getCodeHead()),
                    Map.entry("ItemHeader", pc.getNameHead()), Map.entry("ItemRateHeader", pc.getUPHead()),
                    Map.entry("DiscHeader", pc.getDiscountHead()),
                    Map.entry("DiscRateHeader", pc.getDiscountRateHead()),
                    Map.entry("TaxHeader", pc.getTaxHead()), Map.entry("TaxRateHeader", pc.getTaxRateHead()),
                    Map.entry("SubTotalHeader", pc.getTotalHead()), Map.entry("TotalHeader", pc.getWithTaxTotalHead()));
            Map<String, Boolean> proba = new HashMap<>();
            for (String key : List.of("currency_in_table_items", "table_center_align_items", "table_hdr_black_text",
                    "alternate_table_items_bg_color", "table_footer_multi_row", "table_footer_single_row",
                    "registered_address_info", "total_in_words", "draw_table_vertical_lines")) {
                proba.put(key, false);
            }
            proba.put("currency_in_table_headers", true);
            InvoiceAnnotModel annot = new InvoiceAnnotModel(true);
            annot.setTotal(new InvoiceAnnotModel.Total());
            annot.setItems(new ArrayList<>());
            // A narrow table in a bold font. Before the fix, a column could be narrower than a word of its header, for
            // example QUANTITY, and the word broke between two characters (VAL-11).
            PDFont bold = StandardFonts.HELVETICA_BOLD;
            ProductTableBox table = new ProductTableBox(bold, bold, bold, 8, 8, 400, Color.BLACK, 50, 700, 400, model,
                    annot, proba);
            Map<String, List<String>> cells = new HashMap<>();
            for (Zone z : build(table).zones()) {
                if (z.tag().endsWith("Header")) {
                    // the XML writes "&" as "&amp;", for example in "Item & Description"
                    cells.computeIfAbsent(z.tag(), t -> new ArrayList<>()).add(z.contents().replace("&amp;", "&"));
                }
            }
            // The words of each header cell are the words of its label, and then the currency in brackets
            for (Map.Entry<String, List<String>> cell : cells.entrySet()) {
                String label = String.join(" ", labels.get(cell.getKey()).trim().split("\\s+"));
                String text = String.join(" ", cell.getValue());
                assertTrue("seed " + seed + ": '" + text + "' is not '" + label + "'",
                        text.equalsIgnoreCase(label) || text.equalsIgnoreCase(label + " (" + pc.getCurrency() + ")"));
                headers++;
            }
        }
        assertTrue("no header cells", headers > 0);
    }

    @Test
    public void paymentBoxOnTheRightEndsInThePage() throws Exception {
        requireBundle();
        Path folder = tmp.newFolder("payment").toPath();
        // These seeds put the payment box on the right half of the page, first as a table, then as label and value
        // lines. A change of the random values of the model can move the box: then select new seeds.
        Map<String, InvoiceLayout> layouts = Map.of("Amazon", new AmazonLayout(), "NatureDecouvertes",
                new NatureDecouvertesLayout());
        Map<String, List<Long>> seeds = Map.of("Amazon", List.of(41L, 1L), "NatureDecouvertes", List.of(12L, 14L));
        for (String name : layouts.keySet()) {
            for (long seed : seeds.get(name)) {
                String stem = "invoice_" + name + "_" + seed;
                InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
                model.getPaymentInfo().setValueAccountName("Northern Gulf Investment And Development Authority (ngida)");
                InvoiceGenerator.getInstance().generateInvoice(layouts.get(name), model,
                        folder.resolve(stem + ".pdf"), folder.resolve(stem + ".xml"), folder.resolve(stem + ".jpg"),
                        folder.resolve(stem + ".json"));
                assertTrue(stem + " has no account name on the right half of the page",
                        zones(Files.readString(folder.resolve(stem + ".xml"))).stream()
                                .anyMatch(z -> z.tag().equals("PAName") && z.col() > 1200));
            }
        }
        // Before the fix, the payment box was wider than the space to the right page edge, and the name went past it
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.IN_PAGE, "invoice"));
    }

    @Test
    public void receiptTextStaysInItsColumn() throws Exception {
        requireBundle();
        Path folder = tmp.newFolder("receipt").toPath();
        // These seeds give two columns of receipt information, with the receipt number, the order number and the
        // client reference. A change of the random values of the model can change the columns: then select new seeds.
        for (long seed : List.of(4L, 9L, 33L, 35L)) {
            ReceiptModel model = new ReceiptModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.setFootnotes(List.of("ANY GOODS RETURN PLEASE DO WITHIN 7 DAYS WITH ORIGINAL RECEIPT TQ^^",
                    "GOODS SOLD ARE NOT RETURNABLE ARE NOT RETURNABLE OR EXCHANGEABLE"));
            model.getReference().setValueInvoice("AH-BC-123456-12");
            model.getReference().setValueOrder("CD20170012345");
            model.getReference().setValueClient("AH-BC-123-12");
            String stem = "receipt_" + seed;
            ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(), model,
                    folder.resolve(stem + ".pdf"), folder.resolve(stem + ".xml"), folder.resolve(stem + ".jpg"),
                    folder.resolve(stem + ".json"), null);
        }
        OutputValidator.Report report = OutputValidator.validate(folder);
        // Before the fix, the footnotes started left of the page, and a long reference went into the next column
        assertEquals(List.of(), report.violations(OutputValidator.Rule.IN_PAGE, "receipt"));
        assertEquals(List.of(), report.violations(OutputValidator.Rule.NO_OVERLAP, "receipt"));
    }

    private static Page build(ElementBox element) throws Exception {
        try (PDDocument document = new PDDocument()) {
            return build(document, element);
        }
    }

    /** Builds the element on a new page of the document, saves the document and reads its glyphs. */
    private static Page build(PDDocument document, ElementBox element) throws Exception {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        StringWriter xml = new StringWriter();
        XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(xml);
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            GenerationContext.generate(1, NOW).runLayout(() -> element.build(stream, writer));
        }
        writer.close();
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        document.save(pdf);
        List<TextPosition> glyphs = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        try (PDDocument saved = Loader.loadPDF(pdf.toByteArray())) {
            new PDFTextStripper() {
                @Override
                protected void processTextPosition(TextPosition glyph) {
                    for (int i = 0; i < glyph.getUnicode().length(); i++) {
                        glyphs.add(glyph);
                    }
                    text.append(glyph.getUnicode());
                }
            }.getText(saved);
        }
        return new Page(zones(xml.toString()), glyphs, text.toString());
    }

    private static List<Zone> zones(String xml) {
        List<Zone> zones = new ArrayList<>();
        Matcher m = WORD_ZONE.matcher(xml);
        while (m.find()) {
            zones.add(new Zone(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                    Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)), m.group(5), m.group(6)));
        }
        return zones;
    }

    /** A rotated word of the PDF and its page area, in pixels. */
    private record RotatedWord(String text, float left, float right, float top, float bottom) {
    }

    /**
     * The rotated words of the PDF. The area of a word contains the advance and the font box of each glyph, placed
     * with the text matrix of the glyph in the PDF. A word ends at a space and at the end of a text operation.
     */
    private static List<RotatedWord> rotatedWords(Path pdf) throws IOException {
        List<RotatedWord> words = new ArrayList<>();
        try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
            float pageHeight = document.getPage(0).getMediaBox().getHeight();
            List<TextPosition> glyphs = new ArrayList<>();
            List<Integer> runs = new ArrayList<>();
            new PDFTextStripper() {
                private int run;

                @Override
                protected void showText(byte[] string) throws IOException {
                    run++;
                    super.showText(string);
                }

                @Override
                protected void processTextPosition(TextPosition glyph) {
                    Matrix m = glyph.getTextMatrix();
                    if (Math.abs(m.getValue(0, 1)) > Math.abs(m.getValue(0, 0))) {
                        glyphs.add(glyph);
                        runs.add(run);
                    }
                }
            }.getText(document);
            StringBuilder text = new StringBuilder();
            float left = Float.MAX_VALUE, right = -Float.MAX_VALUE, top = Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
            for (int i = 0; i <= glyphs.size(); i++) {
                TextPosition glyph = i < glyphs.size() ? glyphs.get(i) : null;
                boolean space = glyph != null && glyph.getUnicode().isBlank();
                boolean newRun = glyph == null || (i > 0 && !runs.get(i).equals(runs.get(i - 1)));
                if ((space || newRun) && !text.isEmpty()) {
                    words.add(new RotatedWord(text.toString(), left, right, top, bottom));
                    text.setLength(0);
                    left = Float.MAX_VALUE;
                    right = -Float.MAX_VALUE;
                    top = Float.MAX_VALUE;
                    bottom = -Float.MAX_VALUE;
                }
                if (glyph == null || space) {
                    continue;
                }
                PDRectangle fontBox = glyph.getFont().getFontDescriptor().getFontBoundingBox();
                float advance = glyph.getFont().getWidth(glyph.getCharacterCodes()[0]) / 1000;
                for (float u : new float[] { 0, advance }) {
                    for (float v : new float[] { fontBox.getLowerLeftY() / 1000, fontBox.getUpperRightY() / 1000 }) {
                        Point2D.Float p = glyph.getTextMatrix().transformPoint(u, v);
                        left = Math.min(left, p.x * PX_PER_PT);
                        right = Math.max(right, p.x * PX_PER_PT);
                        top = Math.min(top, (pageHeight - p.y) * PX_PER_PT);
                        bottom = Math.max(bottom, (pageHeight - p.y) * PX_PER_PT);
                    }
                }
                text.append(glyph.getUnicode());
            }
        }
        return words;
    }

    /** The longest company name of each companies file of the bundle. */
    private static List<String> longestCompanyNames() throws IOException {
        List<String> names = new ArrayList<>();
        for (String file : List.of("common/company/companies_ae_en.csv", "common/company/companies_fr.csv")) {
            names.add(HelperCommon.readCsv(file, CSVFormat.newFormat(';').builder().setQuote('"').setHeader()
                    .setSkipHeaderRecord(true).get()).stream().map(r -> r.get("name"))
                    .max(Comparator.comparingInt(String::length)).orElseThrow());
        }
        return names;
    }

    private static void requireBundle() {
        assumeNotNull(TextMeasurementTest.class.getClassLoader().getResource("common"));
    }
}
