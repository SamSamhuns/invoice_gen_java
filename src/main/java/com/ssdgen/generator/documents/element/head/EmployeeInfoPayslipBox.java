package com.ssdgen.generator.documents.element.head;

import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.model.PayslipAnnotModel;
import com.ssdgen.generator.documents.data.model.PayslipModel;
import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.container.HorizontalContainer;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.line.VerticalLineBox;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EmployeeInfoPayslipBox extends ElementBox {

    private PDFont font;
    private PDFont fontB;
    private float fontSize;
    private PayslipModel model;
    private VerticalContainer container;
    private HorizontalContainer hcontainer;
    private List<String> listOptClasses;
    private PayslipAnnotModel annot;
    // The formats of the pay period, and of the first and the last day of the period
    private static final List<DateTimeFormatter> periodFormats = List.of(
            DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MM/yyyy", Locale.ENGLISH));
    private static final DateTimeFormatter periodDayFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    /**
     * The width of the job block in the tables 1 and 2, which have no column widths. The widest job word,
     * "Translator-interpreter" (125.4 pt in Courier), fits next to its label. The second row of table 1 is then 355 pt
     * wide at most, thus it stays in its cell of 360 pt.
     */
    private static final float JOB_WIDTH = 160f;

    public EmployeeInfoPayslipBox(HorizontalContainer hcontainer) {
        this.hcontainer = hcontainer;
    }

    public EmployeeInfoPayslipBox(VerticalContainer container) {
        this.container = container;
    }

    /** The annotation gets the text of each block that the page shows. Call a block method only for such a block. */
    public EmployeeInfoPayslipBox(PDFont font, PDFont fontB, float fontSize, PayslipModel model,
            PayslipAnnotModel annot) {
        this.font = font;
        this.fontB = fontB;
        this.fontSize = fontSize;
        this.model = model;
        this.annot = annot;
        this.container = new VerticalContainer(0, 0, 0);
        this.hcontainer = new HorizontalContainer(0, 0);
    }

    // The text that the page shows for a value in the font of the values
    private String shown(String value) throws IOException {
        return VerifCharEncoding.shownText(value, font);
    }

    /**
     * The classes of the blocks of the last employee table, one for each block that the table shows, in the order of
     * the blocks. The layout writes one zone of the evaluation XML file for each class. A value has the same class in
     * all the tables.
     */
    public List<String> getListOptClasses() {
        return listOptClasses;
    }

    public VerticalContainer getEmployeeCodeBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getEmployeCodeLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getEmployeCode(),
                EntityTag.EC);
        annot.getEmployee().setEmployeeCode(shown(model.getEmployeeInformation().getEmployeCode()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getEmployeeRegNumberBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getRegistartionNumberLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getRegistrationNumber(), EntityTag.ERN);
        annot.getEmployee().setRegistrationNumber(shown(model.getEmployeeInformation().getRegistrationNumber()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getEmployeeSucurityNumberBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getSecurityNumberLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getSocialSecurityNumber(), EntityTag.SSN);
        annot.getEmployee().setSocialSecurityNumber(shown(model.getEmployeeInformation().getSocialSecurityNumber()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getEmployeeDateStartBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getDateStartLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getArrivalDate(),
                EntityTag.DS);
        annot.getEmployee().setEntryDate(shown(model.getEmployeeInformation().getArrivalDate()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    /**
     * The label and the value of the job, in a column of the width. The value gets the width that the label leaves in
     * the column. Thus a job word breaks only if it is wider than that width.
     */
    public VerticalContainer getJobBlock(float width) throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getEmploymentLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getEmployment(),
                EntityTag.EEM);
        annot.getEmployee().setJob(shown(model.getEmployeeInformation().getEmployment()));
        Value.setPadding(0, 0, 3, 0);
        Value.setWidth(width - Label.getBBox().getWidth());
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getQualifBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getQualifLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getQualification(), EntityTag.QE);
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getClassificationBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getClassificationLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getClassification(), EntityTag.CLE);
        annot.getEmployee().setClassification(shown(model.getEmployeeInformation().getClassification()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getCoeffBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getCoeffLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getCoef(),
                EntityTag.COE);
        annot.getEmployee().setCoefficient(shown(model.getEmployeeInformation().getCoef()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getSocialSecurityCeilingBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getSocialSecurityCeilingLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getSocialSecurityCeiling());
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getHourlyRateBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getHourlyRateLabel());

        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getHourlyRate(),
                EntityTag.HR);
        annot.getEmployee().setHourlyRate(shown(model.getEmployeeInformation().getHourlyRate()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getDateSeniorityBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getDateSeniorityLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getDateSeniority(), EntityTag.SD);
        annot.getEmployee().setSeniorityDate(shown(model.getEmployeeInformation().getDateSeniority()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getMonthlyPayRefBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getMonthlyRefPayLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getMonthlyPayRef(), EntityTag.RS);
        annot.getEmployee().setReferenceSalary(shown(model.getEmployeeInformation().getMonthlyPayRef()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getMonthlyPayBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);
        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getMonthlyPayLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getMonthlyPay(),
                EntityTag.BS);
        annot.getEmployee().setMonthlySalary(shown(model.getEmployeeInformation().getMonthlyPay()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);
        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getTimeTableBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getTimeTableLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getTimetable(),
                EntityTag.MH);
        annot.getEmployee().setMonthlyHours(shown(model.getEmployeeInformation().getTimetable()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getEchelonBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getEchelonLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getEchelon());
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getContratBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getContratLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getContratType());
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getAssignementBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getAssignementLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getAssignment());
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getCoefMinBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getMinCoeffLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getMincoef());
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getPeriodBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getPaymentPeriodLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        DateTimeFormatter df = periodFormats.get(model.getRandom().nextInt(periodFormats.size()));
        String dateAsString = df.format(model.getEmployeeInformation().getPeriode());
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, dateAsString, EntityTag.PP);
        annot.getPayslip().setPayPeriod(shown(dateAsString));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getPaymentDateBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getPaymentDateLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getPaymentDate(),
                EntityTag.PD);
        annot.getInvoice().setInvoiceDate(shown(model.getEmployeeInformation().getPaymentDate()));
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getPaymentPeriodeDatesBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer0 = new HorizontalContainer(0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getPaymentPeriodDatesLabel());
        Label.setPadding(0, 0, 2, 0);
        companyIDContainer0.addElement(Label);
        idContainer.addElement(companyIDContainer0);

        LocalDate periode = model.getEmployeeInformation().getPeriode();
        String date1AsString = periodDayFormat.format(periode.withDayOfMonth(1));

        SimpleTextBox Label1 = new SimpleTextBox(font, fontSize, 0, 0, "From");
        Label1.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label1);
        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, date1AsString, EntityTag.PPS);
        Value.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value);
        annot.getPayslip().setPeriodStart(shown(date1AsString));

        SimpleTextBox Label2 = new SimpleTextBox(font, fontSize, 0, 0, "to");
        Label2.setPadding(0, 0, 2, 0);
        companyIDContainer.addElement(Label2);

        String date2AsString = periodDayFormat.format(periode.with(TemporalAdjusters.lastDayOfMonth()));
        SimpleTextBox Value1 = new SimpleTextBox(font, fontSize, 0, 0, date2AsString, EntityTag.PPE);
        Value1.setPadding(0, 0, 3, 0);
        companyIDContainer.addElement(Value1);
        annot.getPayslip().setPeriodEnd(shown(date2AsString));

        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getConvCollectBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);

        SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getConv(),
                EntityTag.CCN);
        annot.getPayslip().setCollectiveAgreement(shown(model.getEmployeeInformation().getConv()));
        Label.setPadding(0, 0, 2, 0);
        Label.setWidth(300);
        companyIDContainer.addElement(Label);
        idContainer.addElement(companyIDContainer);

        return idContainer;
    }

    public VerticalContainer getEmployeeInformationTable1() throws Exception {
        float[] configRow = { 70f, 70f, 70f };
        SimpleTextBox emptyBox = new SimpleTextBox(font, fontSize, 0, 0, "", Color.BLACK, null, HAlign.CENTER);

        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer ligne1 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne2 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne3 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne4 = new HorizontalContainer(0, 0);
        listOptClasses = new ArrayList<>();
        ligne1.addElement(getEmployeeCodeBlock());
        listOptClasses.add("Code");
        emptyBox.setWidth(configRow[0]);
        ligne1.addElement(emptyBox);
        ligne1.addElement(getSocialSecurityCeilingBlock());
        listOptClasses.add("SSCN");
        idContainer.addElement(ligne1);

        ligne2.addElement(getJobBlock(JOB_WIDTH));
        listOptClasses.add("Job");
        emptyBox.setWidth(configRow[0]);
        ligne2.addElement(emptyBox);
        ligne2.addElement(getTimeTableBlock());
        listOptClasses.add("TimeTable");
        idContainer.addElement(ligne2);

        ligne3.addElement(getQualifBlock());
        listOptClasses.add("Qualif");
        emptyBox.setWidth(configRow[0]);
        ligne3.addElement(emptyBox);
        ligne3.addElement(getHourlyRateBlock());
        listOptClasses.add("HourlyRate");
        idContainer.addElement(ligne3);

        ligne4.addElement(getEchelonBlock());
        emptyBox.setWidth(configRow[0]);
        ligne4.addElement(emptyBox);
        listOptClasses.add("Echelon");
        ligne4.addElement(getCoeffBlock());
        listOptClasses.add("Coeff");
        idContainer.addElement(ligne4);

        return idContainer;
    }

    public VerticalContainer getEmployeeInformationTable2() throws Exception {
        float[] configRow = { 70f };
        SimpleTextBox emptyBox = new SimpleTextBox(font, fontSize, 0, 0, "", Color.BLACK, null, HAlign.CENTER);

        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer ligne1 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne2 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne3 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne4 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne5 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne6 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne7 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne8 = new HorizontalContainer(0, 0);

        listOptClasses = new ArrayList<String>();

        ligne1.addElement(getEmployeeRegNumberBlock());
        idContainer.addElement(ligne1);
        listOptClasses.add("RegNumber");

        ligne2.addElement(getEmployeeSucurityNumberBlock());
        idContainer.addElement(ligne2);
        listOptClasses.add("ESSN");

        ligne3.addElement(getEmployeeDateStartBlock());
        idContainer.addElement(ligne3);
        listOptClasses.add("DateStart");

        ligne4.addElement(getJobBlock(JOB_WIDTH));
        idContainer.addElement(ligne4);
        listOptClasses.add("Job");

        ligne5.addElement(getQualifBlock());
        idContainer.addElement(ligne5);
        listOptClasses.add("Qualif");

        ligne6.addElement(getCoeffBlock());
        idContainer.addElement(ligne6);
        listOptClasses.add("Coeff");

        ligne7.addElement(getSocialSecurityCeilingBlock());
        idContainer.addElement(ligne7);
        listOptClasses.add("SSCN");

        ligne8.addElement(getContratBlock());
        idContainer.addElement(ligne8);
        listOptClasses.add("contract");
        return idContainer;
    }

    public TableRowBox getEmployeeInformationTable3() throws Exception {
        float[] configRow = { 150f, 150f, 150f };
        listOptClasses = new ArrayList<String>();
        TableRowBox firstPart2 = new TableRowBox(configRow, 0, 0);
        SimpleTextBox emptyBox = new SimpleTextBox(font, fontSize, 0, 0, "", Color.BLACK, null, HAlign.CENTER);

        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[0],
                getEmployeeRegNumberBlock(), getEmployeeDateStartBlock(), getJobBlock(configRow[0]),
                getQualifBlock())), false);
        listOptClasses.add("RegNumber");
        listOptClasses.add("DateStart");
        listOptClasses.add("Job");
        listOptClasses.add("Qualif");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[1],
                emptyBox, emptyBox, emptyBox, getClassificationBlock())), false);
        listOptClasses.add("Classification");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[2],
                getSocialSecurityCeilingBlock(), emptyBox, getDateSeniorityBlock(), getCoeffBlock())), false);
        listOptClasses.add("SSCN");
        listOptClasses.add("DateSeniority");
        listOptClasses.add("Coeff");
        return firstPart2;
    }

    public TableRowBox getEmployeeInformationTable4() throws Exception {
        float[] configRow = { 120f, 120f, 120f, 120f };
        listOptClasses = new ArrayList<String>();
        TableRowBox firstPart2 = new TableRowBox(configRow, 0, 0);
        SimpleTextBox emptyBox = new SimpleTextBox(font, fontSize, 0, 0, "", Color.BLACK, null, HAlign.CENTER);

        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[0],
                getEmployeeDateStartBlock(), getJobBlock(configRow[0]), getQualifBlock())), false);
        listOptClasses.add("DateStart");
        listOptClasses.add("Job");
        listOptClasses.add("Qualif");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[1],
                getTimeTableBlock(), getHourlyRateBlock(), getClassificationBlock())), false);
        listOptClasses.add("TimeTable");
        listOptClasses.add("HourlyRate");
        listOptClasses.add("Classification");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[2],
                emptyBox, emptyBox, getCoeffBlock())), false);
        listOptClasses.add("Coeff");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[3],
                emptyBox, emptyBox, getSocialSecurityCeilingBlock())), false);
        listOptClasses.add("SSCN");
        return firstPart2;
    }

    public TableRowBox getEmployeeInformationTable5() throws Exception {
        float[] configRow = { 150f, 150f, 150f };
        listOptClasses = new ArrayList<String>();
        TableRowBox firstPart2 = new TableRowBox(configRow, 0, 0);
        SimpleTextBox emptyBox = new SimpleTextBox(font, fontSize, 0, 0, "", Color.BLACK, null, HAlign.CENTER);

        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[0],
                getEmployeeRegNumberBlock(), getEmployeeDateStartBlock(), getJobBlock(configRow[0]),
                getQualifBlock())), false);
        listOptClasses.add("RegNumber");
        listOptClasses.add("DateStart");
        listOptClasses.add("Job");
        listOptClasses.add("Qualif");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[1],
                getEmployeeSucurityNumberBlock(), emptyBox, getDateSeniorityBlock(), getClassificationBlock())),
                false);
        listOptClasses.add("ESSN");
        listOptClasses.add("DateSeniority");
        listOptClasses.add("Classification");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[2],
                emptyBox, emptyBox, getCoeffBlock())), false);
        listOptClasses.add("Coeff");
        return firstPart2;
    }

    public TableRowBox getEmployeeInformationTable6() throws Exception {
        float[] configRow = { 150f, 150f, 150f };
        listOptClasses = new ArrayList<String>();
        TableRowBox firstPart2 = new TableRowBox(configRow, 0, 0);
        SimpleTextBox emptyBox = new SimpleTextBox(font, fontSize, 0, 0, "", Color.BLACK, null, HAlign.CENTER);

        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[0],
                getAssignementBlock(), getJobBlock(configRow[0]), getCoeffBlock(), getClassificationBlock())), false);
        listOptClasses.add("Assignement");
        listOptClasses.add("Job");
        listOptClasses.add("Coeff");
        listOptClasses.add("Classification");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[1],
                getCoefMinBlock(), getMonthlyPayBlock(), emptyBox, emptyBox)), false);
        listOptClasses.add("CoeffMin");
        listOptClasses.add("MonthlyPay");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[2],
                getTimeTableBlock(), getHourlyRateBlock(), getMonthlyPayRefBlock())), false);
        listOptClasses.add("TimeTable");
        listOptClasses.add("HourlyRate");
        listOptClasses.add("MonthlyPayRef");
        return firstPart2;
    }

    public TableRowBox getEmployeeInformationTable7() throws Exception {
        float[] configRow = { 200f, 200f, 200f };
        listOptClasses = new ArrayList<String>();
        TableRowBox firstPart2 = new TableRowBox(configRow, 0, 0);
        SimpleTextBox emptyBox = new SimpleTextBox(font, fontSize, 0, 0, "", Color.BLACK, null, HAlign.CENTER);

        // The first column has a line at its top and at its bottom. Each column starts with a space, thus the top line
        // is apart from the text above the table, and the rows of the columns stay in line. A space is also above the
        // bottom line (TEST-7).
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[0], lineSpace(),
                new HorizontalLineBox(0, 0, 550f, 0), getAssignementBlock(), getJobBlock(configRow[0]), getCoeffBlock(),
                getClassificationBlock(), lineSpace(), new HorizontalLineBox(0, 0, 550f, 0))), false);
        listOptClasses.add("Assignement");
        listOptClasses.add("Job");
        listOptClasses.add("Coeff");
        listOptClasses.add("Classification");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[1], lineSpace(),
                getCoefMinBlock(), getMonthlyPayBlock(), emptyBox, emptyBox)), false);
        listOptClasses.add("CoeffMin");
        listOptClasses.add("MonthlyPay");
        firstPart2.addElement(new EmployeeInfoPayslipBox(column(configRow[2], lineSpace(),
                getTimeTableBlock(), getHourlyRateBlock(), getMonthlyPayRefBlock())), false);
        listOptClasses.add("TimeTable");
        listOptClasses.add("HourlyRate");
        listOptClasses.add("MonthlyPayRef");
        return firstPart2;
    }

    public TableRowBox getEmployeeInformationTable8() throws Exception {
        float[] configRowT = { 520f };
        listOptClasses = new ArrayList<String>();
        TableRowBox firstPart2 = new TableRowBox(configRowT, 0, 0);

        // A line is at the left of each column and below each row. Each cell has a padding of 2 pt on the left and on
        // the right, thus its text does not touch a line, and at the bottom, thus its descenders do not touch the line
        // below. A social security number in Courier (85.5 pt) fits in its column of 90 pt. The job is the longest
        // value, thus its column is the widest: "Translator-interpreter" (125.4 pt in Courier) does not break.
        float[] configRow = { 50f, 90f, 170f, 70f, 60f, 80f };

        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        HorizontalContainer ligne2 = new HorizontalContainer(0, 0);
        HorizontalContainer ligne1 = new HorizontalContainer(0, 0);

        idContainer.addElement(new HorizontalLineBox(0, 0, (configRow[0] + configRow[1] + configRow[2] + configRow[3]
                + configRow[4] + configRow[5]), 0));

        // Ecquis
        SimpleTextBox Label4 = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getMinCoeffLabel());
        Label4.setPadding(2, 0, 2, 2);
        Label4.setWidth(configRow[0]);
        ligne1.addElement(Label4);
        listOptClasses.add("CoeffMin");

        SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getSecurityNumberLabel());
        Value.setPadding(2, 0, 2, 2);
        Value.setWidth(configRow[1]);
        ligne1.addElement(Value);
        listOptClasses.add("ESSN");

        SimpleTextBox Value1 = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getEmploymentLabel());
        Value1.setPadding(2, 0, 2, 2);
        Value1.setWidth(configRow[2]);
        ligne1.addElement(Value1);
        listOptClasses.add("Job");

        SimpleTextBox Value2 = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getEchelonLabel());
        Value2.setPadding(2, 0, 2, 2);
        Value2.setWidth(configRow[3]);
        ligne1.addElement(Value2);
        listOptClasses.add("Echelon");

        SimpleTextBox Value3 = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getTimeTableLabel());
        Value3.setPadding(2, 0, 2, 2);
        Value3.setWidth(configRow[4]);
        ligne1.addElement(Value3);
        listOptClasses.add("TimeTable");

        SimpleTextBox Value4 = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getHourlyRateLabel());
        Value4.setPadding(2, 0, 2, 2);
        Value4.setWidth(configRow[5]);
        ligne1.addElement(Value4);
        listOptClasses.add("HourlyRate");

        idContainer.addElement(ligne1);
        idContainer.addElement(new HorizontalLineBox(0, 0, (configRow[0] + configRow[1] + configRow[2] + configRow[3]
                + configRow[4] + configRow[5]), 0));

        // Encours
        SimpleTextBox Label5 = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getMincoef());
        Label5.setPadding(2, 0, 2, 2);
        Label5.setWidth(configRow[0]);
        ligne2.addElement(Label5);

        SimpleTextBox Value6 = new SimpleTextBox(font, fontSize, 0, 0,
                model.getEmployeeInformation().getSocialSecurityNumber(), EntityTag.SSN);
        annot.getEmployee().setSocialSecurityNumber(shown(model.getEmployeeInformation().getSocialSecurityNumber()));
        Value6.setPadding(2, 0, 2, 2);
        Value6.setWidth(configRow[1]);
        ligne2.addElement(Value6);

        SimpleTextBox Value7 = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getEmployment(),
                EntityTag.EEM);
        annot.getEmployee().setJob(shown(model.getEmployeeInformation().getEmployment()));
        Value7.setPadding(2, 0, 2, 2);
        Value7.setWidth(configRow[2]);
        ligne2.addElement(Value7);

        SimpleTextBox Value8 = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getEchelon());
        Value8.setPadding(2, 0, 2, 2);
        Value8.setWidth(configRow[3]);
        ligne2.addElement(Value8);

        SimpleTextBox Value9 = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getTimetable(),
                EntityTag.MH);
        annot.getEmployee().setMonthlyHours(shown(model.getEmployeeInformation().getTimetable()));
        Value9.setPadding(2, 0, 2, 2);
        Value9.setWidth(configRow[4]);
        ligne2.addElement(Value9);

        SimpleTextBox Value10 = new SimpleTextBox(font, fontSize, 0, 0, model.getEmployeeInformation().getHourlyRate(),
                EntityTag.HR);
        annot.getEmployee().setHourlyRate(shown(model.getEmployeeInformation().getHourlyRate()));
        Value10.setPadding(2, 0, 2, 2);
        Value10.setWidth(configRow[5]);
        ligne2.addElement(Value10);

        idContainer.addElement(ligne2);
        idContainer.addElement(new HorizontalLineBox(0, 0, (configRow[0] + configRow[1] + configRow[2] + configRow[3]
                + configRow[4] + configRow[5]), 0));
        idContainer.addElement(new VerticalLineBox(0, 0, 0, idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        idContainer.addElement(new VerticalLineBox(0, 0, configRow[0], idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        idContainer.addElement(
                new VerticalLineBox(0, 0, (configRow[0] + configRow[1]), idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        idContainer.addElement(new VerticalLineBox(0, 0, (configRow[0] + configRow[1] + configRow[2]),
                idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        idContainer.addElement(new VerticalLineBox(0, 0, (configRow[0] + configRow[1] + configRow[2] + configRow[3]),
                idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        idContainer.addElement(
                new VerticalLineBox(0, 0, (configRow[0] + configRow[1] + configRow[2] + configRow[3] + configRow[4]),
                        idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()
        idContainer.addElement(new VerticalLineBox(0, 0,
                (configRow[0] + configRow[1] + configRow[2] + configRow[3] + configRow[4] + configRow[5]),
                idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()

        // idContainer.addElement(new VerticalLineBox(0,0, 510f,
        // idContainer.getBBox().getHeight())); // sumUp.getBBox().getPosY()

        // The space keeps the top line apart from the text above the table (TEST-7)
        firstPart2.addElement(new EmployeeInfoPayslipBox(concatContainersVertically(new ElementBox[] { lineSpace(),
                idContainer })), false);

        return firstPart2;
    }

    /**
     * A space of 2 pt between a horizontal line and the text above it. The descenders of a text go down to the bottom
     * of its box, thus a line at that place touches them (TEST-7).
     */
    private static BorderBox lineSpace() {
        return new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 0, 2);
    }

    /**
     * Stacks the blocks of one column of a table. Each block gets the width of the column, thus a label and its value
     * wrap in the column and do not go into the next column (PAY-5). A line keeps its length.
     */
    private static VerticalContainer column(float width, ElementBox... blocks) throws Exception {
        VerticalContainer column = new VerticalContainer(0, 0, 0);
        for (ElementBox block : blocks) {
            block.setWidth(width);
            column.addElement(block);
        }
        return column;
    }

    public VerticalContainer concatContainersVertically(ElementBox[] parts) throws Exception {
        VerticalContainer result = new VerticalContainer(0, 0, 0);
        for (ElementBox part : parts) {
            result.addElement(part);
        }
        return result;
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
