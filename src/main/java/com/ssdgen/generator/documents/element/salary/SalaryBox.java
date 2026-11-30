package com.ssdgen.generator.documents.element.salary;

import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.model.PayslipAnnotModel;
import com.ssdgen.generator.documents.data.model.SalaryCotisationTable;
import com.ssdgen.generator.documents.data.model.SalaryLine;
import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.VAlign;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class SalaryBox extends ElementBox {

    // The space above each line of the table, and the smallest font size of the lines, in points (PAY-5)
    private static final float LINE_GAP = 5;
    private static final float MIN_FONT_SIZE = 5;
    /**
     * The padding in points on the left and on the right of the text of a cell, as in the product table of the
     * invoices. The texts of two cells on one line are 6 pt or more apart (PAY-14).
     */
    private static final float CELL_PADDING = 3;
    private final PDFont fontB;
    private final float fontSize;
    private final float posX;
    private final float posY;
    private VerticalContainer container;
    private final SalaryCotisationTable salaryContainer;
    private String[] chosenFormatForEval;
    private final Random rnd;
    private final PayslipAnnotModel annot;
    private final Map<String, String> headLabels = new HashMap<>();

    private static final List<String[]> tableFormat = new ArrayList<>();
    static {
        tableFormat.add(new String[] { "Rubrique", "Base", "TxSalarial", "CtSalarial", "TxPatrnl", "CotPatrnl" });
        tableFormat.add(new String[] { "Rubrique", "Base", "TxSalarial", "CtSalarial", "CotPatrnl" });
        tableFormat.add(
                new String[] { "Element", "Rubrique", "Base", "TxSalarial", "CtSalarial", "TxPatrnl", "CotPatrnl" });
    }

    private static final List<float[]> tableConfig = new ArrayList<>();
    static {
        tableConfig.add(new float[] { 190f, 40f, 70f, 70f, 70f, 70f });
        tableConfig.add(new float[] { 190f, 90f, 90f, 70f, 70f });
        tableConfig.add(new float[] { 40f, 190f, 40f, 70f, 70f, 70f, 70f });
    }

    public Random getRandom() {
        return rnd;
    }

    /**
     * The annotation gets a line for each line of the table, with the text of each cell that is not empty. The table
     * is not higher than maxHeight when the lines fit with a font size of at least 5 points: if the lines do not fit
     * with a gap of 5 points between them, the gap gets smaller, and then the font size (PAY-5).
     */
    public SalaryBox(float posX, float posY, SalaryCotisationTable salaryContainer, PDFont fontB, float fontSize,
            Random rnd, PayslipAnnotModel annot, float maxHeight) throws Exception {
        this.posX = posX;
        this.posY = posY;
        this.salaryContainer = salaryContainer;
        this.fontB = fontB;
        this.fontSize = fontSize;
        this.rnd = rnd;
        this.annot = annot;
        this.init(maxHeight);
    }

    private String getProductElement(SalaryLine salaryLine, String colName) {
        String salaryElement;
        switch (colName) {
            case "Element":
                if (salaryLine.getCodeElement() == 0)
                    salaryElement = "";
                else {
                    salaryElement = "" + salaryLine.getCodeElement();
                }
                break;
            case "Rubrique":
                salaryElement = salaryLine.getHeading();
                break;
            case "Base":
                salaryElement = amount(salaryLine.getBase());
                break;
            case "TxSalarial":
                salaryElement = amount(salaryLine.getSalaryRate());
                break;
            case "CtSalarial":
                salaryElement = amount(salaryLine.getEmployeeContributions());
                break;
            case "TxPatrnl":
                salaryElement = amount(salaryLine.getEmployerRate());
                break;
            case "CotPatrnl":
                salaryElement = amount(salaryLine.getEmployerContributions());
                break;

            default:
                return "Invalid Product Name";
        }
        return salaryElement;
    }

    // A value with two decimals. The page shows no value for null or zero.
    private static String amount(BigDecimal value) {
        return value == null || value.signum() == 0 ? "" : String.format(Locale.ROOT, "%.2f", value);
    }

    // Puts the text of a cell into the field of its column
    private static void annotate(PayslipAnnotModel.Line line, String colName, String text) {
        switch (colName) {
            case "Element" -> line.setCode(text);
            case "Rubrique" -> line.setHeading(text);
            case "Base" -> line.setBase(text);
            case "TxSalarial" -> line.setSalaryRate(text);
            case "CtSalarial" -> line.setEmployeeAmount(text);
            case "TxPatrnl" -> line.setEmployerRate(text);
            case "CotPatrnl" -> line.setEmployerAmount(text);
        }
    }

    private void init(float maxHeight) throws Exception {
        headLabels.put("Rubrique", salaryContainer.getHeadingHead());
        headLabels.put("Element", salaryContainer.getCodeElementHead());
        headLabels.put("Base", salaryContainer.getBaseHead());
        headLabels.put("TxSalarial", salaryContainer.getSalaryRateHead());
        headLabels.put("CtSalarial", salaryContainer.getEmployeeContrHead());
        headLabels.put("TxPatrnl", salaryContainer.getEmployerRateHead());
        headLabels.put("CotPatrnl", salaryContainer.getEmployerContrHead());

        int chosenFormatIndex = getRandom().nextInt(tableFormat.size());
        float[] configRow = tableConfig.get(chosenFormatIndex);
        String[] chosenFormat = tableFormat.get(chosenFormatIndex);
        chosenFormatForEval = chosenFormat;

        for (SalaryLine salaryLine : salaryContainer.getSalaryTableLines()) {
            PayslipAnnotModel.Line annotLine = new PayslipAnnotModel.Line();
            for (String colname : chosenFormat) {
                String salaryElement = getProductElement(salaryLine, colname);
                if (!salaryElement.isEmpty()) {
                    annotate(annotLine, colname, VerifCharEncoding.shownText(salaryElement, fontB));
                }
            }
            annot.getSalaryLines().add(annotLine);
        }

        // The largest font size with which the lines fit without a gap, then the largest gap that fits
        float size = fontSize;
        layOut(chosenFormat, configRow, size, 0);
        while (container.getBBox().getHeight() > maxHeight && size > MIN_FONT_SIZE) {
            size -= 0.5f;
            layOut(chosenFormat, configRow, size, 0);
        }
        float space = maxHeight - container.getBBox().getHeight();
        layOut(chosenFormat, configRow, size,
                Math.max(0, Math.min(LINE_GAP, space / salaryContainer.getSalaryTableLines().size())));
    }

    // Makes the rows of the table with the font size and the gap above each line. The cells come before the column
    // widths, because a column is as wide as the widest word of its cells.
    private void layOut(String[] chosenFormat, float[] configRow, float size, float gap) throws Exception {
        // The cells get the classes of their column (ANN-4)
        List<SimpleTextBox[]> rows = new ArrayList<>();
        SimpleTextBox[] headCells = new SimpleTextBox[chosenFormat.length];
        for (int i = 0; i < chosenFormat.length; i++) {
            headCells[i] = padded(new SimpleTextBox(fontB, size + 1, 0, 0, headLabels.get(chosenFormat[i]),
                    Color.black, null, HAlign.CENTER, EntityTag.header(chosenFormat[i])));
        }
        rows.add(headCells);
        for (SalaryLine salaryLine : salaryContainer.getSalaryTableLines()) {
            SimpleTextBox[] cells = new SimpleTextBox[chosenFormat.length];
            for (int i = 0; i < chosenFormat.length; i++) {
                cells[i] = padded(new SimpleTextBox(fontB, size, 0, 0, getProductElement(salaryLine, chosenFormat[i]),
                        Color.BLACK, null, HAlign.LEFT, EntityTag.item(chosenFormat[i])));
            }
            rows.add(cells);
        }
        float[] columns = columnWidths(configRow, rows);

        container = new VerticalContainer(posX, posY, 0);
        TableRowBox head = new TableRowBox(columns, 0, 0, VAlign.BOTTOM);
        head.setBackgroundColor(Color.LIGHT_GRAY);
        for (SimpleTextBox cell : headCells) {
            head.addElement(cell, false);
        }
        container.addElement(head);

        for (SimpleTextBox[] cells : rows.subList(1, rows.size())) {
            TableRowBox productLine = new TableRowBox(columns, 0, 0);
            for (SimpleTextBox cell : cells) {
                productLine.addElement(cell, false);
            }
            container.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 0, gap));
            container.addElement(productLine);
        }

        container.addElement(new HorizontalLineBox(0, 0, head.getBBox().getWidth(), 0));
        container.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 0, 5));
    }

    // Gives a cell the padding that keeps its text apart from the text of the next cell (PAY-14)
    private static SimpleTextBox padded(SimpleTextBox cell) {
        cell.setPadding(CELL_PADDING, 0, CELL_PADDING, 0);
        return cell;
    }

    /**
     * The widths of the columns. A column is at least as wide as the widest word of each of its cells, padding
     * included. Thus no word breaks (VAL-11), and the texts of two cells on one line are apart (PAY-14). The other
     * columns share the width that is left in the proportions of configRow, thus the table keeps its width.
     */
    private static float[] columnWidths(float[] configRow, List<SimpleTextBox[]> rows) throws IOException {
        float[] minWidths = new float[configRow.length];
        float width = 0;
        for (int i = 0; i < configRow.length; i++) {
            for (SimpleTextBox[] row : rows) {
                minWidths[i] = Math.max(minWidths[i], row[i].getWidestWordWidth());
            }
            width += configRow[i];
        }
        return TableRowBox.columnWidths(configRow, minWidths, width);
    }

    @Override
    public BoundingBox getBBox() {
        return container.getBBox();
    }

    @Override
    public void setWidth(float width) throws Exception {
        throw new Exception("Not allowed");
    }

    @Override
    public void setHeight(float height) throws Exception {
        throw new Exception("Not allowed");
    }

    @Override
    public void translate(float offsetX, float offsetY) {
        this.container.translate(offsetX, offsetY);
    }

    public void build(PDPageContentStream stream, XMLStreamWriter writer) throws Exception {
        this.container.build(stream, writer);
    }

    public String[] getChosenFormatForEval() {
        return chosenFormatForEval;
    }
}
