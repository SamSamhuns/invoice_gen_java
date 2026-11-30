package com.ssdgen.generator.documents.element.footer;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.model.IDNumbers;
import com.ssdgen.generator.documents.data.model.PayslipAnnotModel;
import com.ssdgen.generator.documents.data.model.PayslipModel;
import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.container.HorizontalContainer;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.line.VerticalLineBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.math.BigDecimal;
import java.util.Locale;

public class SumUpSalaryPayslipBox extends ElementBox {

    private PDFont font;
    private PDFont fontB;
    private float fontSize;
    private PayslipModel model;
    private VerticalContainer container;
    private HorizontalContainer hcontainer;
    private PDDocument document;
    private IDNumbers idnumObj;
    private String[] idNames;
    private PayslipAnnotModel annot;

    public SumUpSalaryPayslipBox(HorizontalContainer hcontainer) {
        this.hcontainer = hcontainer;
    }

    public SumUpSalaryPayslipBox(VerticalContainer container) {
        this.container = container;
    }

    /** The annotation gets the text of each block that the page shows. Call a block method only for such a block. */
    public SumUpSalaryPayslipBox(PDFont font, PDFont fontB, float fontSize, PayslipModel model, PDDocument document,
            PayslipAnnotModel annot) {
        this.font = font;
        this.fontB = fontB;
        this.fontSize = fontSize;
        this.model = model;
        this.document = document;
        this.annot = annot;
        this.container = new VerticalContainer(0, 0, 0);
        this.hcontainer = new HorizontalContainer(0, 0);
        this.idnumObj = model.getCompany().getIdNumbers();
    }

    // The net pay before income tax, as the page shows it
    private String netBeforeTax() {
        return String.format(Locale.ROOT, "%.2f", model.getSalaryTable().getNetSalary());
    }

