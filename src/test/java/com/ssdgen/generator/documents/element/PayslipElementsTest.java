package com.ssdgen.generator.documents.element;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.model.EmployeeInformation;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.PayslipAnnotModel;
import com.ssdgen.generator.documents.data.model.PayslipModel;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.footer.SumUpSalaryPayslipBox;
import com.ssdgen.generator.documents.element.head.CompanyInfoBoxPayslip;
import com.ssdgen.generator.documents.element.head.EmployeeInfoPayslipBox;
import com.ssdgen.generator.documents.element.head.LeaveInfoPayslipBox;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.line.VerticalLineBox;
import org.apache.pdfbox.contentstream.operator.Operator;
import org.apache.pdfbox.cos.COSNumber;
import org.apache.pdfbox.pdfparser.PDFStreamParser;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.Test;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;

/**
 * Regression tests for the elements of payslips: lines and images in containers (PAY-3), the ID numbers of the company
 * (PAY-3), the leave date (PAY-4), the net pay (PAY-2), the values of the employee information (PAY-6) and the
 * qualification (PAY-7). The tests that make a payslip model use the resource bundle. Without the bundle, JUnit skips
 * them.
 */
public class PayslipElementsTest {

    private static final ZonedDateTime NOW = ZonedDateTime.of(2019, 12, 30, 15, 4, 5, 0, ZoneOffset.UTC);

