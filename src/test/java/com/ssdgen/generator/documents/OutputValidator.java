package com.ssdgen.generator.documents;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.ibm.icu.text.RuleBasedNumberFormat;
import com.ssdgen.generator.documents.element.EntityTag;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.contentstream.PDFGraphicsStreamEngine;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImage;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Checks generated documents with the rules of TODO.md items TEST-1, TEST-4 and TEST-6.
 *
 * <p>The validator reads one directory and groups the files by name stem: invoice_Amazon_3.pdf, .jpg, .xml and .json
 * are one document. The first part of the stem gives the document type: invoice, payslip or receipt. The validator
 * accepts the two name styles, for example payslip-1 and payslip_1. It ignores files of other types.
 */
final class OutputValidator {

    /** Status of a rule that fails the test when it finds a violation. */
    static final String ENFORCED = "enforced";

    /**
     * The rules and their status for invoices, payslips and receipts. ENFORCED: a violation fails the test. Other
     * values: the TODO.md items of known bugs. The report shows their violations, but the test does not fail. When
     * you fix an item, change its status here to ENFORCED.
     */
    enum Rule {
        // id, title, status for invoices, status for payslips, status for receipts
        FILES("1", "pdf, jpg, xml and json exist and can be read", ENFORCED, ENFORCED, ENFORCED),
        IMAGE_SIZE("2", "the JPG size is the XML page size", ENFORCED, ENFORCED, ENFORCED),
        IN_PAGE("3a", "each XML zone is in the page", ENFORCED, ENFORCED, ENFORCED),
        WORD_BOXES("3b", "each word box is at the position of its PDF text", ENFORCED, ENFORCED, ENFORCED),
        NO_OVERLAP("3c", "XML zones do not overlap", ENFORCED, ENFORCED, ENFORCED),
        WORD_GAP("3d", "word zones on one line are at least 1 pt apart", ENFORCED, ENFORCED, ENFORCED),
        ON_LINE("3e", "no word zone touches a vertical line that the PDF strokes", ENFORCED, "PAY-15", ENFORCED),
        JSON_ON_PAGE("4", "each JSON string is on the page", ENFORCED, ENFORCED, ENFORCED),
        MONEY("5", "amounts agree to the cent, and the total in words is the total", ENFORCED, ENFORCED, ENFORCED),
        TAGS("6", "tags and image names are in the list, and each JSON value has its tag", ENFORCED, ENFORCED,
                ENFORCED),
        DATES("7", "dates parse and are in order", ENFORCED, ENFORCED, ENFORCED),
        BARCODE("8", "the barcode annotation is the value that ZXing reads from the image", ENFORCED, ENFORCED,
                ENFORCED);

        final String id;
        final String title;
        private final Map<String, String> status;

        Rule(String id, String title, String invoice, String payslip, String receipt) {
            this.id = id;
            this.title = title;
            this.status = Map.of("invoice", invoice, "payslip", payslip, "receipt", receipt);
        }

        String status(String type) {
            return status.get(type);
        }
    }

    /** One violation of one rule in one document. */
    record Violation(Rule rule, String type, String stem, String detail) {

        boolean enforced() {
            return rule.status(type).equals(ENFORCED);
        }

        @Override
        public String toString() {
            return "rule " + rule.id + " " + stem + ": " + detail;
        }
    }

    static final List<String> TYPES = List.of("invoice", "payslip", "receipt");

    /**
     * Largest difference in pixels between an edge of an XML word box and the same edge of its PDF text. The
     * generator truncates each XML value to whole pixels, thus a correct edge can be up to 2 pixels off (largest
     * difference on 10,796 correct words: 1.97 pixels). The errors that the rule must find are larger: the space
     * width error of ANN-1 moved words by up to 220 pixels, and a ligature moved the words after it by 3 to 5 pixels.
     */
    static final int BOX_TOLERANCE_PX = 3;

    /**
     * Two zones overlap when they share more than this part of the smaller zone height, in both directions. A word
     * box has the height of the font bounding box, and the glyphs use about 80 % of that height. Thus two lines can
     * share up to 20 % of their box height, and no glyph touches a glyph of the other line.
     */
    static final double OVERLAP_PART = 0.25;

    /**
     * The smallest gap in pixels between two word zones on one line (rule 3d). OCR reads two words without a gap as
     * one word. The gap must be 1 pt, which is 4.17 pixels. The XML has whole pixels, thus a gap of 1 pt or more gives
     * 4 pixels or more, and a gap of 0.48 pt (2 pixels) or less gives less than 4 pixels.
     */
    static final int MIN_WORD_GAP_PX = 4;

    /** The word tags: the names of EntityTag (README section "Annotations in the GEDI XML files"). */
    private static final Set<String> TAGS = Arrays.stream(EntityTag.values()).map(Enum::name)
            .collect(Collectors.toUnmodifiableSet());

    /** The names of the image zones. A barcode zone has the 13 digits of the barcode after "barcode:". */
    private static final Pattern IMAGE_NAME = Pattern.compile("logo|signature|stamp|barcode:\\d{13}");

    /**
     * The tag of the words of each JSON value of an invoice or a receipt, from the README table of the tags. A path has
     * [] in place of the array indices.
     */
    private static final Map<String, EntityTag> INVOICE_JSON_TAGS = Map.ofEntries(
            Map.entry("title", EntityTag.TITLE),
            Map.entry("invoice.invoice_date", EntityTag.IDATE),
            Map.entry("invoice.invoice_id", EntityTag.IN),
            Map.entry("invoice.invoice_order_id", EntityTag.ONUM),
            Map.entry("invoice.invoice_due_date", EntityTag.DDATE),
            Map.entry("invoice.payment_term", EntityTag.PTERM),
            Map.entry("vendor.vendor_name", EntityTag.SN),
            Map.entry("vendor.vendor_addr", EntityTag.SA),
            Map.entry("vendor.vendor_po_box", EntityTag.SA),
            Map.entry("vendor.vendor_trn", EntityTag.SVAT),
            Map.entry("billto.customer_name", EntityTag.BN),
            Map.entry("billto.customer_addr", EntityTag.BA),
            Map.entry("billto.customer_po_box", EntityTag.BA),
            Map.entry("billto.customer_trn", EntityTag.BVAT),
            Map.entry("shipto.shipto_name", EntityTag.SHN),
            Map.entry("shipto.shipto_addr", EntityTag.SHA),
            Map.entry("shipto.shipto_po_box", EntityTag.SHA),
            Map.entry("paymentto.bank_name", EntityTag.PBN),
            Map.entry("paymentto.account_name", EntityTag.PAName),
            Map.entry("paymentto.account_number", EntityTag.PANum),
            Map.entry("paymentto.branch_address", EntityTag.PBName),
            Map.entry("paymentto.iban_number", EntityTag.PBNum),
            Map.entry("paymentto.routing_number", EntityTag.PRNum),
            Map.entry("paymentto.swift_code", EntityTag.PSNum),
            Map.entry("items[].serial_number", EntityTag.SNItem),
            Map.entry("items[].description", EntityTag.ItemItem),
            Map.entry("items[].item_code", EntityTag.ItemCodeItem),
            Map.entry("items[].quantity", EntityTag.QtyItem),
            Map.entry("items[].unit_price", EntityTag.ItemRateItem),
            Map.entry("items[].discount", EntityTag.DiscItem),
            Map.entry("items[].discount_rate", EntityTag.DiscRateItem),
            Map.entry("items[].tax", EntityTag.TaxItem),
            Map.entry("items[].tax_rate", EntityTag.TaxRateItem),
            Map.entry("items[].sub_total", EntityTag.SubTotalItem),
            Map.entry("items[].total", EntityTag.TotalItem),
            Map.entry("total.tax_price", EntityTag.TTX),
            Map.entry("total.tax_rate", EntityTag.TXR),
            Map.entry("total.discount_price", EntityTag.TD),
            Map.entry("total.discount_rate", EntityTag.TDR),
            Map.entry("total.subtotal_price", EntityTag.TWTX),
            Map.entry("total.total_price", EntityTag.TA),
            Map.entry("total.rounding_price", EntityTag.TRND),
            Map.entry("total.currency", EntityTag.CUR));

