package com.ssdgen.generator.documents;

import com.google.gson.Gson;
import com.ssdgen.generator.documents.PageImage.Renderer;
import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.model.Address;
import com.ssdgen.generator.documents.data.model.Company;
import com.ssdgen.generator.documents.data.model.ContactNumber;
import com.ssdgen.generator.documents.data.model.IDNumbers;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.Logo;
import com.ssdgen.generator.documents.data.model.Product;
import com.ssdgen.generator.documents.data.model.ProductContainer;
import com.ssdgen.generator.documents.data.model.ReceiptModel;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.container.HorizontalContainer;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.head.CompanyInfoBox;
import com.ssdgen.generator.documents.element.payment.PaymentInfoBox;
import com.ssdgen.generator.documents.element.product.ProductTableBox;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.layout.amazon.AmazonLayout;
import com.ssdgen.generator.documents.layout.bdmobilier.BDmobilierLayout;
import com.ssdgen.generator.documents.layout.cdiscount.CdiscountLayout;
import com.ssdgen.generator.documents.layout.darty.DartyLayout;
import com.ssdgen.generator.documents.layout.ldlc.LDLCLayout;
import com.ssdgen.generator.documents.layout.macomp.MACOMPLayout;
import com.ssdgen.generator.documents.layout.naturedecouvertes.NatureDecouvertesLayout;
import com.ssdgen.generator.documents.layout.receipt.GenericReceiptLayout;
import org.apache.commons.csv.CSVFormat;
import org.apache.pdfbox.contentstream.operator.Operator;
import org.apache.pdfbox.cos.COSNumber;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdfparser.PDFStreamParser;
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
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;

/**
 * Regression tests of the text measurement: the wrap and the padding, the word boxes, the tags of a text with a label
 * and a value, empty text, rows and boxes that are too wide, receipt columns, the receipt name and order number,
 * product table header words, product table item words, the Nature&Decouvertes totals, line breaks, the Cdiscount
 * payment box at the top, the BDMobilier left column, the Cdiscount vendor box, the LDLC title, the Amazon vendor box,
 * the LDLC note and totals, the BDMobilier title, the Amazon bottom logo, the Darty invoice reference, the
 * Nature&Decouvertes right info lines, the ID numbers of the SSD layout and the borders of containers. The tests that
 * need a layout form find their seeds. The tests of a rare case set the values that make the case, for example a long
 * name or a flat logo, thus the case does not depend on the random draws. The tests that use the fonts or the data of
 * the resource bundle need the bundle. Without it, JUnit skips them.
 * Other tests check the space between the text and the lines of tables, frames and footers, the alignment of the
 * lines of a container, the top text of the Amazon layout, and the rows of the Cdiscount totals table.
 */
public class TextMeasurementTest {

    private static final ZonedDateTime NOW = ZonedDateTime.of(2019, 12, 30, 15, 4, 5, 0, ZoneOffset.UTC);
    private static final float PX_PER_PT = 300f / 72;
    private static final String LONG_NAME = "Northern Gulf Investment And Development Authority (ngida)";
    // The first words of the labels that the receipt tests give to the receipt number, the order number and the client
    // reference. No other word of a receipt has this text.
    private static final Set<String> LABEL_STARTS = Set.of("Receiptref", "Orderref", "Clientref");
    // The tags of the values of the Amazon info lines on the right side: currency, payment terms, due date, number
    private static final Set<String> RIGHT_INFO_TAGS = Set.of("CUR", "PTERM", "DDATE", "IN");
    // The tags of the values of a vendor box: name, address, phone, fax and tax number
    private static final Set<String> VENDOR_TAGS = Set.of("SN", "SA", "SCN", "SFAX", "SVAT");
    // The tags of the values of a payment box: bank name, account name and number, branch name, IBAN, routing number and
    // SWIFT code
    private static final Set<String> PAYMENT_TAGS = Set.of("PBN", "PAName", "PANum", "PBName", "PBNum", "PRNum",
            "PSNum");
    // The tags of the values of the LDLC totals: discount, subtotal, tax rate, tax and total
    private static final Set<String> TOTAL_TAGS = Set.of("TD", "TWTX", "TXR", "TTX", "TA");
    // A logo zone of an XML file: its column, row, width and height in pixels
    private static final Pattern LOGO_ZONE = Pattern.compile("<DL_ZONE gedi_type=\"ocr_carea\" id=\"\\d+\" "
            + "col=\"(\\d+)\" row=\"(\\d+)\" width=\"(\\d+)\" height=\"(\\d+)\" contents=\"logo\"");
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
    public void noteWithALineBreakShowsTwoLines() throws Exception {
        SimpleTextBox note = new SimpleTextBox(StandardFonts.HELVETICA, 7, 50, 700,
                "*This document does not require a signature or \nthe Company's stamp");
        List<Zone> zones = build(note).zones();
        // Before the fix, the filter removed the line break, and the note was one long line
        Zone first = zones.get(0);
        Zone endOfLine1 = zones.stream().filter(z -> z.contents().equals("or")).findFirst().orElseThrow();
        Zone startOfLine2 = zones.stream().filter(z -> z.contents().equals("the")).findFirst().orElseThrow();
        assertEquals(first.row(), endOfLine1.row());
        assertTrue(startOfLine2.row() > endOfLine1.row());
        assertEquals(first.col(), startOfLine2.col());
        float lineHeight = new SimpleTextBox(StandardFonts.HELVETICA, 7, 0, 0, "x").getBBox().getHeight();
        assertEquals(2 * lineHeight, note.getBBox().getHeight(), 0.001);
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
                    folder.resolve(stem + ".jpg"), folder.resolve(stem + ".json"), Renderer.PDFBOX);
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
                        InvoiceAnnotModel annot = new InvoiceAnnotModel();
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
                        PaymentInfoBox box = new PaymentInfoBox(fonts.get(0), fonts.get(1), 9, 10,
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
            Map<String, Boolean> proba = tableFlags();
            proba.put("currency_in_table_headers", true);
            // A narrow table in a bold font. Before the fix, a column could be narrower than a word of its header, for
            // example QUANTITY, and the word broke between two characters.
            ProductTableBox table = narrowTable(model, proba);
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
    public void productTableHeaderWordsDoNotTouchTheColumnLines() throws Exception {
        requireBundle();
        int words = 0;
        for (long seed = 1; seed <= 30; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            Map<String, Boolean> proba = tableFlags();
            proba.put("table_center_align_items", true);
            proba.put("draw_table_vertical_lines", true);
            try (PDDocument document = new PDDocument()) {
                List<Zone> zones = build(document, narrowTable(model, proba)).zones();
                List<float[]> lines = verticalLines(document.getPage(0));
                assertFalse(lines.isEmpty());
                for (Zone z : zones) {
                    if (!z.tag().endsWith("Header")) {
                        continue;
                    }
                    words++;
                    // The column lines are 1 pt wide. Before the fix, a header word that set the width of its column
                    // went over the line 2 pt left of the next column.
                    for (float[] line : lines) {
                        assertTrue("seed " + seed + ": " + z + " touches the line at x = " + line[0],
                                apart(z, line[0]));
                    }
                }
            }
        }
        assertTrue("no header words", words > 0);
    }

    @Test
    public void productTableItemWordsStayInTheirColumns() throws Exception {
        requireBundle();
        int words = 0;
        for (long seed = 1; seed <= 30; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            // The total labels of the tax, the tax rate and the total are one long word. Such a word sets the width of
            // its column, thus it fills its column. Most tables have two of these columns side by side.
            ProductContainer pc = model.getProductContainer();
            String label = "Columntotal";
            ProductContainer labels = new ProductContainer(pc.getCurrency(), pc.getNameHead(), pc.getCodeHead(),
                    pc.getQtyHead(), pc.getQtySuffix(), pc.getUPHead(), pc.getLineTotalHead(), pc.getsnHead(),
                    pc.getTaxHead(), pc.getTaxRateHead(), label, label, pc.getDiscountHead(),
                    pc.getDiscountRateHead(), pc.getDiscountRateTotalHead(), pc.getDiscountTotalHead(),
                    pc.getTotalHead(), pc.getWithTaxTotalHead(), label);
            pc.getProducts().forEach(labels::addProduct);
            model.setProductContainer(labels);
            Map<String, Boolean> proba = tableFlags();
            proba.put("table_center_align_items", true);
            proba.put("draw_table_vertical_lines", true);
            proba.put("table_footer_single_row", true);
            InvoiceAnnotModel annot = new InvoiceAnnotModel();
            try (PDDocument document = new PDDocument()) {
                List<Zone> zones = build(document, narrowTable(model, proba, annot)).zones();
                List<float[]> lines = verticalLines(document.getPage(0));
                // The words of the item values. The XML writes &, <, > and " as entities.
                Set<String> values = new HashSet<>();
                for (InvoiceAnnotModel.Item item : annot.getItems()) {
                    for (String value : Arrays.asList(item.getSerialNumber(), item.getDescription(),
                            item.getItemCode(), item.getQuantity(), item.getUnitPrice(), item.getDiscount(),
                            item.getDiscountRate(), item.getTax(), item.getTaxRate(), item.getSubTotal(),
                            item.getTotal())) {
                        if (value != null) {
                            values.addAll(List.of(value.trim().split("\\s+")));
                        }
                    }
                }
                for (Zone z : zones) {
                    if (!z.tag().endsWith("Item")) {
                        continue;
                    }
                    words++;
                    // Before the fix, an item word that filled its column went over the line 2 pt left of the next
                    // column
                    for (float[] line : lines) {
                        assertTrue("seed " + seed + ": " + z + " touches the line at x = " + line[0],
                                apart(z, line[0]));
                    }
                    // A column is as wide as the widest word of its cells. Before the fix, the padding made more item
                    // codes break between two characters.
                    String word = z.contents().replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">")
                            .replace("&amp;", "&");
                    assertTrue("seed " + seed + ": " + z + " is a part of a word", values.contains(word));
                }
                // The words of one row are 1 pt or more apart. Before the fix, the words of two cells could touch, for
                // example two total labels that fill their columns.
                List<Zone> rows = zones.stream().sorted(Comparator.comparingInt(Zone::row)
                        .thenComparingInt(Zone::col)).toList();
                for (int i = 1; i < rows.size(); i++) {
                    Zone a = rows.get(i - 1);
                    Zone b = rows.get(i);
                    assertTrue("seed " + seed + ": " + a + " and " + b + " touch",
                            a.row() != b.row() || b.col() - a.right() >= OutputValidator.MIN_WORD_GAP_PX);
                }
            }
        }
        assertTrue("no item words", words > 0);
    }

