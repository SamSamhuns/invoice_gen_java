package com.ssdgen.generator.documents.layout.payslip;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.model.PayslipAnnotModel;
import com.ssdgen.generator.documents.data.model.PayslipModel;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.footer.SumUpSalaryPayslipBox;
import com.ssdgen.generator.documents.element.head.CompanyInfoBoxPayslip;
import com.ssdgen.generator.documents.element.head.EmployeeInfoBox;
import com.ssdgen.generator.documents.element.head.EmployeeInfoPayslipBox;
import com.ssdgen.generator.documents.element.head.LeaveInfoPayslipBox;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.salary.SalaryBox;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBoxForEvaluation;
import com.ssdgen.generator.documents.layout.PayslipLayout;
import com.ssdgen.generator.documents.data.helper.HelperRegex;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import jakarta.enterprise.context.ApplicationScoped;
import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ApplicationScoped
public class GenericPayslipLayout implements PayslipLayout {
    // The top of the page content, and the height of the content: 12 points of margin at the top and at the bottom
    private static final float PAGE_TOP = 830;
    private static final float CONTENT_HEIGHT = PAGE_TOP - 12;
    private final float fontSize = 9.5f;
    private PDFont[] fonts;
    PayslipModel model;

    // 1 available, 0 not available, -1 used
    private int LeaveInfosAvailable;
    private int employeeInfoAvailable;
    private int ciDAvailable;
    private int compContactAvailable;
    private int pos_element;

    @Override
    public String name() {
        return "Generic Payslip";
    }
    private static final List<PDFont[]> FONTS = new ArrayList<>();
    static {
        FONTS.add(new PDFont[] {StandardFonts.HELVETICA, StandardFonts.HELVETICA_BOLD, StandardFonts.HELVETICA_OBLIQUE} );
        FONTS.add(new PDFont[] {StandardFonts.COURIER, StandardFonts.COURIER_BOLD, StandardFonts.COURIER_OBLIQUE} );
        FONTS.add(new PDFont[] {StandardFonts.TIMES_ROMAN, StandardFonts.TIMES_BOLD, StandardFonts.TIMES_ITALIC} );
    }