    @Test
    public void linesInAContainerMoveWithTheContainer() throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            VerticalContainer container = new VerticalContainer(0, 0, 0);
            container.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 0, 40));
            container.addElement(new HorizontalLineBox(0, 0, 100, 0));
            container.addElement(new VerticalLineBox(0, 0, 60, container.getBBox().getHeight()));
            container.translate(30, 800);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                container.build(stream, null);
            }
            // Before the fix, the lines went to the points x = 100 and y = 40 of the page: the horizontal line was
            // 70 long, and the vertical line went down to the bottom of the page.
            assertEquals(List.of("30 760 130 760", "90 760 90 800"), segments(page));
        }
    }

    @Test
    public void imageInAContainerIsInItsSlot() throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            VerticalContainer container = new VerticalContainer(0, 0, 0);
            container.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 0, 40));
            container.addElement(new ImageBox(LosslessFactory.createFromImage(document,
                    new BufferedImage(4, 2, BufferedImage.TYPE_INT_RGB)), 0, 0, 20, 10, "logo"));
            container.translate(30, 800);
            StringWriter xml = new StringWriter();
            XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(xml);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                GenerationContext.generate(1, NOW).runLayout(() -> container.build(stream, writer));
            }
            writer.flush();
            // The slot of the image starts 40 below the top of the container, at y = 760. Before the fix, the image
            // went up from y = 760 to 770, and the XML zone had row 300.
            assertEquals(List.of("20 0 0 10 30 750"), imageMatrices(page));
            assertTrue(xml.toString(), xml.toString().contains("col=\"124\" row=\"341\" width=\"83\" height=\"41\""));
        }
    }

    @Test
    public void companyIdBlockShowsOnlyTheNumbersThatTheCompanyHas() throws Exception {
        requireBundle();
        for (int seed = 0; seed < 20; seed++) {
            GenerationContext ctx = GenerationContext.generate(seed, NOW);
            PayslipModel model = new PayslipModel.Generator().generate(ctx);
            try (PDDocument document = new PDDocument()) {
                CompanyInfoBoxPayslip box = new CompanyInfoBoxPayslip(StandardFonts.HELVETICA,
                        StandardFonts.HELVETICA_BOLD, 9, model, document);
                String text = shownText(ctx, document, box.getCompanyIdBlock(new PayslipAnnotModel().getVendor()));
                // UAE companies have no Siret, NAF (APE), Siren or RCS number. Before the fix, the block showed the
                // labels of these numbers with no value.
                for (String label : List.of("Siret", "Siren", "NAF", "APE", "RCS")) {
                    assertFalse("seed " + seed + ": " + text, text.contains(label));
                }
            }
        }
    }

    @Test
    public void employeeTablesNameEachOfTheirBlocks() throws Exception {
        requireBundle();
        PayslipModel model = new PayslipModel.Generator().generate(GenerationContext.generate(1, NOW));
        EmployeeInfoPayslipBox box = new EmployeeInfoPayslipBox(StandardFonts.HELVETICA, StandardFonts.HELVETICA_BOLD,
                9, model, new PayslipAnnotModel());
        // The evaluation file has one class for each block that the table shows, in the order of the blocks: the rows
        // of table 1, the lines of table 2 and the columns of tables 3 to 8. A value has the same class in all the
        // tables. Before the fix, table 3 had no class for the registration number, the hourly rate was "HourRate" in
        // table 1, and the minimum coefficient was "MinCoeff" in table 8. Before an earlier fix, table 7 had
        // "Assignement" two times, no "Coeff" and "Hourlyrate".
        List<Block> tables = List.of(EmployeeInfoPayslipBox::getEmployeeInformationTable1,
                EmployeeInfoPayslipBox::getEmployeeInformationTable2,
                EmployeeInfoPayslipBox::getEmployeeInformationTable3,
                EmployeeInfoPayslipBox::getEmployeeInformationTable4,
                EmployeeInfoPayslipBox::getEmployeeInformationTable5,
                EmployeeInfoPayslipBox::getEmployeeInformationTable6,
                EmployeeInfoPayslipBox::getEmployeeInformationTable7,
                EmployeeInfoPayslipBox::getEmployeeInformationTable8);
        List<String> columns6And7 = List.of("Assignement", "Job", "Coeff", "Classification", "CoeffMin", "MonthlyPay",
                "TimeTable", "HourlyRate", "MonthlyPayRef");
        List<List<String>> classes = List.of(
                List.of("Code", "SSCN", "Job", "TimeTable", "Qualif", "HourlyRate", "Echelon", "Coeff"),
                List.of("RegNumber", "ESSN", "DateStart", "Job", "Qualif", "Coeff", "SSCN", "contract"),
                List.of("RegNumber", "DateStart", "Job", "Qualif", "Classification", "SSCN", "DateSeniority", "Coeff"),
                List.of("DateStart", "Job", "Qualif", "TimeTable", "HourlyRate", "Classification", "Coeff", "SSCN"),
                List.of("RegNumber", "DateStart", "Job", "Qualif", "ESSN", "DateSeniority", "Classification", "Coeff"),
                columns6And7, columns6And7,
                List.of("CoeffMin", "ESSN", "Job", "Echelon", "TimeTable", "HourlyRate"));
        for (int i = 0; i < tables.size(); i++) {
            tables.get(i).of(box);
            assertEquals("table " + (i + 1), classes.get(i), box.getListOptClasses());
        }
    }

    @Test
    public void leaveDateHasAPayslipDateFormat() throws Exception {
        requireBundle();
        GenerationContext ctx = GenerationContext.generate(3, NOW);
        PayslipModel model = new PayslipModel.Generator().generate(ctx);
        try (PDDocument document = new PDDocument()) {
            LeaveInfoPayslipBox box = new LeaveInfoPayslipBox(StandardFonts.HELVETICA, StandardFonts.HELVETICA_BOLD,
                    9, model);
            String text = shownText(ctx, document, box.getLeaveDateBlock());
            // Before the fix, the block showed Date.toString(), for example "Mon Dec 30 15:04:05 UTC 2019"
            assertTrue(text, EmployeeInformation.Generator.dateFormats.stream()
                    .anyMatch(format -> text.contains(compact(format.format(NOW.toLocalDate())))));
        }
    }

    @Test
    public void netPayIsTheShownNetPayBeforeTaxMinusTheShownTax() throws Exception {
        requireBundle();
        for (int seed = 0; seed < 100; seed++) {
            PayslipModel model = new PayslipModel.Generator().generate(GenerationContext.generate(seed, NOW));
            PayslipAnnotModel annot = new PayslipAnnotModel();
            try (PDDocument document = new PDDocument()) {
                new SumUpSalaryPayslipBox(StandardFonts.HELVETICA, StandardFonts.HELVETICA_BOLD, 9, model, annot)
                        .getSumUpSalaryTable1();
            }
            InvoiceAnnotModel.Total total = annot.getTotal();
            BigDecimal expected = new BigDecimal(total.getSubtotalPrice()).subtract(new BigDecimal(total.getTaxPrice()));
            // Before the fix, the net pay was the rounded difference of the amounts before rounding. Thus it could be
            // one cent different from the difference of the amounts that the page shows.
            assertEquals("seed " + seed + ": " + expected + " and " + total.getTotalPrice(), 0,
                    expected.compareTo(new BigDecimal(total.getTotalPrice())));
        }
    }

    @Test
    public void hourlyRateHoursAndReferenceSalaryShowAValue() throws Exception {
        requireBundle();
        for (int seed = 0; seed < 20; seed++) {
            GenerationContext ctx = GenerationContext.generate(seed, NOW);
            PayslipModel model = new PayslipModel.Generator().generate(ctx);
            // Before the fix, the model had no value for these labels. Thus the page showed the label only (PAY-6).
            for (Block block : List.<Block>of(EmployeeInfoPayslipBox::getHourlyRateBlock,
                    EmployeeInfoPayslipBox::getTimeTableBlock, EmployeeInfoPayslipBox::getMonthlyPayRefBlock)) {
                String text = employeeInfoText(ctx, model, block);
                assertTrue("seed " + seed + ": " + text, text.matches(".*\\d+\\.\\d{2}"));
            }
            // Before the fix, the table showed the label of the release date, "Released on :" or "Released Date"
            String table = employeeInfoText(ctx, model, EmployeeInfoPayslipBox::getEmployeeInformationTable4);
            assertFalse("seed " + seed + ": " + table, table.contains("Released"));
        }
    }

    @Test
    public void qualificationShowsTheQualificationOfTheJob() throws Exception {
        requireBundle();
        for (int seed = 0; seed < 20; seed++) {
            GenerationContext ctx = GenerationContext.generate(seed, NOW);
            PayslipModel model = new PayslipModel.Generator().generate(ctx);
            String text = employeeInfoText(ctx, model, EmployeeInfoPayslipBox::getQualifBlock);
            // Before the fix, the block showed the assignment number, for example "Qualification : 042" (PAY-7)
            assertTrue("seed " + seed + ": " + text,
                    text.matches("Qualification:(Worker|Employee|Intermediate|Supervisor|Executive)"));
        }
    }

    /** An element of the employee information box. */
    private interface Block {
        ElementBox of(EmployeeInfoPayslipBox box) throws Exception;
    }

    // The text of an element of the employee information box, on a page of its own
    private static String employeeInfoText(GenerationContext ctx, PayslipModel model, Block block) throws Exception {
        try (PDDocument document = new PDDocument()) {
            EmployeeInfoPayslipBox box = new EmployeeInfoPayslipBox(StandardFonts.HELVETICA,
                    StandardFonts.HELVETICA_BOLD, 9, model, new PayslipAnnotModel());
            return shownText(ctx, document, block.of(box));
        }
    }

    // The line segments (x1 y1 x2 y2) of the content stream of the page
    private static List<String> segments(PDPage page) throws Exception {
        List<String> segments = new ArrayList<>();
        List<Float> operands = new ArrayList<>();
        String start = null;
        for (Object token : new PDFStreamParser(page).parse()) {
            if (token instanceof COSNumber number) {
                operands.add(number.floatValue());
            } else if (token instanceof Operator operator) {
                if (operator.getName().equals("m")) {
                    start = format(operands);
                } else if (operator.getName().equals("l")) {
                    segments.add(start + " " + format(operands));
                }
                operands.clear();
            }
        }
        return segments;
    }

    // The transformation matrices (cm operator) of the content stream of the page. drawImage gives one for each image.
    private static List<String> imageMatrices(PDPage page) throws Exception {
        List<String> matrices = new ArrayList<>();
        List<Float> operands = new ArrayList<>();
        for (Object token : new PDFStreamParser(page).parse()) {
            if (token instanceof COSNumber number) {
                operands.add(number.floatValue());
            } else if (token instanceof Operator operator) {
                if (operator.getName().equals("cm")) {
                    matrices.add(format(operands));
                }
                operands.clear();
            }
        }
        return matrices;
    }

    private static String format(List<Float> numbers) {
        return String.join(" ", numbers.stream().map(n -> String.format(Locale.ROOT, "%.0f", n)).toList());
    }

    // The text that the page shows for the element, without white space and hyphens. Text can wrap (PAY-1), and
    // wrapping adds hyphens.
    private static String shownText(GenerationContext ctx, PDDocument document, ElementBox element) throws Exception {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        element.translate(30, 800);
        XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(new StringWriter());
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            ctx.runLayout(() -> element.build(stream, writer));
        }
        return compact(new PDFTextStripper().getText(document));
    }

    private static String compact(String text) {
        return text.replaceAll("[\\s-]", "");
    }

    private static void requireBundle() {
        assumeNotNull(PayslipElementsTest.class.getClassLoader().getResource("common"));
    }
}