    /** The tag of the words of each JSON value of a payslip. The payslip fields that invoices have use invoice keys. */
    private static final Map<String, EntityTag> PAYSLIP_JSON_TAGS = Map.ofEntries(
            Map.entry("title", EntityTag.TITLE),
            Map.entry("invoice.invoice_date", EntityTag.PD),
            Map.entry("vendor.vendor_name", EntityTag.SN),
            Map.entry("vendor.vendor_addr", EntityTag.SA),
            Map.entry("vendor.vendor_po_box", EntityTag.SA),
            Map.entry("vendor.vendor_trn", EntityTag.SVAT),
            Map.entry("employee.employee_name", EntityTag.EN),
            Map.entry("employee.employee_addr", EntityTag.EA),
            Map.entry("employee.employee_code", EntityTag.EC),
            Map.entry("employee.registration_number", EntityTag.ERN),
            Map.entry("employee.social_security_number", EntityTag.SSN),
            Map.entry("employee.job", EntityTag.EEM),
            Map.entry("employee.classification", EntityTag.CLE),
            Map.entry("employee.coefficient", EntityTag.COE),
            Map.entry("employee.entry_date", EntityTag.DS),
            Map.entry("employee.seniority_date", EntityTag.SD),
            Map.entry("employee.monthly_salary", EntityTag.BS),
            Map.entry("employee.reference_salary", EntityTag.RS),
            Map.entry("employee.hourly_rate", EntityTag.HR),
            Map.entry("employee.monthly_hours", EntityTag.MH),
            Map.entry("payslip.pay_period", EntityTag.PP),
            Map.entry("payslip.period_start", EntityTag.PPS),
            Map.entry("payslip.period_end", EntityTag.PPE),
            Map.entry("payslip.collective_agreement", EntityTag.CCN),
            Map.entry("payslip.net_taxable", EntityTag.NSI),
            Map.entry("salary_lines[].code", EntityTag.ElementItem),
            Map.entry("salary_lines[].heading", EntityTag.RubriqueItem),
            Map.entry("salary_lines[].base", EntityTag.BaseItem),
            Map.entry("salary_lines[].salary_rate", EntityTag.TxSalarialItem),
            Map.entry("salary_lines[].employee_amount", EntityTag.CtSalarialItem),
            Map.entry("salary_lines[].employer_rate", EntityTag.TxPatrnlItem),
            Map.entry("salary_lines[].employer_amount", EntityTag.CotPatrnlItem),
            Map.entry("total.subtotal_price", EntityTag.NSB),
            Map.entry("total.tax_rate", EntityTag.TXR),
            Map.entry("total.tax_price", EntityTag.TTX),
            Map.entry("total.total_price", EntityTag.NS));

    private static final Map<String, Map<String, EntityTag>> JSON_TAGS = Map.of("invoice", INVOICE_JSON_TAGS,
            "receipt", INVOICE_JSON_TAGS, "payslip", PAYSLIP_JSON_TAGS);

    /**
     * Date formats of the generators, with the calendar year (u) in place of the week year (Y) of VAL-3. In dd/MM/yy,
     * a two-digit year is a year from 1950 to 2049.
     */
    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(formatter("MMM d, uuuu"),
            formatter("d MMM, uuuu"), formatter("uuuu-MM-dd"), formatter("uuuu, MMM d"), formatter("uuuu, d MMM"),
            formatter("d MMM uuuu"), formatter("d/MM/uuuu"), new DateTimeFormatterBuilder().appendPattern("dd/MM/")
                    .appendValueReduced(ChronoField.YEAR, 2, 2, 1950).toFormatter(Locale.ENGLISH)
                    .withResolverStyle(ResolverStyle.STRICT));

    /** Pay period formats of payslips. A period gives the first day of its month. */
    private static final List<DateTimeFormatter> PERIOD_FORMATS = Stream.of("MMM uuuu", "MM/uuuu")
            .map(p -> new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(p)
                    .parseDefaulting(ChronoField.DAY_OF_MONTH, 1).toFormatter(Locale.ENGLISH)
                    .withResolverStyle(ResolverStyle.STRICT))
            .toList();

    /** The format that the XML header must use for its date attribute (VAL-3). */
    private static final DateTimeFormatter HEADER_DATE_FORMAT = formatter("MM/dd/uuuu HH:mm");

    private static final Pattern AMOUNT = Pattern.compile("-?\\d+(\\.\\d+)?");
    // The headings of the lines that SalaryCotisationTable.Generator adds below the contributions
    private static final List<String> TOTAL_HEADINGS = List.of("Total deductions", "TOTAL EMPLOYEE CONTRIBUTIONS",
            "TOTAL EMPLOYER CONTRIBUTIONS");
    private static final String NET_TAXABLE = "Net taxable";
    private static final String NET_BEFORE_TAX = "NET PAY BEFORE INCOME TAX";
    private static final Pattern BARCODE_CONTENTS = Pattern.compile("barcode:(\\d+)");

    private OutputValidator() {
    }

    private static DateTimeFormatter formatter(String pattern) {
        return new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(pattern)
                .toFormatter(Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);
    }