    @Override
    public void builtPayslip(PayslipModel model, PDDocument document, XMLStreamWriter writer, XMLStreamWriter writerEval,
            PayslipAnnotModel annot) throws Exception {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        // The stream closes also when the layout fails (STAB-6)
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            buildPage(model, document, page, stream, writer, writerEval, annot);
        }
    }

    // Builds the page of the document with its content stream
    private void buildPage(PayslipModel model, PDDocument document, PDPage page, PDPageContentStream stream,
            XMLStreamWriter writer, XMLStreamWriter writerEval, PayslipAnnotModel annot) throws Exception {
        this.model = model;
        this.LeaveInfosAvailable = model.getRandom().nextInt(2);
        // sets of table row possible sizes
        float[] configRow2v1 = {360f, 160f};
        float[] configRow2v2 = {360f, 150f};
        float[] configRow1v1 = {500f};
        float[] configRow3 = {170f, 170f, 170f};
        this.pos_element =0;
        Boolean modeEval = true;
        if(writerEval== null) {
            modeEval = false;
        }
        writer.writeStartElement("DL_PAGE");
        writer.writeAttribute("gedi_type", "DL_PAGE");
        writer.writeAttribute("pageID", "1");
        writer.writeAttribute("width", "" + ElementBox.pixels(page.getMediaBox().getWidth()));
        writer.writeAttribute("height", "" + ElementBox.pixels(page.getMediaBox().getHeight()));
        writer.writeCharacters(System.getProperty("line.separator"));
        ///
        if(modeEval) {
            writerEval.writeStartElement("DL_PAGE");
            writerEval.writeAttribute("gedi_type", "DL_PAGE");
            writerEval.writeAttribute("pageID", "1");
            writerEval.writeCharacters(System.getProperty("line.separator"));
        }
        this.fonts = FONTS.get(model.getRandom().nextInt(FONTS.size()));
        VerticalContainer payslipPage = new VerticalContainer(0,0,0);
        //payslip parts
        TableRowBox firstPart = null, secondPart = null, thirdPart = null, fourthPart= null, fifthPart= null;
        boolean logo = model.getRandom().nextBoolean();
        boolean titleSeparate = model.getRandom().nextBoolean();
        boolean conventionWithComp = model.getRandom().nextBoolean();
        boolean employeUnderCmp = model.getRandom().nextBoolean();
        //companyInfo
        CompanyInfoBoxPayslip companyInfoBox = new CompanyInfoBoxPayslip(fonts[2], fonts[1], fontSize, model, document);
        EmployeeInfoBox employeeInfoBox = new EmployeeInfoBox(fonts[2], fonts[1], fontSize, this.model , document, annot);
        EmployeeInfoBox employeeAddress = new EmployeeInfoBox(employeeInfoBox.getEmployeeAddressBlock());
        ImageBox companyLogo =  companyInfoBox.getLogoBox(12, Color.WHITE); // 42
        // Employee Information Payslip
        EmployeeInfoPayslipBox employeeInfoPayslipBox = new EmployeeInfoPayslipBox(fonts[2],fonts[1], fontSize, this.model , document, annot);
        // Leave Information
        LeaveInfoPayslipBox leaveInfoPayslipBox = new LeaveInfoPayslipBox(fonts[2],fonts[1], fontSize, this.model , document);
        // SumUp Information
        SumUpSalaryPayslipBox sumUpSalaryPayslipBox = new SumUpSalaryPayslipBox(fonts[2],fonts[1], fontSize, this.model , document, annot);
        Boolean leaveInformationInTop = model.getRandom().nextBoolean();
        // Title and date
        SimpleTextBox title = new SimpleTextBox(fonts[1], fontSize, 0, 0, this.model .getHeadTitle(), EntityTag.TITLE);
        annot.setTitle(VerifCharEncoding.shownText(this.model.getHeadTitle(), fonts[1]));
        SimpleTextBox period = new SimpleTextBox(fonts[0], fontSize, 0, 0, this.model .getDate().getLabel() + ": " + this.model .getDate().getValue());
        VerticalContainer title_period = new VerticalContainer(0,0,0);
        Map<Integer, ElementBox> titleElements = new HashMap<>();
        {
            titleElements.put(1, title);
            titleElements.put(2, period);
            titleElements.put(3, emptyBox());
        }
        firstPart = new TableRowBox(configRow3, 0, 0);
        if(titleSeparate){
            firstPart.addElement(emptyBox(),true);
            firstPart.addElement(title,true);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("title", pos_element).build(writerEval);
            }
            firstPart.addElement(emptyBox(),true);
            payslipPage.addElement(firstPart);
        }else {
            title_period.addElement(title);
        }
        CompanyInfoBoxPayslip companyAddIDCont;
        if(logo){
            companyAddIDCont = new CompanyInfoBoxPayslip(companyInfoBox.concatContainersVertically
                    (new ElementBox[]{companyLogo, companyInfoBox.getCompanyAddressBlock(annot.getVendor()), companyInfoBox.getCompanyIdBlock(annot.getVendor()) }));
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("logo", pos_element).build(writerEval);
                pos_element++;
                new SimpleTextBoxForEvaluation("address", pos_element).build(writerEval);
                for (int i = 0; i < companyInfoBox.getIdNames().length; i++) {
                    pos_element++;
                    new SimpleTextBoxForEvaluation(companyInfoBox.getIdNames()[i], pos_element).build(writerEval);
                }
            }
        }else {
            companyAddIDCont = new CompanyInfoBoxPayslip(companyInfoBox.concatContainersVertically
                    (new ElementBox[]{companyInfoBox.getCompanyAddressBlock(annot.getVendor()), companyInfoBox.getCompanyIdBlock(annot.getVendor()) }));
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("address", pos_element).build(writerEval);
                for (int i = 0; i < companyInfoBox.getIdNames().length; i++) {
                    pos_element++;
                    new SimpleTextBoxForEvaluation(companyInfoBox.getIdNames()[i], pos_element).build(writerEval);
                }
            }
        }
        CompanyInfoBoxPayslip companyInfoFinal;
        if(conventionWithComp){
            companyInfoFinal = new CompanyInfoBoxPayslip(companyInfoBox.concatContainersVertically
                    (new ElementBox[]{companyAddIDCont, employeeInfoPayslipBox.getConvCollectBlock() }));//emptyBox
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("CCN", pos_element).build(writerEval);
            }
        }else {
            companyInfoFinal = new CompanyInfoBoxPayslip(companyInfoBox.concatContainersVertically
                    (new ElementBox[]{companyAddIDCont }));//emptyBox

        }
        CompanyInfoBoxPayslip companyInfoEmplFinal;
        if(employeUnderCmp){
            EmployeeInfoPayslipBox employeeInfo;
            int ran= model.getRandom().nextInt(2);
            if (ran == 1) {
                employeeInfo = new EmployeeInfoPayslipBox(employeeInfoPayslipBox.getEmployeeInformationTable1());
                for (int i = 0; i < employeeInfoPayslipBox.getListOptClasses().size(); i++) {
                    if (modeEval) {
                        pos_element++;
                        new SimpleTextBoxForEvaluation(employeeInfoPayslipBox.getListOptClasses().get(i), pos_element).build(writerEval);
                    }
                }
            } else {
                employeeInfo = new EmployeeInfoPayslipBox(employeeInfoPayslipBox.getEmployeeInformationTable2());
                for (int i = 0; i < employeeInfoPayslipBox.getListOptClasses().size(); i++) {
                    if (modeEval) {
                        pos_element++;
                        new SimpleTextBoxForEvaluation(employeeInfoPayslipBox.getListOptClasses().get(i), pos_element).build(writerEval);
                    }
                }
            }
            companyInfoEmplFinal = new CompanyInfoBoxPayslip(companyInfoBox.concatContainersVertically
                    (new ElementBox[]{companyInfoFinal,emptyBox(), employeeInfo }));//emptyBox
                    employeeInfoAvailable=1;
        }else {
            companyInfoEmplFinal = new CompanyInfoBoxPayslip(companyInfoBox.concatContainersVertically
                    (new ElementBox[]{companyInfoFinal}));//emptyBox
            employeeInfoAvailable=2;
        }
        if(modeEval) {
            if (!titleSeparate) {
                pos_element++;
                new SimpleTextBoxForEvaluation("title", pos_element).build(writerEval);
            }
        }
        title_period.addElement(employeeInfoPayslipBox.getPeriodBlock()); //period
        if(modeEval) {
            pos_element++;
            new SimpleTextBoxForEvaluation("Period", pos_element).build(writerEval);
        }
        title_period.addElement(employeeInfoPayslipBox.getPaymentDateBlock());
        if(modeEval) {
            pos_element++;
            new SimpleTextBoxForEvaluation("PaymentDate", pos_element).build(writerEval);
        }
        title_period.addElement(employeeInfoPayslipBox.getPaymentPeriodeDatesBlock());
        if(modeEval) {
            pos_element++;
            new SimpleTextBoxForEvaluation("PaymentPeriod", pos_element).build(writerEval);
        }
        title_period.addElement(emptyBox());
        title_period.addElement(employeeAddress);
        if(modeEval) {
            pos_element++;
            new SimpleTextBoxForEvaluation("EmpAddress", pos_element).build(writerEval);
        }
        title_period.addElement(emptyBox());
        if (leaveInformationInTop) {
            int rand= model.getRandom().nextInt(2);
            switch (rand){
                case 0:
                    title_period.addElement(new LeaveInfoPayslipBox (leaveInfoPayslipBox.getLeaveInformationTable2()));
                    if(modeEval) {
                        pos_element++;
                        new SimpleTextBoxForEvaluation("LeaveInfoTable2", pos_element).build(writerEval);
                    }
                    break;
                case 1:
                    title_period.addElement(new LeaveInfoPayslipBox (leaveInfoPayslipBox.getLeaveInformationTable1()));
                    if(modeEval) {
                        pos_element++;
                        new SimpleTextBoxForEvaluation("LeaveInfoTable1", pos_element).build(writerEval);
                    }
                    break;
            }
            LeaveInfosAvailable = -1;
        }
        CompanyInfoBoxPayslip iInfor = new CompanyInfoBoxPayslip(title_period);
        Map<Integer, ElementBox> compElements = new HashMap<>();
        {
            compElements.put(1, companyInfoEmplFinal); //companyAddIDCont);
            compElements.put(2, iInfor); // title
        }
        int[] list = getRandomList(compElements.size());
        secondPart = new TableRowBox(configRow2v2, 0, 0);
        for(int i =0; i < compElements.size(); i++)
            secondPart.addElement(compElements.get(i+1), false);
        payslipPage.addElement(secondPart);
        if (employeeInfoAvailable==2){
            int ran2= model.getRandom().nextInt(6);
            switch (ran2){
                case 1:
                    payslipPage.addElement(employeeInfoPayslipBox.getEmployeeInformationTable3());
                    break;
                case 2:
                    payslipPage.addElement(employeeInfoPayslipBox.getEmployeeInformationTable4());
                    break;
                case 3:
                    payslipPage.addElement(employeeInfoPayslipBox.getEmployeeInformationTable5());
                    break;
                case 4:
                    payslipPage.addElement(employeeInfoPayslipBox.getEmployeeInformationTable6());
                    break;
                case 5:
                    payslipPage.addElement(employeeInfoPayslipBox.getEmployeeInformationTable8());
                    break;
                default:
                    payslipPage.addElement(employeeInfoPayslipBox.getEmployeeInformationTable7());
                    break;
            }
            if(modeEval) {
                for (int i = 0; i < employeeInfoPayslipBox.getListOptClasses().size(); i++) {
                    pos_element++;
                    new SimpleTextBoxForEvaluation(employeeInfoPayslipBox.getListOptClasses().get(i), pos_element).build(writerEval);
                }
            }
        }
        this.compContactAvailable = -1;
        this.ciDAvailable = -1;
        // The parts below the salary table come first, because the table gets the height that the other parts leave
        // on the page (PAY-5). The evaluation file keeps the order of the page.
        List<String> evalBelowTable = new ArrayList<>();
        if (LeaveInfosAvailable != -1){
        fourthPart =  new TableRowBox(configRow2v1,0,0);
            Map<Integer, ElementBox> sumUpElements = new HashMap<>();
            {
                sumUpElements.put(1, new SumUpSalaryPayslipBox(sumUpSalaryPayslipBox.getSumUpSalaryTable1())); //companyAddIDCont); iSumUpr
            }
            evalBelowTable.add("SumUpTable1");
            int rnd = model.getRandom().nextInt(4);
            switch (rnd){
                case 0 :
                    sumUpElements.put(2,new LeaveInfoPayslipBox (leaveInfoPayslipBox.getLeaveInformationTable1()));
                    evalBelowTable.add("LeaveInfoTable1");
                    break;
                case 1 :
                    sumUpElements.put(2,new LeaveInfoPayslipBox (leaveInfoPayslipBox.getLeaveInformationTable2()));
                    evalBelowTable.add("LeaveInfoTable2");
                    break;
                case 2 :
                    sumUpElements.put(2,new LeaveInfoPayslipBox (leaveInfoPayslipBox.getLeaveInformationTable3()));
                    evalBelowTable.add("LeaveInfoTable3");
                    break;
                case 3 :
                    sumUpElements.put(2,new LeaveInfoPayslipBox (leaveInfoPayslipBox.getLeaveInformationTable4()));
                    evalBelowTable.add("LeaveInfoTable4");
                    break;
            }
            for(int i =0; i < sumUpElements.size(); i++)
                fourthPart.addElement(sumUpElements.get(i+1), false);
        }else {
            fourthPart =  new TableRowBox(configRow1v1,0,0);
            Map<Integer, ElementBox> sumUpElements = new HashMap<>();
            {
                sumUpElements.put(1, new SumUpSalaryPayslipBox(sumUpSalaryPayslipBox.getSumUpSalaryTable2())); //companyAddIDCont); iSumUpr
            }
            evalBelowTable.add("SumUpTable2");
            for(int i =0; i < sumUpElements.size(); i++)
                fourthPart.addElement(sumUpElements.get(i+1), false);
        }
        if(!conventionWithComp){
            fifthPart =  new TableRowBox(configRow1v1,0,0);
            fifthPart.addElement(new EmployeeInfoPayslipBox(employeeInfoPayslipBox.concatContainersVertically
                    (new ElementBox[]{emptyBox(),employeeInfoPayslipBox.getConvCollectBlock()})),false);
            evalBelowTable.add("CCN");
        }
        // table Third part: the two empty lines above the table, and the table in the height that is left
        float tableHeight = CONTENT_HEIGHT - payslipPage.getBBox().getHeight() - 2 * emptyBox().getBBox().getHeight()
                - fourthPart.getBBox().getHeight() - (fifthPart == null ? 0 : fifthPart.getBBox().getHeight());
        thirdPart =  new TableRowBox(configRow1v1,0,0);
        SalaryBox salaryTable = new SalaryBox(0, 0, this.model .getSalaryTable(),fonts[2], fonts[1], fontSize, model.getRandom(), annot, tableHeight);
        CompanyInfoBoxPayslip employeeInfotry = new CompanyInfoBoxPayslip(companyInfoBox.concatContainersVertically
                (new ElementBox[]{emptyBox(), emptyBox(), salaryTable }));

        thirdPart.addElement(employeeInfotry,false);
        payslipPage.addElement(thirdPart);
        payslipPage.addElement(fourthPart);
        if (fifthPart != null) {
            payslipPage.addElement(fifthPart);
        }
        if(modeEval) {
            List<String> evalNames = new ArrayList<>(List.of(salaryTable.getChosenFormatForEval()));
            evalNames.addAll(evalBelowTable);
            for (String evalName : evalNames) {
                pos_element++;
                new SimpleTextBoxForEvaluation(evalName, pos_element).build(writerEval);
            }
        }
        payslipPage.translate(30, PAGE_TOP);
        payslipPage.build(stream,writer);
        writer.writeEndElement();
        if(modeEval) {
            writerEval.writeEndElement();
        }
    }
    private String getHeaderLabel(String lang){
        Map<String, String> headerLabels = new HashMap<>();
        {
            headerLabels.put("Payslip", "en");
            headerLabels.put("Bulletin de paie", "fr");
            headerLabels.put("Fiche de paie", "fr");
            headerLabels.put("Bulletin de salaire", "fr");
        }
        List<String> localizedHeaderLabel = headerLabels.entrySet().stream().filter(entry -> entry.getValue().equals(lang)).map(Map.Entry::getKey).collect(Collectors.toList());
        int idxvL = model.getRandom().nextInt(localizedHeaderLabel.size());
        return HelperRegex.generate(localizedHeaderLabel.get(idxvL), model.getRandom());
    }

    // A text box with no text: a space of one line. Each place gets a box of its own, because a container moves the
    // boxes that it holds.
    private SimpleTextBox emptyBox() throws Exception {
        return new SimpleTextBox(fonts[0], fontSize, 0, 0, "", Color.BLACK, null, HAlign.CENTER);
    }

    private int[] getRandomList(int n){
        List<Integer> list = new ArrayList<Integer>();
        for (int i= 1; i<= n; i++)
        {
            list.add(i);
        }
        java.util.Collections.shuffle(list, model.getRandom());
        return list.stream().mapToInt(i->i).toArray();
    }
 }
