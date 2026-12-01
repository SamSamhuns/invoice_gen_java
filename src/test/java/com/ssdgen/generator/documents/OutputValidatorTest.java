package com.ssdgen.generator.documents;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ssdgen.generator.documents.PageImage.Renderer;
import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.PayslipModel;
import com.ssdgen.generator.documents.data.model.ReceiptModel;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.layout.amazon.AmazonLayout;
import com.ssdgen.generator.documents.layout.bdmobilier.BDmobilierLayout;
import com.ssdgen.generator.documents.layout.cdiscount.CdiscountLayout;
import com.ssdgen.generator.documents.layout.naturedecouvertes.NatureDecouvertesLayout;
import com.ssdgen.generator.documents.layout.payslip.GenericPayslipLayout;
import com.ssdgen.generator.documents.layout.receipt.GenericReceiptLayout;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Runs the output validator of TODO.md items TEST-1, TEST-4, TEST-6 and TEST-7. The first test generates a small batch
 * and validates it. The next tests validate words on one line (rule 3d), words on a vertical line (rule 3e), words on
 * a horizontal line or a thin filled line (rule 3f) and the overtime rate of a payslip (rule 5, VAL-18). The last test
 * validates the directory in the system property validate.dir, for example generated_data/admin.
 */
public class OutputValidatorTest {