    @Test
    public void natureDecouvertesWordsDoNotTouchTheLinesOfTheTable() throws Exception {
        requireBundle();
        // Before the fix, the total label and the payment means started at x = 340. When the last column was wide,
        // they went over the line left of that column, for example "Payment means: Bank Transfer". The item
        // words of column 0 touched the line at the left edge of the table.
        int moved = 0;
        for (long seed = 1; seed <= 200; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            StringWriter xml = new StringWriter();
            XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(xml);
            List<float[]> lines;
            float pageHeight;
            try (PDDocument document = new PDDocument()) {
                model.getContext().runLayout(() -> new NatureDecouvertesLayout().buildInvoice(model, document, writer,
                        new InvoiceAnnotModel()));
                lines = verticalLines(document.getPage(0));
                pageHeight = document.getPage(0).getMediaBox().getHeight();
            }
            writer.close();
            List<Zone> zones = zones(xml.toString());
            for (Zone z : zones) {
                for (float[] line : lines) {
                    // the part of the word height that the line passes, in pixels
                    float shared = Math.min((pageHeight - line[1]) * PX_PER_PT, z.row() + z.height())
                            - Math.max((pageHeight - line[2]) * PX_PER_PT, z.row());
                    assertTrue("seed " + seed + ": " + z + " touches the line at x = " + line[0],
                            shared <= z.height() / 4f || apart(z, line[0]));
                }
            }
            // The payment means below the table is the lowest text with the tag PMODE. Its line starts left of x = 340
            // when the line before the last column is near.
            int modeRow = zones.stream().filter(z -> z.tag().equals("PMODE")).mapToInt(Zone::row).max().orElse(-1);
            moved += zones.stream().anyMatch(z -> z.row() == modeRow && z.col() < 339 * PX_PER_PT) ? 1 : 0;
        }
        assertTrue("payment means left of x = 340: " + moved, moved > 0);
    }

    @Test
    public void bdmobilierLeftColumnEndsLeftOfTheTableLine() throws Exception {
        requireBundle();
        // The left column always shows the payment type. A payment type of one long word of narrow letters breaks into
        // lines that fill the column. The left line of the product table, the payment box and the totals of the table
        // are at x = 85. Before the fix, the column ended at x = 86, thus a full line ended on the table line, or it
        // touched a word at x = 85.
        for (long seed = 1; seed <= 10; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getPaymentInfo().setValuePaymentType("i".repeat(80));
            List<Zone> type = zones(DocumentGenerationTest.layOutInvoice(new BDmobilierLayout(), model)).stream()
                    .filter(z -> z.tag().equals("PMODE")).toList();
            assertFalse("seed " + seed + ": no payment type", type.isEmpty());
            for (Zone z : type) {
                assertTrue("seed " + seed + ": " + z + " ends right of x = 82", z.right() <= 82 * PX_PER_PT);
            }
        }
    }

    @Test
    public void amazonRightInfoLinesStartRightOfTheVendorBox() throws Exception {
        requireBundle();
        // A company name of short words fills the lines of the vendor box, which is 300 pt wide from x = 25. Thus the
        // box goes past the page middle. Before the fix, the info lines of the right side started at the page middle
        // (x = 297.6), under the box. A tall box with a border then crossed the first word of a line, for example
        // "Invoice" of "Invoice Number".
        int words = 0;
        for (long seed = 1; seed <= 10; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getCompany().setName("Al ".repeat(40).trim());
            List<Zone> zones = zones(DocumentGenerationTest.layOutInvoice(new AmazonLayout(), model));
            // the name lines of the vendor box, from y = 760 down, above the line at y = 650 (row 799)
            int vendorRight = zones.stream().filter(z -> z.tag().equals("SN") && z.row() < 799).mapToInt(Zone::right)
                    .max().orElseThrow();
            // the info lines of the right side: from y = 670 up, below the text at the top (rows 500 to 799)
            Set<Integer> rows = new HashSet<>(zones.stream().filter(z -> RIGHT_INFO_TAGS.contains(z.tag())
                    && z.row() > 500 && z.row() < 799 && z.col() > 250 * PX_PER_PT).map(Zone::row).toList());
            for (Zone z : zones) {
                if (rows.contains(z.row()) && z.col() > 250 * PX_PER_PT && !z.tag().equals("SN")
                        && !z.tag().equals("SA")) {
                    assertTrue("seed " + seed + ": " + z + " starts left of the vendor box end, col " + vendorRight,
                            z.col() >= vendorRight + 4 * PX_PER_PT);
                    words++;
                }
            }
        }
        assertTrue("no info lines on the right side", words > 0);
    }