    public VerticalContainer getNetAvantImpotBlock() throws Exception {
        float[] configRow = { 240f, 90f };
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer container = new HorizontalContainer(0, 0);
        SimpleTextBox emptyBox = new SimpleTextBox(StandardFonts.HELVETICA, fontSize, 0, 0, "", Color.BLACK, null,
                HAlign.CENTER);

        idContainer.addElement(new HorizontalLineBox(0, 0, configRow[0] + configRow[1] + 15, 0));
        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0, model.getSumUpSalary().getNetAvantImpotLabel());
        // Label.setEntityName("NSBH");
        Label.setPadding(0, 0, 2, 0);
        Label.setWidth(configRow[0]);
        container.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, netBeforeTax());
        Value.setEntityName("NSB");
        annot.getTotal().setSubtotalPrice(VerifCharEncoding.shownText(netBeforeTax(), font));
        Value.setPadding(0, 0, 3, 0);
        Value.setWidth(configRow[1]);
        container.addElement(Value);

        idContainer.addElement(container);
        idContainer.addElement(emptyBox);
        idContainer.addElement(new HorizontalLineBox(0, 0, configRow[0] + configRow[1] + 15, 0));
        idContainer.addElement(new VerticalLineBox(0, 0, 0, idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        idContainer.addElement(new VerticalLineBox(0, 0, configRow[0], idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        // idContainer.addElement(new VerticalLineBox(0,0, configRow[0]+configRow[1]+15,
        // idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()

        return idContainer;
    }

    /** tax: the income tax as the page shows it. The net pay is the shown net pay before tax minus the shown tax. */
    public VerticalContainer getNetAPayerBlock(String tax) throws Exception {
        float[] configRow = { 240f, 90f };
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer container = new HorizontalContainer(0, 0);
        SimpleTextBox emptyBox = new SimpleTextBox(StandardFonts.HELVETICA, fontSize, 0, 0, "", Color.BLACK, null,
                HAlign.CENTER);

        idContainer.addElement(new HorizontalLineBox(0, 0, configRow[0] + configRow[1] + 15, 0));

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0, model.getSumUpSalary().getNetApayerLabel());
        // Label.setEntityName("NSH");
        Label.setPadding(0, 0, 2, 0);
        Label.setWidth(configRow[0]);
        container.addElement(Label);
        String netPay = new BigDecimal(netBeforeTax()).subtract(new BigDecimal(tax)).toPlainString();
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, netPay);
        Value.setEntityName("NS");
        annot.getTotal().setTotalPrice(VerifCharEncoding.shownText(netPay, font));
        Value.setPadding(0, 0, 3, 0);
        Value.setWidth(configRow[1]);
        container.addElement(Value);
        idContainer.addElement(container);
        idContainer.addElement(emptyBox);
        idContainer.addElement(new HorizontalLineBox(0, 0, configRow[0] + configRow[1] + 15, 0));
        idContainer.addElement(new VerticalLineBox(0, 0, 0, idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        idContainer.addElement(new VerticalLineBox(0, 0, configRow[0], idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        // idContainer.addElement(new VerticalLineBox(0,0, configRow[0]+configRow[1]+15,
        // idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()

        return idContainer;
    }

    public VerticalContainer getSumUpSalaryTable1() throws Exception {
        float[] configRow = { 90f, 80f, 80f, 80f };
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer titleContainer = new HorizontalContainer(0, 0);
        HorizontalContainer acquis = new HorizontalContainer(0, 0);

        idContainer.addElement(new HorizontalLineBox(0, 0, getNetAvantImpotBlock().getBBox().getWidth() + 10, 0));

        idContainer.addElement(getNetAvantImpotBlock());

        idContainer.addElement(new HorizontalLineBox(0, 0, getNetAvantImpotBlock().getBBox().getWidth() + 10, 0));

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0, "Income tax");
        Label.setPadding(0, 0, 2, 0);
        Label.setWidth(configRow[0]);
        titleContainer.addElement(Label);

        SimpleTextBox Label1 = new SimpleTextBox(font, fontSize, 0, 0, "Taxable income");
        Label1.setPadding(0, 0, 2, 0);
        Label1.setWidth(configRow[1]);
        titleContainer.addElement(Label1);

        SimpleTextBox Label2 = new SimpleTextBox(font, fontSize, 0, 0, "Standard rate");
        Label2.setPadding(0, 0, 2, 0);
        Label2.setWidth(configRow[2]);
        titleContainer.addElement(Label2);

        SimpleTextBox Label3 = new SimpleTextBox(font, fontSize, 0, 0, "Amount");
        Label3.setPadding(0, 0, 2, 0);
        Label3.setWidth(configRow[3]);
        titleContainer.addElement(Label3);

        idContainer.addElement(titleContainer);

        idContainer.addElement(new HorizontalLineBox(0, 0, getNetAvantImpotBlock().getBBox().getWidth() + 10, 0));

        // Ecquis
        SimpleTextBox Label4 = new SimpleTextBox(font, fontSize, 0, 0, "Income tax withheld at source");
        Label4.setPadding(0, 0, 2, 0);
        Label4.setWidth(configRow[0]);
        acquis.addElement(Label4);

        String netTaxable = String.format(Locale.ROOT, "%.2f", model.getSalaryTable().getNetImposabel());
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, netTaxable);
        Value.setEntityName("NSI");
        annot.getPayslip().setNetTaxable(VerifCharEncoding.shownText(netTaxable, font));
        Value.setPadding(0, 0, 3, 0);
        Value.setWidth(configRow[1]);
        acquis.addElement(Value);

        float taux = 10 + model.getRandom().nextFloat() * 10;
        String rate = String.format(Locale.ROOT, "%.2f", taux);
        SimpleTextBox Value1 = new SimpleTextBox(font, fontSize, 0, 0, rate);
        annot.getTotal().setTaxRate(VerifCharEncoding.shownText(rate, font));
        // Value.setEntityName("S" + idName.toUpperCase());
        Value1.setPadding(0, 0, 3, 0);
        Value1.setWidth(configRow[2]);
        acquis.addElement(Value1);

        float impot = model.getSalaryTable().getNetImposabel() * taux / 100;
        String tax = String.format(Locale.ROOT, "%.2f", impot);
        SimpleTextBox Value2 = new SimpleTextBox(font, fontSize, 0, 0, tax);
        annot.getTotal().setTaxPrice(VerifCharEncoding.shownText(tax, font));
        // Value.setEntityName("S" + idName.toUpperCase());
        Value2.setPadding(0, 0, 3, 0);
        Value2.setWidth(configRow[3]);
        acquis.addElement(Value2);

        idContainer.addElement(acquis);

        idContainer.addElement(new HorizontalLineBox(0, 0, getNetAvantImpotBlock().getBBox().getWidth() + 10, 0));

        idContainer.addElement(getNetAPayerBlock(tax));

        idContainer.addElement(new HorizontalLineBox(0, 0, getNetAvantImpotBlock().getBBox().getWidth() + 10, 0));
        idContainer.addElement(new VerticalLineBox(0, 0, 0, idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        idContainer.addElement(new VerticalLineBox(0, 0, getNetAvantImpotBlock().getBBox().getWidth() + 10,
                idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()

        return idContainer;
    }

    public VerticalContainer getSumUpSalaryTable2() throws Exception {
        float[] configRow = { 170f, 110f, 110f, 110f };
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer titleContainer = new HorizontalContainer(0, 0);
        HorizontalContainer encours = new HorizontalContainer(0, 0);
        HorizontalContainer encours1 = new HorizontalContainer(0, 0);
        HorizontalContainer acquis = new HorizontalContainer(0, 0);

        idContainer.addElement(new HorizontalLineBox(0, 0, 500, 0));

        idContainer.addElement(getNetAvantImpotBlock());

        idContainer.addElement(new HorizontalLineBox(0, 0, 500, 0));

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0, "Income tax");
        Label.setPadding(0, 0, 2, 0);
        Label.setWidth(configRow[0]);
        titleContainer.addElement(Label);

        SimpleTextBox Label1 = new SimpleTextBox(font, fontSize, 0, 0, "Taxable income");
        Label1.setPadding(0, 0, 2, 0);
        Label1.setWidth(configRow[1]);
        titleContainer.addElement(Label1);

        SimpleTextBox Label2 = new SimpleTextBox(font, fontSize, 0, 0, "Standard rate");
        Label2.setPadding(0, 0, 2, 0);
        Label2.setWidth(configRow[2]);
        titleContainer.addElement(Label2);

        SimpleTextBox Label3 = new SimpleTextBox(font, fontSize, 0, 0, "Amount");
        Label3.setPadding(0, 0, 2, 0);
        Label3.setWidth(configRow[3]);
        titleContainer.addElement(Label3);

        idContainer.addElement(titleContainer);

        idContainer.addElement(new HorizontalLineBox(0, 0, 500, 0));

        // Ecquis
        SimpleTextBox Label4 = new SimpleTextBox(font, fontSize, 0, 0, "Income tax withheld at source");
        Label4.setPadding(0, 0, 2, 0);
        Label4.setWidth(configRow[0]);
        acquis.addElement(Label4);

        String netTaxable = String.format(Locale.ROOT, "%.2f", model.getSalaryTable().getNetImposabel());
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, netTaxable);
        Value.setEntityName("NSI");
        annot.getPayslip().setNetTaxable(VerifCharEncoding.shownText(netTaxable, font));
        Value.setPadding(0, 0, 3, 0);
        Value.setWidth(configRow[1]);
        acquis.addElement(Value);

        float taux = 10 + model.getRandom().nextFloat() * 10;
        String rate = String.format(Locale.ROOT, "%.2f", taux);
        SimpleTextBox Value1 = new SimpleTextBox(font, fontSize, 0, 0, rate);
        annot.getTotal().setTaxRate(VerifCharEncoding.shownText(rate, font));
        // Value.setEntityName("S" + idName.toUpperCase());
        Value1.setPadding(0, 0, 3, 0);
        Value1.setWidth(configRow[2]);
        acquis.addElement(Value1);

        float impot = model.getSalaryTable().getNetImposabel() * taux / 100;
        String tax = String.format(Locale.ROOT, "%.2f", impot);
        SimpleTextBox Value2 = new SimpleTextBox(font, fontSize, 0, 0, tax);
        annot.getTotal().setTaxPrice(VerifCharEncoding.shownText(tax, font));
        // Value.setEntityName("S" + idName.toUpperCase());
        Value2.setPadding(0, 0, 3, 0);
        Value2.setWidth(configRow[3]);
        acquis.addElement(Value2);

        idContainer.addElement(acquis);

        idContainer.addElement(new HorizontalLineBox(0, 0, 500, 0));

        idContainer.addElement(getNetAPayerBlock(tax));

        idContainer.addElement(new HorizontalLineBox(0, 0, 500, 0));
        idContainer.addElement(new VerticalLineBox(0, 0, 0, idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        idContainer.addElement(new VerticalLineBox(0, 0, 500, idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()

        return idContainer;
    }

    @Override
    public BoundingBox getBBox() {
        if (container != null)
            return container.getBBox();
        return hcontainer.getBBox();
    }

    @Override
    public void setWidth(float width) throws Exception {
        if (container == null)
            hcontainer.getBBox().setWidth(width);
        else
            container.getBBox().setWidth(width);
    }

    @Override
    public void setHeight(float height) throws Exception {
        throw new Exception("Not allowed");
    }

    @Override
    public void translate(float offsetX, float offsetY) {
        if (container == null)
            hcontainer.translate(offsetX, offsetY);
        else
            container.translate(offsetX, offsetY);
    }

    @Override
    public void build(PDPageContentStream stream, XMLStreamWriter writer) throws Exception {
        if (container == null)
            hcontainer.build(stream, writer);
        else
            container.build(stream, writer);
    }
}