    // The seeds and the time are fixed, thus each run validates the same documents.
    private static final ZonedDateTime NOW = ZonedDateTime.of(2019, 12, 30, 15, 4, 5, 0, ZoneOffset.UTC);

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void generatedBatchPassesTheEnforcedRules() throws Exception {
        Path dir = Paths.get("target/validator");
        Files.createDirectories(dir);
        try (Stream<Path> old = Files.list(dir)) {
            for (Path file : old.toList()) {
                Files.delete(file);
            }
        }
        // the 4 layouts of the web API, with the file names of the web API
        List<InvoiceLayout> layouts = List.of(new AmazonLayout(), new BDmobilierLayout(), new CdiscountLayout(),
                new NatureDecouvertesLayout());
        for (int i = 1; i <= 12; i++) {
            InvoiceLayout layout = layouts.get(i % layouts.size());
            String stem = "invoice_" + layout.name() + "_" + i;
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(i, NOW));
            InvoiceGenerator.getInstance().generateInvoice(layout, model, dir.resolve(stem + ".pdf"),
                    dir.resolve(stem + ".xml"), dir.resolve(stem + ".jpg"), dir.resolve(stem + ".json"),
                    Renderer.PDFBOX);
        }
        for (int i = 1; i <= 6; i++) {
            PayslipModel payslip = new PayslipModel.Generator().generate(GenerationContext.generate(100 + i, NOW));
            PayslipGenerator.getInstance().generatePayslip(new GenericPayslipLayout(), payslip,
                    dir.resolve("payslip_" + i + ".pdf"), dir.resolve("payslip_" + i + ".xml"),
                    dir.resolve("payslip_" + i + ".jpg"), dir.resolve("payslip_" + i + ".json"), null,
                    Renderer.PDFBOX);
            ReceiptModel receipt = new ReceiptModel.Generator().generate(GenerationContext.generate(200 + i, NOW));
            ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(), receipt,
                    dir.resolve("receipt_" + i + ".pdf"), dir.resolve("receipt_" + i + ".xml"),
                    dir.resolve("receipt_" + i + ".jpg"), dir.resolve("receipt_" + i + ".json"), null,
                    Renderer.PDFBOX);
        }
        assertEnforcedRulesPass(dir);
    }

    @Test
    public void wordsOnOneLineLessThan1PtApartAreAViolation() throws Exception {
        // The name and the order number of a receipt with the old code of RCPT-7 are 0 px apart. 1 pt is 4.17 px, and
        // the XML has whole pixels. The same two words on two lines are not on one line.
        String zone = "<DL_ZONE gedi_type=\"ocrx_word\" col=\"%d\" row=\"%d\" width=\"%d\" height=\"40\""
                + " contents=\"%s\" correctclass=\"undefined\"/>";
        for (int gap : new int[] {0, 3, 4}) {
            String zones = String.format(zone, 691, 83, 145, "GROUP")
                    + String.format(zone, 836 + gap, 83, 300, "(CD20140061330)")
                    + String.format(zone, 691, 200, 145, "GROUP")
                    + String.format(zone, 691, 240, 300, "(CD20140061330)");
            Files.writeString(tmp.getRoot().toPath().resolve("receipt_" + gap + ".xml"), "<GEDI><USER"
                    + " date=\"12/30/2019 15:04\"/><DL_DOCUMENT><DL_PAGE width=\"1500\" height=\"400\">" + zones
                    + "</DL_PAGE></DL_DOCUMENT></GEDI>");
        }
        OutputValidator.Report report = OutputValidator.validate(tmp.getRoot().toPath());
        assertEquals(List.of("receipt_0", "receipt_3"), report.violations(OutputValidator.Rule.WORD_GAP, "receipt")
                .stream().map(OutputValidator.Violation::stem).toList());
    }

    @Test
    public void wordOnAVerticalLineOfThePdfIsAViolation() throws Exception {
        // From y = 700 to 800 pt (rows 175 to 591 px): a line at x = 100 pt (416.6 px; the 1-pt stroke is 414.5 to
        // 418.7 px), the outline of a rectangle with a side at x = 300 pt (1249.8 px), and a filled rectangle of 1 pt
        // at x = 200 pt (833.2 px), which rule 3f checks
        Path dir = tmp.getRoot().toPath();
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.moveTo(100, 700);
                stream.lineTo(100, 800);
                stream.stroke();
                stream.addRect(300, 700, 50, 100);
                stream.stroke();
                stream.addRect(200, 700, 1, 100);
                stream.fill();
            }
            document.save(dir.resolve("invoice_Lines_1.pdf").toFile());
        }
        String zone = "<DL_ZONE gedi_type=\"ocrx_word\" col=\"%d\" row=\"%d\" width=\"%d\" height=\"40\""
                + " contents=\"%s\" correctclass=\"undefined\"/>";
        // "apart" starts 1 pt right of the line, and the line passes only 6 of the 40 px of "below"
        String zones = String.format(zone, 380, 300, 36, "touches") + String.format(zone, 423, 300, 60, "apart")
                + String.format(zone, 400, 585, 60, "below") + String.format(zone, 820, 300, 60, "filled")
                + String.format(zone, 1230, 300, 60, "outline");
        Files.writeString(dir.resolve("invoice_Lines_1.xml"), "<GEDI><USER date=\"12/30/2019 15:04\"/><DL_DOCUMENT>"
                + "<DL_PAGE width=\"2480\" height=\"3508\">" + zones + "</DL_PAGE></DL_DOCUMENT></GEDI>");
        assertEquals(List.of("'touches'", "'outline'"), OutputValidator.validate(dir)
                .violations(OutputValidator.Rule.ON_LINE, "invoice").stream()
                .map(v -> v.detail().substring(0, v.detail().indexOf(" ("))).toList());
    }

    @Test
    public void wordOnAHorizontalLineOrAThinFilledLineIsAViolation() throws Exception {
        // Words in Helvetica 10 pt: the word box is the font box, 11.56 pt high, and the baseline is 9.31 pt below its
        // top. Before the fix, the validator checked only the vertical lines that the PDF strokes (TEST-7).
        Path stem = tmp.getRoot().toPath().resolve("invoice_Lines_1");
        writePage(stem, (stream, writer) -> {
            for (ElementBox element : List.of(
                    // A line through the word, and a line on the top edge of the word box, 1.6 pt above the capitals
                    word(100, 800, "Strike"), new HorizontalLineBox(90, 793, 160, 0),
                    word(200, 800, "Top"), new HorizontalLineBox(190, 800, 240, 0),
                    // A line on the bottom edge of the word box touches the descender of y, not the letters of TOTAL
                    word(100, 760, "Quantity"), new HorizontalLineBox(90, 748.44f, 180, 0),
                    word(200, 760, "TOTAL"), new HorizontalLineBox(190, 748.44f, 250, 0),
                    // BorderBox fills a frame of 1 pt with two rectangles: a word on its left side, and a word inside
                    new BorderBox(Color.GRAY, Color.WHITE, 1, 100, 680, 150, 30), word(100.5f, 705, "Framed"),
                    word(180, 705, "Inside"),
                    // Filled bars of 1 pt: a bar below a word with a descender, and a bar through a word
                    new BorderBox(Color.GRAY, Color.GRAY, 1, 290, 748, 60, 1), word(300, 760, "Pay"),
                    new BorderBox(Color.GRAY, Color.GRAY, 1, 410, 740, 1, 30), word(400, 760, "Bar"),
                    // A background of 20 pt and a white bar are not lines
                    new BorderBox(Color.GRAY, Color.GRAY, 1, 390, 785, 60, 20), word(400, 800, "Head"),
                    new BorderBox(Color.WHITE, Color.WHITE, 0, 500, 740, 1, 30), word(490, 760, "White"),
                    // A line through a text without a zone, for example a watermark, which is not a word of the
                    // annotation
                    new HorizontalLineBox(90, 603, 140, 0))) {
                element.build(stream, writer);
            }
            stream.beginText();
            stream.setFont(StandardFonts.HELVETICA, 10);
            stream.newLineAtOffset(100, 600);
            stream.showText("Mark");
            stream.endText();
        });
        OutputValidator.Report report = OutputValidator.validate(stem.getParent());
        assertEquals(List.of(), report.violations(OutputValidator.Rule.ON_LINE, "invoice"));
        assertEquals(List.of("'Strike'", "'Quantity'", "'Framed'", "'Pay'", "'Bar'"), report
                .violations(OutputValidator.Rule.ON_OTHER_LINE, "invoice").stream()
                .map(v -> v.detail().substring(0, v.detail().indexOf(" ("))).toList());
    }

    // A word in Helvetica 10 pt, with the top left corner of its box at x, y
    private static SimpleTextBox word(float x, float y, String text) throws Exception {
        return new SimpleTextBox(StandardFonts.HELVETICA, 10, x, y, text);
    }

    /** Draws on a page. The elements write the zones of their words to the writer. */
    interface Drawing {
        void draw(PDPageContentStream stream, XMLStreamWriter writer) throws Exception;
    }

    /** Draws on an A4 page and writes the files stem.pdf and stem.xml, which the validator reads. */
    static void writePage(Path stem, Drawing drawing) throws Exception {
        StringWriter zones = new StringWriter();
        XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(zones);
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                GenerationContext.generate(1, NOW).runLayout(() -> drawing.draw(stream, writer));
            }
            document.save(stem + ".pdf");
        }
        writer.flush();
        Files.writeString(Path.of(stem + ".xml"), "<GEDI><USER date=\"12/30/2019 15:04\"/><DL_DOCUMENT><DL_PAGE"
                + " width=\"" + ElementBox.pixels(PDRectangle.A4.getWidth()) + "\" height=\""
                + ElementBox.pixels(PDRectangle.A4.getHeight()) + "\">" + zones + "</DL_PAGE></DL_DOCUMENT></GEDI>");
    }

    @Test
    public void overtimeRateThatIsNot125PercentOfTheHourlyRateIsAViolation() {
        // The hourly rate is 13.19, thus the overtime rate is round(1.25 x 13.19) = 16.49. The code before PAY-10 gave
        // the hourly rate + U(0, 10), for example 18.56. Before the fix, rule 5 checked only amount = hours x rate.
        for (String rate : List.of("16.49", "18.56")) {
            BigDecimal overtime = new BigDecimal("17.33").multiply(new BigDecimal(rate))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal gross = new BigDecimal("2000.00").add(overtime);
            // The pay lines end at the first line without an employee amount: the heading of the contributions
            JsonObject json = JsonParser.parseString("""
                    {"salary_lines": [
                      {"heading": "BASE SALARY", "base": "151.63", "salary_rate": "13.19",
                       "employee_amount": "2000.00"},
                      {"heading": "Overtime at 25%%", "base": "17.33", "salary_rate": "%s", "employee_amount": "%s"},
                      {"heading": "GROSS SALARY", "employee_amount": "%s"}, {"heading": "HEALTH"},
                      {"heading": "Net taxable", "employee_amount": "%3$s"},
                      {"heading": "NET PAY BEFORE INCOME TAX", "employee_amount": "%3$s"}],
                     "total": {}}""".formatted(rate, overtime, gross)).getAsJsonObject();
            assertEquals(rate, rate.equals("16.49") ? List.of() : List.of("salary line 1 'Overtime at 25%': the rate "
                    + "18.56 is not 1.25 x the hourly rate = 16.49"), OutputValidator.payslipMoneyViolations(json));
        }
    }

    @Test
    public void directoryPassesTheEnforcedRules() throws Exception {
        String dir = System.getProperty("validate.dir");
        Assume.assumeTrue("Set -Dvalidate.dir=<directory> to validate a directory", dir != null);
        assertEnforcedRulesPass(Paths.get(dir));
    }

    private static void assertEnforcedRulesPass(Path dir) throws Exception {
        OutputValidator.Report report = OutputValidator.validate(dir);
        System.out.println(report.text());
        assertTrue("No documents in " + dir, report.documents() > 0);
        List<OutputValidator.Violation> enforced = report.enforcedViolations();
        assertTrue(enforced.size() + " violations of enforced rules:\n"
                + enforced.stream().map(String::valueOf).collect(Collectors.joining("\n")), enforced.isEmpty());
    }
}