    @Test
    public void borderOfAContainerIsTheSameAtEachBuild() throws Exception {
        VerticalContainer container = new VerticalContainer(50, 700, 200);
        container.addElement(new SimpleTextBox(StandardFonts.HELVETICA, 9, 0, 0, "Text in a border"));
        container.setBorderColor(Color.BLACK);
        container.setBorderThickness(0.5f);
        TableRowBox row = new TableRowBox(new float[] {100, 100}, 50, 600);
        row.addElement(new SimpleTextBox(StandardFonts.HELVETICA, 9, 0, 0, "Label"));
        row.addElement(new SimpleTextBox(StandardFonts.HELVETICA, 9, 0, 0, "Value"));
        row.setBorderColor(Color.BLACK);
        row.setBorderThickness(0.5f);
        for (ElementBox element : List.of(container, row)) {
            // Before the fix, each build made the border 1 pt wider
            assertArrayEquals(element.toString(), rectangle(element), rectangle(element), 0.001f);
        }
    }

    @Test
    public void containerAlignsItsLinesInItsOwnWidth() throws Exception {
        // A container at x = 25 with two lines. Before the fix, the centred lines were centred on x = (width - 25) / 2,
        // 12.5 pt left of the middle of the container, and the right-aligned lines ended 25 pt left of its right side.
        for (HAlign align : List.of(HAlign.CENTER, HAlign.RIGHT)) {
            VerticalContainer container = new VerticalContainer(25, 700, 500);
            List<SimpleTextBox> lines = List.of(
                    new SimpleTextBox(StandardFonts.HELVETICA, 10, 0, 0, "A wide line of text"),
                    new SimpleTextBox(StandardFonts.HELVETICA, 10, 0, 0, "Short"));
            for (SimpleTextBox line : lines) {
                container.addElement(line);
            }
            float width = container.getBBox().getWidth();
            container.alignElements(align, width);
            for (SimpleTextBox line : lines) {
                float w = line.getBBox().getWidth();
                assertEquals(align + ": the line of " + w + " pt", align == HAlign.CENTER ? 25 + (width - w) / 2
                        : 25 + width - w, line.getBBox().getPosX(), 0.001f);
            }
        }
    }

    // The first rectangle that the element draws on a page of its own: x, y, width and height
    private static float[] rectangle(ElementBox element) throws Exception {
        try (PDDocument document = new PDDocument()) {
            build(document, element);
            return operands(document.getPage(0), "re").get(0);
        }
    }