    /** Validates all documents in a directory. */
    static Report validate(Path dir) throws IOException {
        Map<String, Doc> docs = new TreeMap<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String name = file.getFileName().toString();
                int dot = name.lastIndexOf('.');
                String stem = dot < 0 ? name : name.substring(0, dot);
                String ext = dot < 0 ? "" : name.substring(dot + 1);
                String type = stem.split("[_-]", 2)[0];
                if (TYPES.contains(type) && List.of("pdf", "jpg", "xml", "json").contains(ext)) {
                    docs.computeIfAbsent(stem, s -> new Doc(s, type)).files.put(ext, file);
                }
            }
        }
        Report report = new Report(dir);
        for (Doc doc : docs.values()) {
            report.add(doc, check(doc));
        }
        return report;
    }

    /** The data of one document. */
    private static final class Doc {
        final String stem;
        final String type;
        final String layout;
        final Map<String, Path> files = new TreeMap<>();
        int pageWidth;
        int pageHeight;
        String headerDate;
        final List<Zone> zones = new ArrayList<>();
        JsonObject json;
        // The page area that the image shows: the crop box, or the media box when the page has no crop box
        PDRectangle cropBox;
        final List<PdfWord> pdfWords = new ArrayList<>();
        final List<VerticalLine> lines = new ArrayList<>();
        String pageText;

        Doc(String stem, String type) {
            this.stem = stem;
            this.type = type;
            // invoice_<layout>_<number>; payslips and receipts have one layout
            int first = stem.indexOf('_');
            int last = stem.lastIndexOf('_');
            this.layout = type.equals("invoice") && first < last ? stem.substring(first + 1, last) : type;
        }
    }

    /** One DL_ZONE of the XML, in pixels. */
    private record Zone(String gediType, int col, int row, int width, int height, String contents, String tag) {

        boolean isWord() {
            return gediType.equals("ocrx_word");
        }

        int right() {
            return col + width;
        }

        int bottom() {
            return row + height;
        }

        String name() {
            return isWord() ? "'" + contents + "'" : contents;
        }
    }

    /**
     * One word of the PDF text, in points from the top left page corner. The box holds the advance and the font box of
     * each glyph. The baseline of a word that is turned by 90 or 270 degrees is vertical: baseline is then its x
     * value, not its y value.
     */
    private record PdfWord(String text, float left, float right, float top, float bottom, boolean vertical,
            float baseline) {
    }

    /**
     * A vertical line that the PDF strokes, in points from the top left corner of the crop box: x, the top and the
     * bottom end, and the line width.
     */
    private record VerticalLine(float x, float top, float bottom, float width) {
    }

    /**
     * Collects the vertical lines that page 1 strokes: a line segment (m and l operators) with one x, and the vertical
     * sides of a rectangle. The points come after the transformation of the page. A path that the page fills and does
     * not stroke, for example a background, gives no line.
     */
    private static final class LineCollector extends PDFGraphicsStreamEngine {
        final List<VerticalLine> lines = new ArrayList<>();
        // the vertical segments of the current path: x, y of one end, y of the other end
        private final List<float[]> segments = new ArrayList<>();
        private final PDRectangle crop;
        private Point2D.Float current;

        LineCollector(PDPage page) {
            super(page);
            crop = page.getCropBox();
        }

        private void segment(Point2D from, Point2D to) {
            if (from.getX() == to.getX() && from.getY() != to.getY()) {
                segments.add(new float[] {(float) from.getX(), (float) from.getY(), (float) to.getY()});
            }
        }

        @Override
        public void moveTo(float x, float y) {
            current = new Point2D.Float(x, y);
        }

        @Override
        public void lineTo(float x, float y) {
            Point2D.Float to = new Point2D.Float(x, y);
            if (current != null) {
                segment(current, to);
            }
            current = to;
        }

        @Override
        public void appendRectangle(Point2D p0, Point2D p1, Point2D p2, Point2D p3) {
            segment(p1, p2);
            segment(p3, p0);
        }

        @Override
        public void strokePath() {
            float width = transformWidth(getGraphicsState().getLineWidth());
            for (float[] s : segments) {
                lines.add(new VerticalLine(s[0] - crop.getLowerLeftX(), crop.getUpperRightY() - Math.max(s[1], s[2]),
                        crop.getUpperRightY() - Math.min(s[1], s[2]), width));
            }
            segments.clear();
        }

        @Override
        public void fillAndStrokePath(int windingRule) {
            strokePath();
        }

        @Override
        public void fillPath(int windingRule) {
            segments.clear();
        }

        @Override
        public void endPath() {
            segments.clear();
        }

        @Override
        public void curveTo(float x1, float y1, float x2, float y2, float x3, float y3) {
            current = new Point2D.Float(x3, y3);
        }

        @Override
        public Point2D getCurrentPoint() {
            return current;
        }

        @Override
        public void closePath() {
            // The layouts close only subpaths of one segment. The line back to the start is that segment again.
        }

        @Override
        public void clip(int windingRule) {
        }

        @Override
        public void drawImage(PDImage pdImage) {
        }

        @Override
        public void shadingFill(COSName shadingName) {
        }
    }

    /** Collects the glyphs of page 1 in the order of the content stream. Each text operation starts a new run. */
    private static final class GlyphCollector extends PDFTextStripper {
        final List<TextPosition> glyphs = new ArrayList<>();
        final List<Integer> runs = new ArrayList<>();
        private int run;

        GlyphCollector() throws IOException {
            setEndPage(1);
        }

        @Override
        protected void showText(byte[] string) throws IOException {
            run++;
            super.showText(string);
        }

        @Override
        protected void processTextPosition(TextPosition text) {
            glyphs.add(text);
            runs.add(run);
        }
    }

    /** Reads the files of one document and applies all rules. */
    private static List<Violation> check(Doc d) {
        List<Violation> out = new ArrayList<>();
        Checker c = new Checker(d, out);
        for (String ext : List.of("pdf", "jpg", "xml", "json")) {
            if (!d.files.containsKey(ext)) {
                c.add(Rule.FILES, "no ." + ext + " file");
            }
        }
        boolean xml = c.read(() -> readXml(d), "xml");
        boolean json = c.read(() -> d.json = JsonParser.parseString(Files.readString(d.files.get("json")))
                .getAsJsonObject(), "json");
        boolean pdf = c.read(() -> readPdf(d), "pdf");
        BufferedImage image = d.files.containsKey("jpg") ? readImage(c, d.files.get("jpg")) : null;
        if (xml) {
            if (image != null) {
                checkImageSize(c, image);
                checkBarcodes(c, image);
            }
            checkInPage(c);
            checkOverlaps(c);
            checkWordGaps(c);
            checkTags(c);
            checkDates(c);
            if (pdf) {
                checkWordBoxes(c);
                checkLines(c);
            }
        }
        if (json && pdf) {
            checkJsonOnPage(c);
            checkMoney(c);
        }
        if (json && xml) {
            checkJsonTags(c);
        }
        return out;
    }

    /** Adds the violations of one document. */
    private record Checker(Doc d, List<Violation> out) {

        void add(Rule rule, String detail) {
            out.add(new Violation(rule, d.type, d.stem, detail));
        }

        interface Reader {
            void read() throws Exception;
        }

        /** Reads one file. Returns false if the file is missing or cannot be read. */
        boolean read(Reader reader, String ext) {
            if (!d.files.containsKey(ext)) {
                return false;
            }
            try {
                reader.read();
                return true;
            } catch (Exception e) {
                add(Rule.FILES, "the ." + ext + " file cannot be read: " + e);
                return false;
            }
        }
    }

    /** The page image, or null if it cannot be read. The document does not keep the image, because it is large. */
    private static BufferedImage readImage(Checker c, Path jpg) {
        try {
            BufferedImage image = ImageIO.read(jpg.toFile());
            if (image == null) {
                c.add(Rule.FILES, "the .jpg file is not an image");
            }
            return image;
        } catch (IOException e) {
            c.add(Rule.FILES, "the .jpg file cannot be read: " + e);
            return null;
        }
    }

    private static void readXml(Doc d) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        org.w3c.dom.Document xml = factory.newDocumentBuilder().parse(d.files.get("xml").toFile());
        Element page = (Element) xml.getElementsByTagName("DL_PAGE").item(0);
        d.pageWidth = Integer.parseInt(page.getAttribute("width"));
        d.pageHeight = Integer.parseInt(page.getAttribute("height"));
        d.headerDate = ((Element) xml.getElementsByTagName("USER").item(0)).getAttribute("date");
        NodeList zones = xml.getElementsByTagName("DL_ZONE");
        for (int i = 0; i < zones.getLength(); i++) {
            Element z = (Element) zones.item(i);
            d.zones.add(new Zone(z.getAttribute("gedi_type"), Integer.parseInt(z.getAttribute("col")),
                    Integer.parseInt(z.getAttribute("row")), Integer.parseInt(z.getAttribute("width")),
                    Integer.parseInt(z.getAttribute("height")), z.getAttribute("contents"),
                    z.getAttribute("correctclass")));
        }
    }

    private static void readPdf(Doc d) throws IOException {
        try (PDDocument document = Loader.loadPDF(d.files.get("pdf").toFile())) {
            d.cropBox = document.getPage(0).getCropBox();
            GlyphCollector collector = new GlyphCollector();
            collector.getText(document);
            float pageHeight = d.cropBox.getHeight();
            StringBuilder text = new StringBuilder();
            StringBuilder word = new StringBuilder();
            TextPosition first = null;
            // the box of the word: left, right, top, bottom
            float[] box = null;
            int run = -1;
            for (int i = 0; i <= collector.glyphs.size(); i++) {
                TextPosition g = i < collector.glyphs.size() ? collector.glyphs.get(i) : null;
                boolean newRun = g == null || collector.runs.get(i) != run;
                boolean space = g != null && g.getUnicode().isBlank();
                if ((newRun || space) && first != null) {
                    boolean vertical = first.getDir() == 90 || first.getDir() == 270;
                    Point2D.Float origin = first.getTextMatrix().transformPoint(0, 0);
                    d.pdfWords.add(new PdfWord(word.toString(), box[0], box[1], box[2], box[3], vertical,
                            vertical ? origin.x : pageHeight - origin.y));
                    word.setLength(0);
                    first = null;
                }
                if (g == null) {
                    break;
                }
                if (newRun) {
                    run = collector.runs.get(i);
                    text.append(' ');
                }
                text.append(g.getUnicode());
                if (!space) {
                    if (first == null) {
                        first = g;
                        box = new float[] {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
                    }
                    addGlyphBox(g, pageHeight, box);
                    word.append(g.getUnicode());
                }
            }
            d.pageText = text.toString();
            LineCollector lines = new LineCollector(document.getPage(0));
            lines.processPage(document.getPage(0));
            d.lines.addAll(lines.lines);
        }
    }

    /**
     * Adds the page area of a glyph to the box (left, right, top, bottom). The area is the advance and the font box of
     * the glyph, placed with the text matrix of the glyph. Thus the area is correct for text in each direction, for
     * example the rotated words of the Darty layout.
     */
    private static void addGlyphBox(TextPosition g, float pageHeight, float[] box) throws IOException {
        PDRectangle fontBox = g.getFont().getFontDescriptor().getFontBoundingBox();
        float advance = g.getFont().getWidth(g.getCharacterCodes()[0]) / 1000;
        for (float u : new float[] {0, advance}) {
            for (float v : new float[] {fontBox.getLowerLeftY() / 1000, fontBox.getUpperRightY() / 1000}) {
                Point2D.Float p = g.getTextMatrix().transformPoint(u, v);
                box[0] = Math.min(box[0], p.x);
                box[1] = Math.max(box[1], p.x);
                box[2] = Math.min(box[2], pageHeight - p.y);
                box[3] = Math.max(box[3], pageHeight - p.y);
            }
        }
    }

    // Rule 2
    private static void checkImageSize(Checker c, BufferedImage image) {
        Doc d = c.d();
        if (image.getWidth() != d.pageWidth || image.getHeight() != d.pageHeight) {
            c.add(Rule.IMAGE_SIZE, "JPG " + image.getWidth() + "x" + image.getHeight() + ", XML page " + d.pageWidth
                    + "x" + d.pageHeight);
        }
    }

    // Rule 3a
    private static void checkInPage(Checker c) {
        Doc d = c.d();
        for (Zone z : d.zones) {
            if (z.col() < 0 || z.row() < 0 || z.right() > d.pageWidth || z.bottom() > d.pageHeight) {
                c.add(Rule.IN_PAGE, z.name() + " at col " + z.col() + ", row " + z.row() + ", size " + z.width()
                        + "x" + z.height() + " is not in the page " + d.pageWidth + "x" + d.pageHeight);
            }
        }
    }

    // Rule 3b. The scale comes from the XML page size and the PDF crop box. PDFBox gives the text positions from the
    // top left corner of the crop box.
    private static void checkWordBoxes(Checker c) {
        Doc d = c.d();
        float sx = d.pageWidth / d.cropBox.getWidth();
        float sy = d.pageHeight / d.cropBox.getHeight();
        Map<String, List<PdfWord>> byText = d.pdfWords.stream().collect(Collectors.groupingBy(PdfWord::text));
        for (Zone z : d.zones) {
            if (!z.isWord() || z.contents().isEmpty()) {
                continue;
            }
            // the PDF word with the same text, a baseline in the box, and the nearest box
            List<float[]> diffs = byText.getOrDefault(z.contents(), List.of()).stream()
                    .filter(p -> p.vertical() ? between(p.baseline() * sx, z.col(), z.right())
                            : between(p.baseline() * sy, z.row(), z.bottom()))
                    .map(p -> new float[] {z.col() - p.left() * sx, z.right() - p.right() * sx,
                            z.row() - p.top() * sy, z.bottom() - p.bottom() * sy})
                    .toList();
            if (diffs.isEmpty()) {
                c.add(Rule.WORD_BOXES, "no PDF text " + z.name() + " with a baseline in the box at col " + z.col()
                        + ", row " + z.row());
                continue;
            }
            float[] diff = diffs.stream().min(Comparator.comparingDouble(OutputValidator::largest)).orElseThrow();
            if (largest(diff) > BOX_TOLERANCE_PX) {
                c.add(Rule.WORD_BOXES, String.format(Locale.ROOT, "box of %s at col %d, row %d is off by"
                        + " %.1f (left), %.1f (right), %.1f (top), %.1f (bottom) px", z.name(), z.col(), z.row(),
                        diff[0], diff[1], diff[2], diff[3]));
            }
        }
    }

    /** True if the pixel value is in the range from start to end, with the tolerance of rule 3b. */
    private static boolean between(float value, int start, int end) {
        return value >= start - BOX_TOLERANCE_PX && value <= end + BOX_TOLERANCE_PX;
    }

    private static double largest(float[] values) {
        double largest = 0;
        for (float v : values) {
            largest = Math.max(largest, Math.abs(v));
        }
        return largest;
    }

    /**
     * Rule 3c. A stamp can overlap other zones: the layouts draw a stamp with the multiply blend mode and an alpha of
     * 0.6 to 0.8, and the stamp images of the bundle are blue. Thus the text and the signature under a stamp stay
     * readable, as on a stamped paper document.
     */
    private static void checkOverlaps(Checker c) {
        List<Zone> zones = c.d().zones.stream()
                .filter(z -> z.width() > 0 && z.height() > 0 && !(z.contents().equals("stamp") && !z.isWord()))
                .toList();
        for (int i = 0; i < zones.size(); i++) {
            Zone a = zones.get(i);
            for (int j = i + 1; j < zones.size(); j++) {
                Zone b = zones.get(j);
                int x = Math.min(a.right(), b.right()) - Math.max(a.col(), b.col());
                int y = Math.min(a.bottom(), b.bottom()) - Math.max(a.row(), b.row());
                double limit = OVERLAP_PART * Math.min(a.height(), b.height());
                if (x > limit && y > limit) {
                    c.add(Rule.NO_OVERLAP, a.name() + " (row " + a.row() + ") and " + b.name() + " (row " + b.row()
                            + ") overlap by " + x + "x" + y + " px");
                }
            }
        }
    }

    /**
     * Rule 3d. Two word zones are on one line when they share more than OVERLAP_PART of the smaller zone height, as in
     * rule 3c. Rule 3c finds zones that overlap. This rule finds words on one line with less than 1 pt between them,
     * for example a name and the order number after it with no space (RCPT-7).
     */
    private static void checkWordGaps(Checker c) {
        List<Zone> words = c.d().zones.stream().filter(z -> z.isWord() && z.width() > 0 && z.height() > 0)
                .sorted(Comparator.comparingInt(Zone::col)).toList();
        for (int i = 0; i < words.size(); i++) {
            Zone a = words.get(i);
            for (int j = i + 1; j < words.size(); j++) {
                Zone b = words.get(j);
                int y = Math.min(a.bottom(), b.bottom()) - Math.max(a.row(), b.row());
                int gap = b.col() - Math.min(a.right(), b.right());
                if (y > OVERLAP_PART * Math.min(a.height(), b.height()) && gap < MIN_WORD_GAP_PX) {
                    c.add(Rule.WORD_GAP, a.name() + " (col " + a.col() + ", row " + a.row() + ") and " + b.name()
                            + " (col " + b.col() + ", row " + b.row() + ") are on one line, " + gap + " px apart");
                }
            }
        }
    }

    /**
     * Rule 3e. A word touches a vertical line when its zone and the stroke of the line share a column of pixels, and
     * the line passes more than OVERLAP_PART of the word height. OCR then reads the line as a part of the word, for
     * example as the letter l (VAL-16, VAL-17, VAL-19). The scale is the scale of rule 3b.
     */
    private static void checkLines(Checker c) {
        Doc d = c.d();
        float sx = d.pageWidth / d.cropBox.getWidth();
        float sy = d.pageHeight / d.cropBox.getHeight();
        for (Zone z : d.zones) {
            if (!z.isWord() || z.width() <= 0 || z.height() <= 0) {
                continue;
            }
            for (VerticalLine line : d.lines) {
                float x = line.x() * sx;
                float half = line.width() / 2 * sx;
                float shared = Math.min(line.bottom() * sy, z.bottom()) - Math.max(line.top() * sy, z.row());
                if (shared > OVERLAP_PART * z.height() && z.right() >= x - half && z.col() <= x + half) {
                    c.add(Rule.ON_LINE, String.format(Locale.ROOT, "%s (col %d to %d, row %d) touches the line at"
                            + " x = %.1f px, rows %.0f to %.0f", z.name(), z.col(), z.right(), z.row(), x,
                            line.top() * sy, line.bottom() * sy));
                    break;
                }
            }
        }
    }

    // Rule 4. The check ignores white space, because text can wrap.
    private static void checkJsonOnPage(Checker c) {
        String page = compact(c.d().pageText);
        Map<String, String> strings = new LinkedHashMap<>();
        collectStrings("", c.d().json, strings);
        strings.forEach((path, value) -> {
            if (!compact(value).isEmpty() && !page.contains(compact(value))) {
                c.add(Rule.JSON_ON_PAGE, path + " '" + value + "' is not on the page");
            }
        });
    }

    private static void collectStrings(String path, JsonElement e, Map<String, String> out) {
        if (e.isJsonObject()) {
            e.getAsJsonObject().entrySet().forEach(en -> collectStrings(
                    path.isEmpty() ? en.getKey() : path + "." + en.getKey(), en.getValue(), out));
        } else if (e.isJsonArray()) {
            JsonArray a = e.getAsJsonArray();
            for (int i = 0; i < a.size(); i++) {
                collectStrings(path + "[" + i + "]", a.get(i), out);
            }
        } else if (e.isJsonPrimitive()) {
            out.put(path, e.getAsString());
        }
    }

    /** Removes white space. */
    private static String compact(String s) {
        StringBuilder b = new StringBuilder();
        s.codePoints().filter(cp -> !Character.isWhitespace(cp) && !Character.isSpaceChar(cp))
                .forEach(b::appendCodePoint);
        return b.toString();
    }

    /**
     * Rule 5 for documents with JSON. The rule checks a sum only when the JSON has all of its values. The total is the
     * subtotal plus the tax, minus the discount and the rounding adjustment of a receipt. A discount or a rounding
     * that the JSON does not have is zero.
     */
    private static void checkMoney(Checker c) {
        JsonObject total = c.d().json.getAsJsonObject("total");
        JsonArray items = c.d().json.getAsJsonArray("items");
        if (total == null) {
            return;
        }
        if (items != null && !items.isEmpty()) {
            checkSum(c, items, "total", total, "total_price");
            checkSum(c, items, "sub_total", total, "subtotal_price");
            checkSum(c, items, "tax", total, "tax_price");
            checkSum(c, items, "discount", total, "discount_price");
        }
        BigDecimal subtotal = amount(c, total, "subtotal_price");
        BigDecimal tax = amount(c, total, "tax_price");
        BigDecimal discount = Objects.requireNonNullElse(amount(c, total, "discount_price"), BigDecimal.ZERO);
        BigDecimal rounding = Objects.requireNonNullElse(amount(c, total, "rounding_price"), BigDecimal.ZERO);
        BigDecimal sum = amount(c, total, "total_price");
        // The employer keeps the income tax of a payslip back: the net pay is the net pay before tax minus the tax
        if (tax != null && c.d().type.equals("payslip")) {
            tax = tax.negate();
        }
        if (subtotal != null && tax != null && sum != null) {
            BigDecimal expected = subtotal.add(tax).subtract(discount).subtract(rounding);
            if (expected.compareTo(sum) != 0) {
                c.add(Rule.MONEY, "subtotal " + subtotal + " + tax " + tax + " - discount " + discount
                        + " - rounding " + rounding + " = " + expected + ", but total is " + sum);
            }
        }
        // Before RCPT-1, the receipt totals were 0.00, and the tax was minus the subtotal
        if (sum != null && sum.signum() <= 0) {
            c.add(Rule.MONEY, "the total is " + sum);
        }
        checkTotalInWords(c, total, sum);
        if (c.d().type.equals("payslip")) {
            checkSalaryTable(c, total);
        }
    }

    /**
     * Rule 5 for the salary table of a payslip (PAY-2, PAY-9). The lines are in the order of the page: the pay lines
     * down to the gross salary, the contributions, their totals, the net taxable salary, the contributions that are
     * not deductible, and the net pay before income tax. Each amount must be the value that the shown values give,
     * with one rounding to the cent (HALF_UP):
     * <ul>
     * <li>pay lines: the first line has the hours = the monthly pay / the hourly rate; a bonus = base x rate / 100;
     * overtime = hours x rate, and the rate of an "Overtime" line is 1.25 x the hourly rate (PAY-10); a line without a
     * rate has its base as the amount; a subtotal (no base and no rate) is the sum of the pay lines above it; the
     * gross salary (the last pay line) is the sum of the other pay lines,</li>
     * <li>contributions: amount = base x rate / 100 for the employee and for the employer; a line with a rate has a
     * base and an amount,</li>
     * <li>totals: the sums of the contribution amounts; net taxable = gross - the employee total; net pay before tax
     * = net taxable - the contributions that are not deductible,</li>
     * <li>the summary below the table: the same net taxable salary and net pay before tax, and the income tax = net
     * taxable x rate / 100.</li>
     * </ul>
     */
    private static void checkSalaryTable(Checker c, JsonObject total) {
        JsonArray array = c.d().json.getAsJsonArray("salary_lines");
        List<JsonObject> lines = array == null ? List.of()
                : array.asList().stream().map(JsonElement::getAsJsonObject).toList();
        // The pay lines are the lines above the first line without an employee amount, a heading of contributions
        int pay = 0;
        while (pay < lines.size() && lines.get(pay).has("employee_amount")) {
            pay++;
        }
        int net = headingIndex(lines, NET_TAXABLE);
        int beforeTax = headingIndex(lines, NET_BEFORE_TAX);
        if (pay == 0 || net < pay || beforeTax < net) {
            c.add(Rule.MONEY, "the salary table does not have the pay lines, the net taxable salary and the net pay"
                    + " before tax in this order");
            return;
        }
        BigDecimal sum = BigDecimal.ZERO;
        // 1.25 x the hourly rate of the first line, rounded to the cent
        BigDecimal overtimeRate = null;
        for (int i = 0; i < pay - 1; i++) {
            JsonObject line = lines.get(i);
            BigDecimal base = amount(c, line, "base");
            BigDecimal rate = amount(c, line, "salary_rate");
            BigDecimal value = amount(c, line, "employee_amount");
            if (heading(line).startsWith("Overtime")
                    && (rate == null || overtimeRate == null || rate.compareTo(overtimeRate) != 0)) {
                c.add(Rule.MONEY, "salary line " + i + " '" + heading(line) + "': the rate " + rate
                        + " is not 1.25 x the hourly rate = " + overtimeRate);
            }
            if (base == null && rate == null) {
                expect(c, i, line, "the sum of the pay lines above it", sum, value);
                continue;
            }
            if (i == 0 && base != null && rate != null) {
                expect(c, i, line, "the hours: amount / rate", value.divide(rate, 2, RoundingMode.HALF_UP), base);
                overtimeRate = rate.multiply(new BigDecimal("1.25")).setScale(2, RoundingMode.HALF_UP);
            } else if (rate == null) {
                expect(c, i, line, "the base", base, value);
            } else if (base == null || (value.compareTo(percent(base, rate)) != 0
                    && value.compareTo(base.multiply(rate).setScale(2, RoundingMode.HALF_UP)) != 0)) {
                c.add(Rule.MONEY, "salary line " + i + " '" + heading(line) + "': the amount " + value
                        + " is not base " + base + " x rate " + rate + " (/ 100)");
            }
            sum = sum.add(value);
        }
        BigDecimal gross = amount(c, lines.get(pay - 1), "employee_amount");
        if (pay > 1) {
            expect(c, pay - 1, lines.get(pay - 1), "the sum of the pay lines", sum, gross);
        }
        BigDecimal employee = BigDecimal.ZERO;
        BigDecimal employer = BigDecimal.ZERO;
        int i = pay;
        for (; i < net && !TOTAL_HEADINGS.contains(heading(lines.get(i))); i++) {
            employee = employee.add(checkContribution(c, i, lines.get(i), "salary_rate", "employee_amount"));
            employer = employer.add(checkContribution(c, i, lines.get(i), "employer_rate", "employer_amount"));
        }
        for (; i < net; i++) {
            JsonObject line = lines.get(i);
            if (line.has("employee_amount")) {
                expect(c, i, line, "the sum of the employee contributions", employee,
                        amount(c, line, "employee_amount"));
            }
            if (line.has("employer_amount")) {
                expect(c, i, line, "the sum of the employer contributions", employer,
                        amount(c, line, "employer_amount"));
            }
        }
        BigDecimal netTaxable = amount(c, lines.get(net), "employee_amount");
        expect(c, net, lines.get(net), "the gross salary - the employee contributions", gross.subtract(employee),
                netTaxable);
        BigDecimal notDeductible = BigDecimal.ZERO;
        for (i = net + 1; i < beforeTax; i++) {
            notDeductible = notDeductible.add(checkContribution(c, i, lines.get(i), "salary_rate", "employee_amount"));
        }
        BigDecimal netBeforeTax = amount(c, lines.get(beforeTax), "employee_amount");
        expect(c, beforeTax, lines.get(beforeTax), "net taxable - the contributions that are not deductible",
                netTaxable.subtract(notDeductible), netBeforeTax);
        // The summary below the table
        JsonObject payslip = c.d().json.getAsJsonObject("payslip");
        BigDecimal summaryTaxable = payslip == null ? null : amount(c, payslip, "net_taxable");
        if (summaryTaxable != null && summaryTaxable.compareTo(netTaxable) != 0) {
            c.add(Rule.MONEY, "payslip.net_taxable " + summaryTaxable + " is not the net taxable " + netTaxable);
        }
        BigDecimal subtotal = amount(c, total, "subtotal_price");
        if (subtotal != null && subtotal.compareTo(netBeforeTax) != 0) {
            c.add(Rule.MONEY, "total.subtotal_price " + subtotal + " is not the net pay before tax " + netBeforeTax);
        }
        BigDecimal taxRate = amount(c, total, "tax_rate");
        BigDecimal tax = amount(c, total, "tax_price");
        if (summaryTaxable != null && taxRate != null && tax != null
                && tax.compareTo(percent(summaryTaxable, taxRate)) != 0) {
            c.add(Rule.MONEY, "the income tax " + tax + " is not " + summaryTaxable + " x " + taxRate + " / 100 = "
                    + percent(summaryTaxable, taxRate));
        }
    }

    /** The amount of one side of a contribution: base x rate / 100. A line with a rate must have a base. */
    private static BigDecimal checkContribution(Checker c, int i, JsonObject line, String rateKey, String amountKey) {
        BigDecimal base = amount(c, line, "base");
        BigDecimal rate = amount(c, line, rateKey);
        BigDecimal value = amount(c, line, amountKey);
        if (rate != null) {
            if (base == null || value == null) {
                c.add(Rule.MONEY, "salary line " + i + " '" + heading(line) + "' has the rate " + rate + " but base "
                        + base + " and amount " + value);
            } else {
                expect(c, i, line, "base x " + rateKey + " / 100", percent(base, rate), value);
            }
        }
        return value == null ? BigDecimal.ZERO : value;
    }

    private static void expect(Checker c, int i, JsonObject line, String what, BigDecimal expected, BigDecimal value) {
        if (value == null || expected.compareTo(value) != 0) {
            c.add(Rule.MONEY, "salary line " + i + " '" + heading(line) + "' shows " + value + ", but " + what
                    + " is " + expected);
        }
    }

    private static BigDecimal percent(BigDecimal base, BigDecimal rate) {
        return base.multiply(rate).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
    }

    private static String heading(JsonObject line) {
        return line.has("heading") ? line.get("heading").getAsString() : "";
    }

    private static int headingIndex(List<JsonObject> lines, String heading) {
        for (int i = 0; i < lines.size(); i++) {
            if (heading(lines.get(i)).equals(heading)) {
                return i;
            }
        }
        return -1;
    }

    /** The violations of rule 5 in the JSON of a payslip. For a test that has the annotation and no files. */
    static List<String> payslipMoneyViolations(JsonObject json) {
        Doc d = new Doc("payslip", "payslip");
        d.json = json;
        d.pageText = "";
        List<Violation> out = new ArrayList<>();
        checkMoney(new Checker(d, out));
        return out.stream().map(Violation::detail).toList();
    }

    private static void checkSum(Checker c, JsonArray items, String itemKey, JsonObject total, String totalKey) {
        BigDecimal expected = amount(c, total, totalKey);
        BigDecimal sum = BigDecimal.ZERO;
        for (JsonElement item : items) {
            BigDecimal value = amount(c, item.getAsJsonObject(), itemKey);
            if (value == null || expected == null) {
                return;
            }
            sum = sum.add(value);
        }
        if (sum.compareTo(expected) != 0) {
            c.add(Rule.MONEY, "items " + itemKey + " add up to " + sum + ", but total." + totalKey + " is "
                    + expected);
        }
    }

    /** The amount in a JSON field, for example 12.50 in "12.50 Dhs", or null if the field is not set. */
    private static BigDecimal amount(Checker c, JsonObject o, String key) {
        if (!o.has(key) || o.get(key).isJsonNull()) {
            return null;
        }
        Matcher m = AMOUNT.matcher(o.get(key).getAsString());
        if (!m.find()) {
            c.add(Rule.MONEY, key + " '" + o.get(key).getAsString() + "' has no amount");
            return null;
        }
        return new BigDecimal(m.group());
    }

    /**
     * The page text "Total in Words: ... CUR" must spell the total of the JSON. The generators use the ICU spellout
     * rules, which are the same for all English locales.
     */
    private static void checkTotalInWords(Checker c, JsonObject total, BigDecimal sum) {
        String page = c.d().pageText;
        int at = page.toLowerCase(Locale.ROOT).indexOf("total in words:");
        if (at < 0) {
            return;
        }
        String printed = page.substring(at, Math.min(page.length(), at + 140)).trim();
        if (sum == null) {
            c.add(Rule.MONEY, "the page has '" + printed + "', but the JSON has no total_price");
            return;
        }
        String words = new RuleBasedNumberFormat(Locale.ENGLISH, RuleBasedNumberFormat.SPELLOUT).format(sum);
        String currency = total.has("currency") ? total.get("currency").getAsString() : "";
        String expected = compact("total in words: " + words + " " + currency).toLowerCase(Locale.ROOT);
        if (!compact(page).toLowerCase(Locale.ROOT).contains(expected)) {
            c.add(Rule.MONEY, "the total " + sum + " is '" + words + "', but the page has '" + printed + "'");
        }
    }

    // Rule 6: the word tags are EntityTag names, and the image zones have the names of the README (ANN-3)
    private static void checkTags(Checker c) {
        Map<String, Integer> words = new TreeMap<>();
        c.d().zones.stream().filter(Zone::isWord).forEach(z -> words.merge(z.tag(), 1, Integer::sum));
        words.forEach((tag, n) -> {
            if (!TAGS.contains(tag)) {
                c.add(Rule.TAGS, "tag '" + tag + "' (" + n + " words) is not an EntityTag");
            }
        });
        for (Zone z : c.d().zones) {
            if (!z.isWord() && (!z.tag().equals("img") || !IMAGE_NAME.matcher(z.contents()).matches())) {
                c.add(Rule.TAGS, "image zone '" + z.contents() + "' (" + z.tag() + ") does not have an image name");
            }
        }
    }

    /**
     * Rule 6 for the JSON: each JSON value is in the words that have the tag of its key. The words of a tag are joined
     * in the order of the XML, and the check ignores white space, as rule 4 does.
     */
    private static void checkJsonTags(Checker c) {
        Map<String, EntityTag> keyTags = JSON_TAGS.get(c.d().type);
        Map<String, StringBuilder> tagText = new HashMap<>();
        c.d().zones.stream().filter(Zone::isWord)
                .forEach(z -> tagText.computeIfAbsent(z.tag(), t -> new StringBuilder()).append(z.contents()));
        Map<String, String> strings = new LinkedHashMap<>();
        collectStrings("", c.d().json, strings);
        strings.forEach((path, value) -> {
            EntityTag tag = keyTags.get(path.replaceAll("\\[\\d+]", "[]"));
            if (tag == null) {
                c.add(Rule.TAGS, path + " has no tag in the README table");
            } else if (!compact(value).isEmpty()
                    && !tagText.getOrDefault(tag.name(), new StringBuilder()).toString().contains(compact(value))) {
                c.add(Rule.TAGS, path + " '" + value + "' is not in the words with the tag " + tag);
            }
        });
    }

    // Rule 7
    private static void checkDates(Checker c) {
        Doc d = c.d();
        try {
            LocalDateTime.parse(d.headerDate, HEADER_DATE_FORMAT);
        } catch (DateTimeParseException e) {
            c.add(Rule.DATES, "the XML header date '" + d.headerDate + "' is not MM/dd/yyyy HH:mm");
        }
        switch (d.type) {
            case "invoice" -> checkInvoiceDates(c);
            case "payslip" -> {
                checkTaggedDates(c, "PD", true, DATE_FORMATS);
                checkTaggedDates(c, "DS", false, DATE_FORMATS);
                checkTaggedDates(c, "PP", false, PERIOD_FORMATS);
            }
            default -> checkTaggedDates(c, "IDATE", true, DATE_FORMATS);
        }
    }

    // Rule 7 for invoices. Some layouts do not always show the invoice date or the due date. Thus both are optional.
    private static void checkInvoiceDates(Checker c) {
        JsonObject invoice = c.d().json == null ? null : c.d().json.getAsJsonObject("invoice");
        if (invoice == null) {
            return;
        }
        LocalDate issued = null;
        LocalDate due = null;
        if (invoice.has("invoice_date")) {
            issued = parseDate(c, "invoice.invoice_date", invoice.get("invoice_date").getAsString(), DATE_FORMATS);
        }
        if (invoice.has("invoice_due_date")) {
            due = parseDate(c, "invoice.invoice_due_date", invoice.get("invoice_due_date").getAsString(),
                    DATE_FORMATS);
        }
        if (issued != null && due != null && due.isBefore(issued)) {
            c.add(Rule.DATES, "the due date '" + invoice.get("invoice_due_date").getAsString()
                    + "' is before the invoice date '" + invoice.get("invoice_date").getAsString() + "'");
        }
    }

    /**
     * Dates in the XML: each group of words with the tag on one line is one date. Groups on two lines are two dates
     * that do not parse, which is the expected result when a date wraps (PAY-1).
     */
    private static void checkTaggedDates(Checker c, String tag, boolean required, List<DateTimeFormatter> formats) {
        List<String> dates = new ArrayList<>();
        Zone previous = null;
        for (Zone z : c.d().zones) {
            if (z.isWord() && z.tag().equals(tag)) {
                if (previous != null && previous.row() == z.row()) {
                    dates.set(dates.size() - 1, dates.getLast() + " " + z.contents());
                } else {
                    dates.add(z.contents());
                }
                previous = z;
            } else {
                previous = null;
            }
        }
        if (required && dates.isEmpty()) {
            c.add(Rule.DATES, "no date with the tag " + tag);
        }
        for (String date : dates) {
            parseDate(c, "tag " + tag, date, formats);
        }
    }

    /** Parses a date with the first format that fits, or adds a violation and returns null. */
    private static LocalDate parseDate(Checker c, String field, String text, List<DateTimeFormatter> formats) {
        for (DateTimeFormatter f : formats) {
            try {
                return LocalDate.parse(text.trim(), f);
            } catch (DateTimeParseException e) {
                // try the next format
            }
        }
        c.add(Rule.DATES, field + " '" + text + "' does not parse");
        return null;
    }

    // Rule 8 (ANN-6). A barcode zone has the name barcode:<digits>.
    private static void checkBarcodes(Checker c, BufferedImage image) {
        for (Zone z : c.d().zones) {
            Matcher m = BARCODE_CONTENTS.matcher(z.contents());
            if (z.isWord() || !m.matches()) {
                continue;
            }
            int margin = 20;
            int x = Math.max(0, z.col() - margin);
            int y = Math.max(0, z.row() - margin);
            BufferedImage crop = image.getSubimage(x, y, Math.min(image.getWidth(), z.right() + margin) - x,
                    Math.min(image.getHeight(), z.bottom() + margin) - y);
            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
            hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.EAN_13));
            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
            try {
                String read = new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(
                        new BufferedImageLuminanceSource(crop))), hints).getText();
                if (!read.equals(m.group(1))) {
                    c.add(Rule.BARCODE, "the annotation is " + m.group(1) + ", the barcode is " + read);
                }
            } catch (NotFoundException e) {
                c.add(Rule.BARCODE, "ZXing finds no barcode in the zone of " + z.contents());
            }
        }
    }

    /** The result of a validation, and its text report. */
    static final class Report {
        private final Path dir;
        private final Map<String, Integer> docsByType = new TreeMap<>();
        private final Map<String, Set<String>> layoutsByType = new TreeMap<>();
        private final List<Violation> violations = new ArrayList<>();
        // tag -> type -> words; tag -> layouts
        private final Map<String, Map<String, Integer>> tagWords = new TreeMap<>();
        private final Map<String, Set<String>> tagLayouts = new HashMap<>();

        private Report(Path dir) {
            this.dir = dir;
        }

        private void add(Doc d, List<Violation> found) {
            docsByType.merge(d.type, 1, Integer::sum);
            layoutsByType.computeIfAbsent(d.type, t -> new TreeSet<>()).add(d.layout);
            violations.addAll(found);
            for (Zone z : d.zones) {
                if (z.isWord()) {
                    tagWords.computeIfAbsent(z.tag(), t -> new TreeMap<>()).merge(d.type, 1, Integer::sum);
                    tagLayouts.computeIfAbsent(z.tag(), t -> new TreeSet<>()).add(d.layout);
                }
            }
        }

        int documents() {
            return docsByType.values().stream().mapToInt(Integer::intValue).sum();
        }

        List<Violation> enforcedViolations() {
            return violations.stream().filter(Violation::enforced).toList();
        }

        List<Violation> violations(Rule rule, String type) {
            return violations.stream().filter(v -> v.rule() == rule && v.type().equals(type)).toList();
        }

        String text() {
            StringBuilder b = new StringBuilder();
            b.append("TEST-1 output validation of ").append(dir).append(": ").append(documents())
                    .append(" documents\n");
            docsByType.forEach((type, n) -> b.append(String.format(Locale.ROOT, "  %-8s %3d  %s%n", type, n,
                    String.join(", ", layoutsByType.get(type)))));
            b.append(String.format(Locale.ROOT, "%n%-5s %-8s %-28s %10s %9s  %s%n", "Rule", "Type", "Status",
                    "Violations", "Documents", "Rule title"));
            List<String> notices = new ArrayList<>();
            for (Rule rule : Rule.values()) {
                for (String type : docsByType.keySet()) {
                    List<Violation> found = violations(rule, type);
                    String status = rule.status(type);
                    long docs = found.stream().map(Violation::stem).distinct().count();
                    b.append(String.format(Locale.ROOT, "%-5s %-8s %-28s %10d %5d/%-3d  %s%n", rule.id, type,
                            status.equals(ENFORCED) ? ENFORCED : "known bug " + status, found.size(), docs,
                            docsByType.get(type), rule.title));
                    if (!status.equals(ENFORCED) && found.isEmpty()) {
                        notices.add("Rule " + rule.id + " for " + type + "s is a known bug (" + status
                                + ") but has no violations here. A small batch can miss a bug. If " + status
                                + " is fixed, set the status to enforced.");
                    }
                }
            }
            b.append("\nKnown bugs, first 3 violations of each rule and type:\n");
            for (Rule rule : Rule.values()) {
                for (String type : docsByType.keySet()) {
                    if (!rule.status(type).equals(ENFORCED)) {
                        violations(rule, type).stream().limit(3).forEach(v -> b.append("  ")
                                .append(rule.status(type)).append(", ").append(v).append('\n'));
                    }
                }
            }
            List<Violation> enforced = enforcedViolations();
            b.append("\nViolations of enforced rules: ").append(enforced.size()).append('\n');
            enforced.forEach(v -> b.append("  ").append(v).append('\n'));
            b.append("\nNotices:").append(notices.isEmpty() ? " none\n" : "\n");
            notices.forEach(n -> b.append("  ").append(n).append('\n'));
            b.append("\nTag inventory for ANN-3 (rule 6): tag, words by type, layouts\n");
            tagWords.forEach((tag, byType) -> b.append(String.format(Locale.ROOT, "  %-28s %-38s %s%n",
                    tag.replace("\n", "\\n"), byType, String.join(", ", tagLayouts.get(tag)))));
            return b.toString();
        }
    }
}