    @Test
    public void paymentBoxOnTheRightEndsInThePage() throws Exception {
        requireBundle();
        Path folder = tmp.newFolder("payment").toPath();
        // The test finds the invoices with the payment box on the right half of the page, first as a table, then as
        // label and value lines. The long account name makes the rows wider than the box.
        for (InvoiceLayout layout : List.of(new AmazonLayout(), new NatureDecouvertesLayout())) {
            Set<String> forms = new HashSet<>();
            for (long seed = 1; forms.size() < 2; seed++) {
                assertTrue(layout.name() + ": only the forms " + forms + " in " + seed + " seeds", seed <= 300);
                InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
                model.getPaymentInfo().setValueAccountName(LONG_NAME);
                String xml = DocumentGenerationTest.layOutInvoice(layout, model);
                String form = paymentBoxForm(zones(xml));
                if (form != null && forms.add(form)) {
                    Files.writeString(folder.resolve("invoice_" + layout.name().replaceAll("[^A-Za-z0-9]", "") + "_"
                            + seed + ".xml"), xml);
                }
            }
        }
        // Before the fix, the payment box was wider than the space to the right page edge, and the name went past it
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.IN_PAGE, "invoice"));
    }

    /**
     * The form of a payment box on the right half of the page: "table" or "lines". Null if the account name is not on
     * the right half. In a table, the values start in the second column, more than 6 pt after the label. In lines, a
     * value follows its label, or it goes to the next line when the row is too wide.
     */
    private static String paymentBoxForm(List<Zone> zones) {
        for (int i = 1; i < zones.size(); i++) {
            Zone label = zones.get(i - 1);
            Zone name = zones.get(i);
            if (name.tag().equals("PAName") && !label.tag().equals("PAName")) {
                if (label.col() < 1200) {
                    return null;
                }
                return name.row() == label.row() && name.col() - label.right() > 6 * PX_PER_PT ? "table" : "lines";
            }
        }
        return null;
    }

    @Test
    public void cdiscountAddressesStartBelowThePaymentBoxAtTheTop() throws Exception {
        requireBundle();
        Path folder = tmp.newFolder("cdiscount").toPath();
        // The test finds the invoices with the payment box at the top right: the account name is on the right half of
        // the page and above the old top of the address boxes (158 pt, row 658). The long names make the box tall.
        int found = 0;
        for (long seed = 1; found < 5; seed++) {
            assertTrue("fewer than 5 payment boxes at the top in " + seed + " seeds", seed <= 200);
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getPaymentInfo().setValueBankName(LONG_NAME);
            model.getPaymentInfo().setValueAccountName(LONG_NAME);
            String xml = DocumentGenerationTest.layOutInvoice(new CdiscountLayout(), model);
            if (zones(xml).stream().anyMatch(z -> z.tag().equals("PAName") && z.col() > 1240 && z.row() < 658)) {
                Files.writeString(folder.resolve("invoice_Cdiscount_" + seed + ".xml"), xml);
                found++;
            }
        }
        // Before the fix, the payment box went over the heading of the address box on the right
        OutputValidator.Report report = OutputValidator.validate(folder);
        assertEquals(List.of(), report.violations(OutputValidator.Rule.NO_OVERLAP, "invoice"));
        assertEquals(List.of(), report.violations(OutputValidator.Rule.IN_PAGE, "invoice"));
    }

    @Test
    public void registeredAddressDoesNotShowAnEmptyLine2() throws Exception {
        requireBundle();
        // The companies of the bundle have no address line 2. Before the fix, the registered address was
        // "line 1, , zip, city, country".
        InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(1, NOW));
        Address address = new Address("12 Road", "", "", "12345", "Dubai", "UAE");
        model.getCompany().setAddress(address);
        Map<String, Boolean> proba = tableFlags();
        proba.put("registered_address_info", true);
        InvoiceAnnotModel annot = new InvoiceAnnotModel();
        annot.setVendor(new InvoiceAnnotModel.Vendor());
        narrowTable(model, proba, annot);
        assertEquals("12 Road, 12345, Dubai, UAE", new Gson().toJsonTree(annot).getAsJsonObject()
                .getAsJsonObject("vendor").get("vendor_addr").getAsString());
    }

    @Test
    public void cdiscountAddressesAndBodyStartBelowTheVendorBox() throws Exception {
        requireBundle();
        // A long name and a long address make the vendor box at the top left end below 168 pt from the top (row 700),
        // also below a flat logo. The old top of the address boxes was at 158 pt (row 658). Before the fix, the vendor
        // box covered the headings of the address boxes, and the white body box, which started at y = 689, hid the
        // last lines of the vendor box.
        for (long seed = 1; seed <= 3; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            Company company = model.getCompany();
            Address address = company.getAddress();
            company.setName("Al ".repeat(100).trim());
            // a new address object: the companies of the bundle share their addresses
            company.setAddress(new Address("Al ".repeat(150).trim(), address.getLine2(), "", address.getZip(),
                    address.getCity(), address.getCountry()));
            StringWriter xml = new StringWriter();
            XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(xml);
            float bodyTop;
            try (PDDocument document = new PDDocument()) {
                model.getContext().runLayout(() -> new CdiscountLayout().buildInvoice(model, document, writer,
                        new InvoiceAnnotModel()));
                // the body box is the rectangle at x = 34 and y = 34
                bodyTop = operands(document.getPage(0), "re").stream().filter(r -> r[0] == 34 && r[1] == 34)
                        .map(r -> r[1] + r[3]).findFirst().orElseThrow();
            }
            writer.close();
            List<Zone> zones = zones(xml.toString());
            // the vendor values in the left part (x < 297.6) of the upper half of the page
            int vendorBottom = zones.stream().filter(z -> VENDOR_TAGS.contains(z.tag()) && z.col() < 1240
                    && z.row() < 1754).mapToInt(z -> z.row() + z.height()).max().orElseThrow();
            assertTrue("seed " + seed + ": the vendor box ends above row 700", vendorBottom > 700);
            int billingName = zones.stream().filter(z -> z.tag().equals("BN")).mapToInt(Zone::row).min()
                    .orElseThrow();
            assertTrue("seed " + seed + ": the billing name at row " + billingName
                    + " is above the vendor box end, row " + vendorBottom, billingName >= vendorBottom);
            assertTrue("seed " + seed + ": the body box starts at y = " + bodyTop + ", above the vendor box end",
                    bodyTop < PDRectangle.A4.getHeight() - vendorBottom / PX_PER_PT);
        }
    }

    @Test
    public void ldlcVendorLinesStartBelowTheTitle() throws Exception {
        requireBundle();
        // The logo of this company is flat (12.5 pt high in the logo box), thus the vendor lines start at the height of
        // the centred title. A long name makes the first vendor line go under the title. Before the fix, the line and
        // the title overlapped.
        for (long seed = 1; seed <= 5; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getCompany().setName("Al ".repeat(45).trim());
            model.getCompany().setLogo(new Logo(model.getContext(), "Shankland Cox LLC"));
            String xml = DocumentGenerationTest.layOutInvoice(new LDLCLayout(), model);
            Matcher logo = LOGO_ZONE.matcher(xml);
            assertTrue("seed " + seed + ": no flat logo",
                    logo.find() && Integer.parseInt(logo.group(4)) < 20 * PX_PER_PT);
            List<Zone> zones = zones(xml);
            Zone title = zones.stream().filter(z -> z.tag().equals("TITLE")).findFirst().orElseThrow();
            // the name in the vendor lines at the top; the signature at the bottom also has the name
            List<Zone> name = zones.stream().filter(z -> z.tag().equals("SN") && z.row() < 800).toList();
            int first = name.stream().mapToInt(Zone::row).min().orElseThrow();
            assertTrue("seed " + seed + ": the first vendor line does not go under " + title,
                    name.stream().anyMatch(z -> z.row() == first && z.right() > title.col()));
            assertTrue("seed " + seed + ": the first vendor line at row " + first + " is not below " + title,
                    first >= title.row() + title.height());
        }
    }

    @Test
    public void dartyInvoiceReferenceLineStaysInItsGrayBox() throws Exception {
        requireBundle();
        // A long label, reference and date label make the line of the invoice reference and date wider than the gray
        // box: 270 pt from x = 18. Before the fix, the line was centred on the box at its full width, thus it went out
        // of the box on both sides, and a very wide line started left of the page.
        for (long seed = 1; seed <= 5; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getReference().setLabelInvoice("Tax Invoice Reference Number");
            model.getReference().setValueInvoice("AH-BC-123456-12-CD-654321-21");
            model.getDate().setLabelInvoice("Date of the Tax Invoice");
            List<Zone> zones = zones(DocumentGenerationTest.layOutInvoice(new DartyLayout(), model));
            int row = zones.stream().filter(z -> z.tag().equals("IN")).findFirst().orElseThrow().row();
            // the words of the line; the billing box on the right (x = 350) can have words on the same row
            List<Zone> line = zones.stream().filter(z -> z.row() == row && z.col() < 300 * PX_PER_PT).toList();
            for (Zone z : line) {
                assertTrue("seed " + seed + ": " + z + " is not in the gray box",
                        z.col() >= 18 * PX_PER_PT && z.right() <= 288 * PX_PER_PT);
            }
        }
    }

    @Test
    public void ldlcNoteIsBelowThePaymentBox() throws Exception {
        requireBundle();
        // A long bank name and account name wrap in the payment box at the bottom left, which goes down from y = 140.
        // Thus the box goes down to the note at y = 45 (row 3320). LDLC draws the note on a page without a signature and
        // without a stamp. Before the fix, the last lines of the box were on the note.
        int pages = 0;
        for (long seed = 1; pages < 3; seed++) {
            assertTrue("fewer than 3 pages without a signature and a stamp in " + seed + " seeds", seed <= 100);
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getPaymentInfo().setValueBankName("Al ".repeat(80).trim());
            model.getPaymentInfo().setValueAccountName("Al ".repeat(80).trim());
            String xml = DocumentGenerationTest.layOutInvoice(new LDLCLayout(), model);
            // the images of a signature and a stamp; the note has the words "signature" and "stamp"
            if (xml.contains("contents=\"signature\" correctclass=\"img\"")
                    || xml.contains("contents=\"stamp\" correctclass=\"img\"")) {
                continue;
            }
            pages++;
            List<Zone> zones = zones(xml);
            int boxBottom = zones.stream().filter(z -> PAYMENT_TAGS.contains(z.tag()))
                    .mapToInt(z -> z.row() + z.height()).max().orElseThrow();
            assertTrue("seed " + seed + ": the payment box ends above the note, at row " + boxBottom, boxBottom > 3320);
            // the first word of the note
            for (Zone z : zones.stream().filter(z -> z.contents().equals("*This")).toList()) {
                assertTrue("seed " + seed + ": the note at row " + z.row() + " is not below the payment box, row "
                        + boxBottom, z.row() > boxBottom);
            }
        }
    }

    @Test
    public void ldlcTotalsStartBelowTheTable() throws Exception {
        requireBundle();
        // Long product names make the product table longer. The totals have their places from y = 260 down: the tax
        // table at the left and the totals box at the right start at y = 250 (row 2466). The test uses the pages where
        // the product rows go below y = 250. Before the fix, the end of the table was on the totals.
        int pages = 0;
        for (long seed = 1; pages < 3; seed++) {
            assertTrue("fewer than 3 long tables in " + seed + " seeds", seed <= 30);
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            for (Product product : model.getProductContainer().getProducts()) {
                product.setName("Al ".repeat(200).trim());
            }
            List<Zone> zones = zones(DocumentGenerationTest.layOutInvoice(new LDLCLayout(), model));
            // A table of the columns SN, Tax and Total has no item zones and no long names. The test skips it.
            int tableBottom = zones.stream().filter(z -> z.tag().startsWith("Item"))
                    .mapToInt(z -> z.row() + z.height()).max().orElse(0);
            if (tableBottom <= 2466) {
                continue;
            }
            pages++;
            int totalsTop = zones.stream().filter(z -> TOTAL_TAGS.contains(z.tag())).mapToInt(Zone::row).min()
                    .orElseThrow();
            assertTrue("seed " + seed + ": the totals at row " + totalsTop + " start above the end of the table, row "
                    + tableBottom, totalsTop >= tableBottom);
        }
    }

    @Test
    public void bdmobilierTitleStartsBelowTheHeader() throws Exception {
        requireBundle();
        // A long company name wraps in the header at the top right, which is 250 pt wide. Thus the header goes down to
        // the centred title, 80 pt from the top (row 333). Before the fix, the last line of the header, with the invoice
        // number, was on the title.
        int titles = 0;
        for (long seed = 1; titles < 3; seed++) {
            assertTrue("fewer than 3 centred titles in " + seed + " seeds", seed <= 50);
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getCompany().setName("Al ".repeat(100).trim());
            List<Zone> zones = zones(DocumentGenerationTest.layOutInvoice(new BDmobilierLayout(), model));
            // a title at the top right is the first line of the header, at row 41
            List<Zone> title = zones.stream().filter(z -> z.tag().equals("TITLE") && z.row() > 100).toList();
            if (title.isEmpty()) {
                continue;
            }
            titles++;
            int headerBottom = zones.stream().filter(z -> z.tag().equals("IN")).mapToInt(z -> z.row() + z.height())
                    .max().orElseThrow();
            assertTrue("seed " + seed + ": the header ends above row 333, at row " + headerBottom, headerBottom > 333);
            Zone first = title.getFirst();
            assertTrue("seed " + seed + ": the title at row " + first.row() + " is not below the header, row "
                    + headerBottom, first.row() >= headerBottom);
            int addressTop = zones.stream().filter(z -> z.tag().equals("BN") || z.tag().equals("SHN"))
                    .mapToInt(Zone::row).min().orElseThrow();
            assertTrue("seed " + seed + ": the addresses at row " + addressTop + " are not below the title",
                    addressTop >= first.row() + first.height());
        }
    }

    @Test
    public void amazonBottomLogoIsNotOnTheFooterText() throws Exception {
        requireBundle();
        // A long website makes long lines of the footer text, from y = 100 down (row 3091), 450 pt wide. The logo of this
        // company is 120 pt wide and 66 pt high at the bottom, thus it starts at x = 450 and goes along all the footer
        // lines. Amazon draws the footer text on a page with fewer than 5 products. The test uses the pages with the
        // footer text and without a logo at the top. Before the fix, the logo was on the end of the long lines.
        int pages = 0;
        for (long seed = 1; pages < 3; seed++) {
            assertTrue("fewer than 3 pages with the footer text and no logo at the top in " + seed + " seeds",
                    seed <= 100);
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            if (model.getProductContainer().getProducts().size() >= 5) {
                continue;
            }
            model.getCompany().setWebsite("www." + "al".repeat(75) + ".com");
            model.getCompany().setLogo(new Logo(model.getContext(), "Automotive Management Services"));
            String xml = DocumentGenerationTest.layOutInvoice(new AmazonLayout(), model);
            List<Zone> footer = zones(xml).stream().filter(z -> z.row() >= 3090).toList();
            List<int[]> logos = new ArrayList<>();
            Matcher logo = LOGO_ZONE.matcher(xml);
            while (logo.find()) {
                logos.add(new int[] {Integer.parseInt(logo.group(1)), Integer.parseInt(logo.group(2)),
                        Integer.parseInt(logo.group(3)), Integer.parseInt(logo.group(4))});
            }
            if (footer.isEmpty() || logos.stream().anyMatch(l -> l[1] < 1000)) {
                continue;
            }
            pages++;
            assertTrue("seed " + seed + ": no footer line goes right of x = 450",
                    footer.stream().anyMatch(z -> z.right() > 450 * PX_PER_PT));
            for (int[] l : logos) {
                for (Zone z : footer) {
                    assertTrue("seed " + seed + ": " + z + " is on the logo at col " + l[0] + ", row " + l[1],
                            z.right() <= l[0] || z.col() >= l[0] + l[2] || z.row() + z.height() <= l[1]
                                    || z.row() >= l[1] + l[3]);
                }
            }
        }
    }

    @Test
    public void productTableHeadTextIsAboveTheLineBelowTheHead() throws Exception {
        requireBundle();
        // Each head label has brackets, also in capitals. In Helvetica Bold at 8 pt, the brackets go down to 0.16 pt
        // above the bottom of the font box. The line below the head row is 1 pt wide, and its middle is at the bottom
        // of the row. Before the fix, the brackets of each head word touched the line.
        Path folder = tmp.newFolder("table_head").toPath();
        for (long seed = 1; seed <= 10; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            ProductContainer pc = model.getProductContainer();
            String label = "(Qty)";
            ProductContainer labels = new ProductContainer(pc.getCurrency(), label, label, label, pc.getQtySuffix(),
                    label, pc.getLineTotalHead(), label, label, label, pc.getTaxRateTotalHead(), pc.getTaxTotalHead(),
                    label, label, pc.getDiscountRateTotalHead(), pc.getDiscountTotalHead(), label, label,
                    pc.getWithTaxAndDiscountTotalHead());
            pc.getProducts().forEach(labels::addProduct);
            model.setProductContainer(labels);
            ProductTableBox table = narrowTable(model, tableFlags());
            OutputValidatorTest.writePage(folder.resolve("invoice_Table_" + seed), table::build);
        }
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.ON_OTHER_LINE,
                "invoice"));
    }

    @Test
    public void cdiscountTextIsApartFromTheLinesOfItsBoxesAndTables() throws Exception {
        requireBundle();
        // Each value of the client has descenders, thus the last line of the taller address box has descenders. The
        // labels of the totals table start at the left side of its frame, a filled part of 1 pt, and "Delivery Cost"
        // and "Preparation Fees*" have descenders above a bar of 1 pt. The head texts of the eco-participation table,
        // for example "Private Copy Tax", start 12 pt above the line below them (11 pt before the fix). In Palatino at
        // 8 pt, the font box is 13.2 pt high, and the descenders end 1.6 pt above its bottom. Before the fix, the
        // descenders touched the bottom of the address frames and the bars, each label touched the frame, and "Copy"
        // in Palatino touched the line below the head row. The test finds the pages until one shows the
        // eco-participation table in Palatino.
        Path folder = tmp.newFolder("cdiscount_lines").toPath();
        int palatinoHeads = 0;
        for (long seed = 1; seed <= 20 || palatinoHeads == 0; seed++) {
            assertTrue("no eco-participation table in Palatino in " + seed + " seeds", seed <= 300);
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            String v = "gypsy";
            Address address = new Address(v, v, v, v, v, v);
            ContactNumber contact = new ContactNumber(v, v, v, v);
            model.getClient().setBillingName(v);
            model.getClient().setShippingName(v);
            model.getClient().setBillingAddress(address);
            model.getClient().setShippingAddress(address);
            model.getClient().setBillingContactNumber(contact);
            model.getClient().setShippingContactNumber(contact);
            model.getClient().setIdNumbers(new IDNumbers(v, v, v, v, v, v, v, v));
            Path stem = folder.resolve("invoice_Cdiscount_" + seed);
            Set<String> fonts = DocumentGenerationTest.writeInvoice(stem, new CdiscountLayout(), model);
            if (fonts.stream().anyMatch(f -> f.startsWith("Palatino"))
                    && Files.readString(Path.of(stem + ".xml")).contains("contents=\"Copy\"")) {
                palatinoHeads++;
            }
        }
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.ON_OTHER_LINE,
                "invoice"));
    }

    @Test
    public void cdiscountTotalValueRowsAreInLineWithTheirLabelRows() throws Exception {
        requireBundle();
        // The totals table has a frame of labels at x = 369 (110 pt wide) and a frame of values at x = 477 (82 pt
        // wide), with a bar of 1 pt below each row. The first label is bold or normal at random, and the other labels
        // are normal. At 8 pt, the font box of Baskerville Bold is 1.06 pt higher than the font box of Baskerville, and
        // the font box of Century Gothic Bold is 1.23 pt lower than the font box of Century Gothic. Before the fix, the
        // first value was always normal. Thus with a bold first label, each later label row and its bar were lower or
        // higher than the value row next to them, and the two frames ended at different heights. The font and the bold
        // label are the case, thus the test finds 2 such pages of each font. In these fonts, the row of a bold first
        // label has a different height from the row of the second label.
        Path folder = tmp.newFolder("cdiscount_totals").toPath();
        Map<String, Integer> pages = new HashMap<>(Map.of("Baskerville", 0, "CenturyGothic", 0));
        for (long seed = 1; pages.values().stream().anyMatch(n -> n < 2); seed++) {
            assertTrue("fewer than 2 bold first labels in each font in " + seed + " seeds: " + pages, seed <= 400);
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            Path stem = folder.resolve("invoice_Cdiscount_" + seed);
            Set<String> fonts = DocumentGenerationTest.writeInvoice(stem, new CdiscountLayout(), model);
            String family = pages.keySet().stream().filter(fonts::contains).findFirst().orElse(null);
            if (family == null) {
                continue;
            }
            // The outer rectangle of the frame, then the outer rectangle of each bar, of each column
            List<float[]> labelParts = new ArrayList<>();
            List<float[]> valueParts = new ArrayList<>();
            float pageHeight;
            try (PDDocument document = Loader.loadPDF(Path.of(stem + ".pdf").toFile())) {
                PDPage page = document.getPage(0);
                pageHeight = page.getMediaBox().getHeight();
                for (float[] r : operands(page, "re")) {
                    if (r[0] == 369 && r[2] == 110) {
                        labelParts.add(r);
                    } else if (r[0] == 477 && r[2] == 82) {
                        valueParts.add(r);
                    }
                }
            }
            String where = family + ", seed " + seed;
            assertEquals(where, 8, labelParts.size());
            assertEquals(where, 8, valueParts.size());
            for (int i = 0; i < 8; i++) {
                assertArrayEquals(where + (i == 0 ? ": the frames" : ": bar " + i),
                        new float[] {labelParts.get(i)[1], labelParts.get(i)[3]},
                        new float[] {valueParts.get(i)[1], valueParts.get(i)[3]}, 0);
            }
            float top = (pageHeight - labelParts.get(0)[1] - labelParts.get(0)[3]) * PX_PER_PT;
            float bottom = (pageHeight - labelParts.get(0)[1]) * PX_PER_PT;
            List<Zone> zones = zones(Files.readString(Path.of(stem + ".xml"))).stream()
                    .filter(z -> z.row() >= top - 1 && z.row() < bottom).toList();
            List<List<Integer>> labelRows = rows(zones, 369, 477);
            assertEquals(where, 7, labelRows.size());
            assertEquals(where + ": the rows (top and bottom) of the labels and of the values", labelRows,
                    rows(zones, 477, 559));
            List<Integer> first = labelRows.get(0);
            List<Integer> second = labelRows.get(1);
            if (first.get(1) - first.get(0) != second.get(1) - second.get(0)) {
                pages.merge(family, 1, Integer::sum);
            }
        }
    }

    @Test
    public void ldlcTotalsEndAboveTheBottomOfTheirFrame() throws Exception {
        requireBundle();
        // The totals box at the bottom right has five lines of 9 pt in a frame of 75 pt, and the last label, "Payment"
        // or "Your payment", has descenders. The font box of Palatino is 1.66 em high, thus the five lines are 74.6 pt
        // high. Before the fix, the descenders of the last label touched the bottom of the frame. The font is the case,
        // thus the test finds 3 pages in Palatino.
        Path folder = tmp.newFolder("ldlc_totals").toPath();
        int pages = 0;
        for (long seed = 1; pages < 3; seed++) {
            assertTrue("fewer than 3 pages in Palatino in " + seed + " seeds", seed <= 150);
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            Set<String> fonts = DocumentGenerationTest.writeInvoice(folder.resolve("invoice_LDLC_" + seed),
                    new LDLCLayout(), model);
            pages += fonts.stream().anyMatch(f -> f.startsWith("Palatino")) ? 1 : 0;
        }
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.ON_OTHER_LINE,
                "invoice"));
    }

    @Test
    public void amazonAndMacompNoteEndsAboveTheFooterLine() throws Exception {
        requireBundle();
        // The note has two lines of 7 pt. It starts 20 pt above the footer line: at y = 130 above the line at y = 110
        // (Amazon), at y = 120 above the line at y = 100 (MACOMP). The line is 1 pt wide. In a font with a tall font
        // box, for example Georgia or Palatino, each line of the note is 9.6 pt high or more (40 px or more). Before
        // the fix, the second line of the note in Palatino went down on the footer line, and the note in Georgia ended
        // less than 0.5 pt above the line. The font is the case, thus the test finds 2 such pages of each layout.
        for (InvoiceLayout layout : List.of(new AmazonLayout(), new MACOMPLayout())) {
            float footerLineY = layout instanceof AmazonLayout ? 110 : 100;
            int pages = 0;
            for (long seed = 1; pages < 2; seed++) {
                assertTrue(layout.name() + ": fewer than 2 notes in a tall font in " + seed + " seeds", seed <= 500);
                InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
                List<Zone> zones = zones(DocumentGenerationTest.layOutInvoice(layout, model));
                int first = zones.stream().map(Zone::contents).toList().indexOf("*This");
                if (first < 0 || zones.get(first).height() < 40) {
                    continue;
                }
                pages++;
                // the 21 words of the note, from "*This" to "valid"
                assertEquals(layout.name() + ", seed " + seed, "valid", zones.get(first + 20).contents());
                int bottom = zones.subList(first, first + 21).stream().mapToInt(z -> z.row() + z.height()).max()
                        .orElseThrow();
                assertTrue(layout.name() + ", seed " + seed + ": the note ends at row " + bottom,
                        bottom <= (PDRectangle.A4.getHeight() - footerLineY - 1) * PX_PER_PT);
            }
        }
    }

    @Test
    public void amazonTopTextIsCentredOnThePageAndNotUnderTheLogo() throws Exception {
        requireBundle();
        // The logo of this company is 150 pt wide at the top right, thus it starts at x = 420. The long date makes the
        // line "<title> for <date>" of the top text 260 to 389 pt wide in the fonts of the layouts. Thus the line ends
        // right of x = 427 when it is centred on the page (x = 297.6), and left of x = 414 when it starts at the left
        // margin (x = 25). Before the fix, a centred top text went under the logo. The container of the top text is at
        // x = 25, and its centred lines were centred at x = 285.1, not at the middle of the page.
        int logoPages = 0;
        int centred = 0;
        for (long seed = 1; seed <= 60; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getCompany().setLogo(new Logo(model.getContext(), "Automotive Management Services"));
            model.getDate().setValueInvoice("Wednesday 29 December 2001 at 15:04 Gulf Standard Time");
            String xml = DocumentGenerationTest.layOutInvoice(new AmazonLayout(), model);
            // the words of the top text: above the vendor box, which starts at y = 760 (row 341)
            List<Zone> top = zones(xml).stream().filter(z -> z.row() < 341).toList();
            Matcher logo = LOGO_ZONE.matcher(xml);
            while (logo.find()) {
                int col = Integer.parseInt(logo.group(1));
                int row = Integer.parseInt(logo.group(2));
                int bottom = row + Integer.parseInt(logo.group(4));
                if (row >= 341) {
                    continue;
                }
                logoPages++;
                assertTrue("seed " + seed + ": the logo at the top is narrow", Integer.parseInt(logo.group(3))
                        > 149 * PX_PER_PT);
                for (Zone z : top) {
                    assertTrue("seed " + seed + ": " + z + " is under the logo at col " + col,
                            z.right() <= col - 2 * PX_PER_PT || z.row() >= bottom);
                }
            }
            // The first line, "Page 1 of 1", starts at the left margin (x = 25), or it is centred
            Zone page = top.stream().filter(z -> z.contents().equals("Page")).findFirst().orElseThrow();
            if (page.col() > 26 * PX_PER_PT) {
                centred++;
                List<Zone> line = top.stream().filter(z -> z.row() == page.row()).toList();
                assertEquals("seed " + seed + ": the middle of the first line", PDRectangle.A4.getWidth() / 2
                        * PX_PER_PT, (line.getFirst().col() + line.getLast().right()) / 2f, 2);
            }
        }
        assertTrue("pages with the logo at the top: " + logoPages, logoPages > 0);
        assertTrue("pages with a centred top text: " + centred, centred > 0);
    }

    @Test
    public void natureDecouvertesTaxLabelsAreApartFromTheValueRow() throws Exception {
        requireBundle();
        // The labels of the tax table at the bottom right have descenders. In Helvetica Bold at 8 pt, the descender of
        // g goes down to 0.09 pt above the bottom of the font box. The border of each row of the table is a line 1 pt
        // outside the row. Before the fix, the rows were 1 pt apart, thus the top border of the value row was at the
        // bottom of the label row, on the descenders of the labels.
        Path folder = tmp.newFolder("nature_tax").toPath();
        for (long seed = 1; seed <= 26; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            ProductContainer pc = model.getProductContainer();
            String label = "Tax group";
            ProductContainer labels = new ProductContainer(pc.getCurrency(), pc.getNameHead(), pc.getCodeHead(),
                    pc.getQtyHead(), pc.getQtySuffix(), pc.getUPHead(), pc.getLineTotalHead(), pc.getsnHead(),
                    pc.getTaxHead(), label, pc.getTaxRateTotalHead(), label, pc.getDiscountHead(),
                    pc.getDiscountRateHead(), pc.getDiscountRateTotalHead(), pc.getDiscountTotalHead(), label,
                    pc.getWithTaxTotalHead(), pc.getWithTaxAndDiscountTotalHead());
            pc.getProducts().forEach(labels::addProduct);
            model.setProductContainer(labels);
            DocumentGenerationTest.writeInvoice(folder.resolve("invoice_NatureDecouvertes_" + seed),
                    new NatureDecouvertesLayout(), model);
        }
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.ON_OTHER_LINE,
                "invoice"));
    }

    @Test
    public void natureDecouvertesRightInfoLinesEndInThePage() throws Exception {
        requireBundle();
        // A long label and number make the line "label: number" of the right info lines (bold, 12 pt, from x = 307)
        // wider than the space to the right margin at x = 565. Before the fix, the line had no width limit, and it went
        // past the page edge.
        int words = 0;
        for (long seed = 1; seed <= 10; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getReference().setLabelInvoice("Tax Invoice Reference Number");
            model.getReference().setValueInvoice("AH-BC-123456-12-CD-654321-21");
            List<Zone> zones = zones(DocumentGenerationTest.layOutInvoice(new NatureDecouvertesLayout(), model));
            for (Zone z : zones.stream().filter(z -> z.tag().equals("IN")).toList()) {
                assertTrue("seed " + seed + ": " + z + " ends right of the right margin",
                        z.right() <= (PDRectangle.A4.getWidth() - 30) * PX_PER_PT);
                words++;
            }
        }
        assertTrue("no invoice number in the right info lines", words > 0);
    }

    @Test
    public void ssdCompanyIdsShowOnlyTheNumbersThatTheCompanyHas() throws Exception {
        requireBundle();
        // The company has a VAT number, and no Siren (Cid), Siret and NAF (Toa) number, as the companies of the UAE. The
        // RCS line shows the Siren number. Before the fix, the ID block and the ID lines of the SSD layout (tests only)
        // showed the labels of the numbers without a value, for example "Siren" before "VAT No. 100123456789012", and
        // getIdNames() gave their names to the evaluation file.
        for (long seed = 1; seed <= 20; seed++) {
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getCompany().setIdNumbers(new IDNumbers("100123456789012", "VAT No.", "", "Siren", "", "Siret", "",
                    "NAF"));
            try (PDDocument document = new PDDocument()) {
                CompanyInfoBox box = new CompanyInfoBox(StandardFonts.HELVETICA, StandardFonts.HELVETICA_BOLD, 9, model,
                        document);
                // the block, and the line with each of the two sizes of the SSD layout
                for (int size : new int[] {-1, 0, 3}) {
                    ElementBox ids = size < 0 ? box.getCompanyIdBlock() : box.getCompanyIdLine(size);
                    assertEquals("seed " + seed + ", size " + size, List.of("Vat"), List.of(box.getIdNames()));
                    assertEquals("seed " + seed + ", size " + size, List.of("VAT", "No.", "100123456789012"),
                            build(ids).zones().stream().map(Zone::contents).toList());
                }
            }
        }
    }

    @Test
    public void receiptTextStaysInItsColumn() throws Exception {
        requireBundle();
        Path folder = tmp.newFolder("receipt").toPath();
        // The test finds receipts with two columns of receipt information, with the receipt number, the order number
        // and the client reference in the two columns
        List<String> receipts = twoColumnReceipts(4, List.of("Receiptref Number", "Orderref Number", "Clientref Number"),
                model -> {
                    model.setFootnotes(List.of("ANY GOODS RETURN PLEASE DO WITHIN 7 DAYS WITH ORIGINAL RECEIPT TQ^^",
                            "GOODS SOLD ARE NOT RETURNABLE ARE NOT RETURNABLE OR EXCHANGEABLE"));
                    model.getReference().setValueInvoice("AH-BC-123456-12");
                    model.getReference().setValueOrder("CD20170012345");
                    model.getReference().setValueClient("AH-BC-123-12");
                });
        for (int i = 0; i < receipts.size(); i++) {
            Files.writeString(folder.resolve("receipt_" + i + ".xml"), receipts.get(i));
        }
        OutputValidator.Report report = OutputValidator.validate(folder);
        // Before the fix, the footnotes started left of the page, and a long reference went into the next column
        assertEquals(List.of(), report.violations(OutputValidator.Rule.IN_PAGE, "receipt"));
        assertEquals(List.of(), report.violations(OutputValidator.Rule.NO_OVERLAP, "receipt"));
    }

    @Test
    public void receiptValueThatWrapsStaysInItsColumn() throws Exception {
        // The rows of the receipt of the bug report, in Courier 9 pt. The left column gets the first two rows. The
        // right row is wider than its column, thus its value goes to the next line: the line of
        // "PRN ON : Mar 29, 2009", the widest row of the left column.
        List<HorizontalContainer> rows = new ArrayList<>();
        for (String[] row : List.of(new String[] {"Cashier : ", "3"}, new String[] {"PRN ON : ", "Mar 29, 2009"},
                new String[] {"Tax Inv. Reference : ", "1075786"})) {
            HorizontalContainer h = new HorizontalContainer(0, 0);
            h.addElement(new SimpleTextBox(StandardFonts.COURIER, 9, 0, 0, row[0], Color.BLACK, null, HAlign.CENTER));
            h.addElement(new SimpleTextBox(StandardFonts.COURIER, 9, 0, 0, row[1], Color.BLACK, null, HAlign.CENTER));
            rows.add(h);
        }
        HorizontalContainer columns = GenericReceiptLayout.infoColumns(rows);
        columns.translate(50, 700);
        List<Zone> zones = build(columns).zones();
        Zone label = zones.stream().filter(z -> z.contents().equals("Tax")).findFirst().orElseThrow();
        Zone value = zones.stream().filter(z -> z.contents().equals("1075786")).findFirst().orElseThrow();
        Zone leftText = zones.stream().filter(z -> z.contents().equals("2009")).findFirst().orElseThrow();
        // The value is on the next line, at the start of its column
        assertTrue(value.row() > label.row());
        assertEquals(label.col(), value.col(), 1);
        // Before the fix, the columns had no space between them, and the page showed "PRN ON : Mar 29, 20091075786"
        assertEquals(leftText.row(), value.row());
        assertTrue(leftText + ", " + value, value.col() - leftText.right() >= PX_PER_PT);
    }

    @Test
    public void receiptCompanyNameAndOrderNumberAreApart() throws Exception {
        requireBundle();
        Path folder = tmp.newFolder("names").toPath();
        int sameLine = 0;
        for (long seed = 1; seed <= 400; seed++) {
            String xml = DocumentGenerationTest.layOutReceipt(
                    new ReceiptModel.Generator().generate(GenerationContext.generate(seed, NOW)));
            Files.writeString(folder.resolve("receipt_" + seed + ".xml"), xml);
            // the receipts with the order number on the line of the company name
            List<Zone> zones = zones(xml);
            sameLine += zones.stream().anyMatch(number -> number.tag().equals("ONUM") && zones.stream()
                    .anyMatch(name -> name.tag().equals("SN") && name.row() == number.row())) ? 1 : 0;
        }
        assertTrue("receipts with the order number after the name: " + sameLine, sameLine > 0);
        // Before the fix, 88 of 400 receipts showed the name and the order number with no gap, for example
        // "GROUP(CD20140061330)", and OCR read one word
        assertEquals(List.of(), OutputValidator.validate(folder).violations(OutputValidator.Rule.WORD_GAP, "receipt"));
    }

    /**
     * Lays out receipts until count receipts have the information in two columns, with the labels of the receipt
     * number, the order number and the client reference in the two columns. The labels start with the words of
     * LABEL_STARTS, thus the test finds them. In two columns, the labels have two col values. The change sets the
     * other values of the model.
     */
    private static List<String> twoColumnReceipts(int count, List<String> labels, Consumer<ReceiptModel> change)
            throws Exception {
        List<String> found = new ArrayList<>();
        for (long seed = 1; found.size() < count; seed++) {
            assertTrue("fewer than " + count + " receipts with two columns in " + seed + " seeds", seed <= 1000);
            ReceiptModel model = new ReceiptModel.Generator().generate(GenerationContext.generate(seed, NOW));
            model.getReference().setLabelInvoice(labels.get(0));
            model.getReference().setLabelOrder(labels.get(1));
            model.getReference().setLabelClient(labels.get(2));
            change.accept(model);
            String xml = DocumentGenerationTest.layOutReceipt(model);
            List<Zone> starts = zones(xml).stream().filter(z -> LABEL_STARTS.contains(z.contents())).toList();
            if (starts.size() == 3 && starts.stream().map(Zone::col).distinct().count() > 1) {
                found.add(xml);
            }
        }
        return found;
    }

    // The flags of the product table, all off
    private static Map<String, Boolean> tableFlags() {
        Map<String, Boolean> proba = new HashMap<>();
        for (String key : List.of("currency_in_table_items", "currency_in_table_headers", "table_center_align_items",
                "table_hdr_black_text", "alternate_table_items_bg_color", "table_footer_multi_row",
                "table_footer_single_row", "registered_address_info", "total_in_words", "draw_table_vertical_lines")) {
            proba.put(key, false);
        }
        return proba;
    }

    // A product table of 400 pt in a bold font: its columns are often at their minimum width
    private static ProductTableBox narrowTable(InvoiceModel model, Map<String, Boolean> proba) throws Exception {
        return narrowTable(model, proba, new InvoiceAnnotModel());
    }

    // The narrow table. It writes the items and the totals to the annotation.
    private static ProductTableBox narrowTable(InvoiceModel model, Map<String, Boolean> proba, InvoiceAnnotModel annot)
            throws Exception {
        annot.setTotal(new InvoiceAnnotModel.Total());
        annot.setItems(new ArrayList<>());
        PDFont bold = StandardFonts.HELVETICA_BOLD;
        return new ProductTableBox(bold, bold, 8, 8, 400, Color.BLACK, 50, 700, 400, model, annot, proba);
    }

    // The vertical lines of the page, in points: x, the lowest y and the highest y. Each line is a move (m) and one
    // line segment (l).
    private static List<float[]> verticalLines(PDPage page) throws IOException {
        List<float[]> starts = operands(page, "m");
        List<float[]> ends = operands(page, "l");
        assertEquals(starts.size(), ends.size());
        List<float[]> lines = new ArrayList<>();
        for (int i = 0; i < starts.size(); i++) {
            float[] start = starts.get(i);
            float[] end = ends.get(i);
            if (start[0] == end[0]) {
                lines.add(new float[] {start[0], Math.min(start[1], end[1]), Math.max(start[1], end[1])});
            }
        }
        return lines;
    }

    // The top and the bottom (rows in pixels) of each line of the word zones that start from x = from to x = to (in
    // points), from the top of the page
    private static List<List<Integer>> rows(List<Zone> zones, float from, float to) {
        return zones.stream().filter(z -> z.col() >= from * PX_PER_PT && z.col() < to * PX_PER_PT)
                .map(z -> List.of(z.row(), z.row() + z.height())).distinct()
                .sorted(Comparator.comparing(r -> r.get(0))).toList();
    }

    // True if the word box and the 1-pt line at x (in points) do not touch
    private static boolean apart(Zone z, float x) {
        return z.right() < (x - 0.5f) * PX_PER_PT || z.col() > (x + 0.5f) * PX_PER_PT;
    }

    /** The numbers before each use of the operator in the content stream of the page, in the order of the stream. */
    static List<float[]> operands(PDPage page, String operator) throws IOException {
        List<float[]> found = new ArrayList<>();
        List<Float> numbers = new ArrayList<>();
        for (Object token : new PDFStreamParser(page).parse()) {
            if (token instanceof COSNumber number) {
                numbers.add(number.floatValue());
                continue;
            }
            if (token instanceof Operator op && op.getName().equals(operator)) {
                float[] values = new float[numbers.size()];
                for (int i = 0; i < values.length; i++) {
                    values[i] = numbers.get(i);
                }
                found.add(values);
            }
            numbers.clear();
        }
        return found;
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
