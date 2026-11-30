package com.ssdgen.generator.documents.layout.invoiceSSD;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.Model;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.VAlign;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.container.HorizontalContainer;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.head.ClientInfoBox;
import com.ssdgen.generator.documents.element.head.CompanyInfoBox;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.product.ProductBoxSSD;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBoxForEvaluation;
import com.ssdgen.generator.documents.layout.SSDLayout;

import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InvoiceSSDLayout implements SSDLayout {
    private final float fontSize = 10;
    private PDFont[] fonts;
    private PDFont font;
    InvoiceModel model;
    // 1 available, 0 not available, -1 used
    private int invoiceNumAvailable;
    private int iDateAvailable;
    private int ciDAvailable;
    private int compContactAvailable;
    private int shipAddAvailable;
    private int clNumAvailable;
    private int oNumAvailable;
    private int pInfoAvailable;
    private int pos_element;
    private List<String> leftInfoClasses;

    private static final List<PDFont[]> FONTS = new ArrayList<>();
    static {
        FONTS.add(new PDFont[] {StandardFonts.HELVETICA, StandardFonts.HELVETICA_BOLD, StandardFonts.HELVETICA_OBLIQUE} );
        FONTS.add(new PDFont[] {StandardFonts.COURIER, StandardFonts.COURIER_BOLD, StandardFonts.COURIER_OBLIQUE} );
        FONTS.add(new PDFont[] {StandardFonts.TIMES_ROMAN, StandardFonts.TIMES_BOLD, StandardFonts.TIMES_ITALIC} );
    }

    @Override
    public String name() {
        return "Generic";
    }

    @Override
    public void builtSSD(Model model, PDDocument document, XMLStreamWriter writer, XMLStreamWriter writerEval) throws Exception {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        // The stream closes also when the layout fails (STAB-6)
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            buildPage(model, document, page, stream, writer, writerEval);
        }
    }

    // Builds the page of the document with its content stream
    private void buildPage(Model model, PDDocument document, PDPage page, PDPageContentStream stream,
            XMLStreamWriter writer, XMLStreamWriter writerEval) throws Exception {
        this.model = (InvoiceModel)model;
        this.invoiceNumAvailable = model.getRandom().nextInt(2);
        this.iDateAvailable = model.getRandom().nextInt(2);
        this.ciDAvailable = model.getRandom().nextInt(2);
        this.compContactAvailable = model.getRandom().nextInt(2);
        this.clNumAvailable = model.getRandom().nextInt(2);
        this.oNumAvailable = model.getRandom().nextInt(2);
        this.pInfoAvailable = model.getRandom().nextInt(2);
        this.pos_element =0;
        this.leftInfoClasses = new ArrayList<String>();
        float[] configRow2 = {255f, 255f};
        float[] configRow2v1 = {150f, 360f};
        float[] configRow1v1 = {500f};//500f};
        float[] configRow2v2 = {360f, 150f};
        float[] configRow3 = {170f, 170f, 170f};
        this.fonts = FONTS.get(model.getRandom().nextInt(FONTS.size()));
        this.font = fonts[0];
        Boolean logoIndependent = model.getRandom().nextBoolean();
        Boolean headElementsInBlock = model.getRandom().nextBoolean();

        writer.writeStartElement("DL_PAGE");
        writer.writeAttribute("gedi_type", "DL_PAGE");
        writer.writeAttribute("pageID", "1");
        writer.writeAttribute("width", "" + ElementBox.pixels(page.getMediaBox().getWidth()));
        writer.writeAttribute("height", "" + ElementBox.pixels(page.getMediaBox().getHeight()));
        writer.writeCharacters(System.getProperty("line.separator"));
        writerEval.writeStartElement("DL_PAGE");
        writerEval.writeAttribute("gedi_type", "DL_PAGE");
        writerEval.writeAttribute("pageID", "1");
        writerEval.writeCharacters(System.getProperty("line.separator"));

        VerticalContainer invoicePage = new VerticalContainer(0,0,0);
        CompanyInfoBox companyInfoBox = new CompanyInfoBox(fonts[2], fonts[1], fontSize, model, document);
        ImageBox companyLogo =  companyInfoBox.getLogoBox(42, Color.WHITE);
        TableRowBox firstPart = null, secondPart = null, thirdPart=null, fourthPart= null, fifthPart= null;

        if(logoIndependent)
        {
            if(headElementsInBlock) {
                firstPart = new TableRowBox(configRow3, 0, 0);
                CompanyInfoBox companyAddress = new CompanyInfoBox(companyInfoBox.getCompanyAddressBlock());
                CompanyInfoBox companyContact = new CompanyInfoBox(companyInfoBox.getCompanyContactBlock());
                Map<Integer, ElementBox> compElements = new HashMap<>();
                {
                    compElements.put(1, companyLogo);
                    compElements.put(2, companyAddress);
                    compElements.put(3, companyContact);
                }
                int[] list = getRandomList(3);
                for(int i =0; i < list.length; i++)
                firstPart.addElement(compElements.get(list[i]), false);

                pos_element++;
                new SimpleTextBoxForEvaluation("logo",pos_element).build(writerEval);
                pos_element++;
                new SimpleTextBoxForEvaluation("Address",pos_element).build(writerEval);
                for(int i=0;i<companyInfoBox.getContactOptClasses().size();i++) {
                    pos_element++;
                    new SimpleTextBoxForEvaluation(companyInfoBox.getContactOptClasses().get(i), pos_element).build(writerEval);
                }
                this.compContactAvailable = -1;
            }
            else{

                CompanyInfoBox companyAddIDCont = new CompanyInfoBox(companyInfoBox.concatContainersVertically
                    (new ElementBox[]{companyInfoBox.getCompanyAddressLine(), companyInfoBox.getCompanyIdLine(3), companyInfoBox.getCompanyContactLine()}));

                Map<Integer, ElementBox> compElements = new HashMap<>();
                {
                    compElements.put(1, companyLogo);
                    compElements.put(2, companyAddIDCont);
                }
                pos_element++;
                new SimpleTextBoxForEvaluation("logo", pos_element).build(writerEval);
                pos_element++;
                new SimpleTextBoxForEvaluation("address", pos_element).build(writerEval);
                for(int i=0;i<companyInfoBox.getIdNames().length;i++){
                    pos_element++;
                    new SimpleTextBoxForEvaluation(companyInfoBox.getIdNames()[i], pos_element).build(writerEval);
                }
                for(int i=0;i<companyInfoBox.getContactOptClasses().size();i++){
                    pos_element++;
                    new SimpleTextBoxForEvaluation(companyInfoBox.getContactOptClasses().get(i), pos_element).build(writerEval);
                }

                int[] list = getRandomList(compElements.size());
                if(list[0]==1)
                    firstPart = new TableRowBox(configRow2v1, 0, 0);
                else
                    firstPart = new TableRowBox(configRow2v2, 0, 0);
                for(int i =0; i < list.length; i++)
                    firstPart.addElement(compElements.get(list[i]), false);
                this.compContactAvailable = -1;
                this.ciDAvailable = -1;
            }
        }
        else
        {
            if(headElementsInBlock) {
                firstPart = new TableRowBox(configRow2, 0, 0);
                VerticalContainer iInfo= new VerticalContainer(0,0,0);
                if(invoiceNumAvailable==1)
                {
                    HorizontalContainer invoiceNum = getInvoiceNum();
                    iInfo.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 8));
                    iInfo.addElement(invoiceNum);
                    this.invoiceNumAvailable = -1;
                    pos_element++;
                    new SimpleTextBoxForEvaluation("InvoiceNum", pos_element).build(writerEval);
                }
                if(iDateAvailable==1)
                {
                    HorizontalContainer iDate = getIDate();
                    iInfo.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 5));
                    iInfo.addElement(iDate);
                    this.iDateAvailable = -1;
                    pos_element++;
                    new SimpleTextBoxForEvaluation("IDate", pos_element).build(writerEval);
                }
                CompanyInfoBox companyLogoAddCont = new CompanyInfoBox(companyInfoBox.concatContainersVertically
                        (new ElementBox[]{companyLogo, companyInfoBox.getCompanyAddressBlock(), companyInfoBox.getCompanyContactBlock()}));
                pos_element++;
                new SimpleTextBoxForEvaluation("logo", pos_element).build(writerEval);
                pos_element++;
                new SimpleTextBoxForEvaluation("address", pos_element).build(writerEval);
                for(int i=0;i< companyInfoBox.getContactOptClasses().size();i++) {
                    pos_element++;
                    new SimpleTextBoxForEvaluation(companyInfoBox.getContactOptClasses().get(i), pos_element).build(writerEval);
                }
                CompanyInfoBox iInfor = new CompanyInfoBox(iInfo);
                Map<Integer, ElementBox> compElements = new HashMap<>();
                {
                    compElements.put(1, iInfor);
                    compElements.put(2, companyLogoAddCont);
                }
                int[] list = getRandomList(compElements.size());
                for(int i =0; i < list.length; i++)
                    firstPart.addElement(compElements.get(list[i]), true);
                this.compContactAvailable = -1;
            }
            else{
                    firstPart = new TableRowBox(configRow2, 0, 0);
                    VerticalContainer iInfo= new VerticalContainer(0,0,0);
                    if(invoiceNumAvailable==1)
                    {
                        HorizontalContainer invoiceNum = getInvoiceNum();
                        iInfo.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 8));
                        iInfo.addElement(invoiceNum);
                        this.invoiceNumAvailable = -1;
                        pos_element++;
                        new SimpleTextBoxForEvaluation("InvoiceNum", pos_element).build(writerEval);
                    }
                    if(iDateAvailable==1)
                    {
                        HorizontalContainer iDate = getIDate();
                        iInfo.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 5));
                        iInfo.addElement(iDate);
                        this.iDateAvailable = -1;
                        pos_element++;
                        new SimpleTextBoxForEvaluation("IDate", pos_element).build(writerEval);
                    }
                    CompanyInfoBox companyLogoAddCont = new CompanyInfoBox(companyInfoBox.concatContainersVertically
                            (new ElementBox[]{companyLogo, companyInfoBox.getCompanyAddressLine(), companyInfoBox.getCompanyContactLine()}));
                    pos_element++;
                    new SimpleTextBoxForEvaluation("logo", pos_element).build(writerEval);
                    pos_element++;
                    new SimpleTextBoxForEvaluation("address", pos_element).build(writerEval);
                    for(int i=0;i< companyInfoBox.getContactOptClasses().size();i++) {
                        pos_element++;
                        new SimpleTextBoxForEvaluation(companyInfoBox.getContactOptClasses().get(i), pos_element).build(writerEval);
                    }
                    CompanyInfoBox iInfor = new CompanyInfoBox(iInfo);
                    Map<Integer, ElementBox> compElements = new HashMap<>();
                    {
                        compElements.put(1, iInfor);
                        compElements.put(2, companyLogoAddCont);
                    }
                    int[] list = getRandomList(compElements.size());
                    boolean center_align = false;
                    for(int i =0; i < list.length; i++) {
                        if (compElements.get(list[i]) == iInfor) {
                            center_align = true;
                        }
                        firstPart.addElement(compElements.get(list[i]), center_align);
                        center_align = false;
                    }
                this.compContactAvailable = -1;
            }
        }
        invoicePage.addElement(firstPart);
        secondPart = new TableRowBox(configRow2, 0, 0, VAlign.CENTER);
        ClientInfoBox billingInfoBox = new ClientInfoBox(fonts[2], fonts[1], fontSize, this.model, document, "Billing");
        VerticalContainer clientAddress = new VerticalContainer(0,0,0);
        clientAddress.addElement(billingInfoBox);
        Boolean shipAddAvailable = true;
        int shipAddressAvail = model.getRandom().nextInt(50);
        if ( shipAddressAvail > 42 ) {
            shipAddAvailable = false;
        }
        ClientInfoBox clientInfo = new ClientInfoBox(getLeftInfo(true, true, true, true,true));
        Boolean shipBillhoriz = model.getRandom().nextBoolean();
        List<String> clientInfosOptCl = new ArrayList<String>();
        for(int i=0;i<leftInfoClasses.size();i++) {
            clientInfosOptCl.add(leftInfoClasses.get(i));
        }
        if(shipAddAvailable && shipBillhoriz ){
            ClientInfoBox shippingInfoBox = new ClientInfoBox(fonts[2], fonts[1], fontSize, this.model, document, "Shipping");
            ClientInfoBox clientOtherInfo = new ClientInfoBox(getLeftInfo(false, false, true, true,true));
            shipAddAvailable = false;
            Map<Integer, ElementBox> clientElements = new HashMap<>();
            {
                clientElements.put(1, billingInfoBox);
                clientElements.put(2, shippingInfoBox);
            }
            int[] list = getRandomList(clientElements.size());
            for (int i = 0; i < list.length; i++)
                secondPart.addElement(clientElements.get(list[i]), true);
            pos_element++;
            new SimpleTextBoxForEvaluation("billingInfo", pos_element).build(writerEval);
            pos_element++;
            new SimpleTextBoxForEvaluation("shippingInfo", pos_element).build(writerEval);
            thirdPart = new TableRowBox(configRow2, 0, 0, VAlign.CENTER);
            Map<Integer, ElementBox> clientInfos = new HashMap<>();
            {
                clientInfos.put(1, clientInfo);
                clientInfos.put(2, clientOtherInfo);
            }
            for(int i=0;i<leftInfoClasses.size();i++){
                clientInfosOptCl.add(leftInfoClasses.get(i));
            }
            for(int i=0;i<clientInfosOptCl.size();i++){
                pos_element++;
                new SimpleTextBoxForEvaluation(clientInfosOptCl.get(i), pos_element).build(writerEval);
            }
            int[] list2 = getRandomList(clientInfos.size());
            for (int i = 0; i < list2.length; i++)
                thirdPart.addElement(clientInfos.get(list2[i]), true);
            }
        else{
            if(shipAddAvailable && !shipBillhoriz) {
                ClientInfoBox shippingInfoBox = new ClientInfoBox(fonts[2], fonts[1], fontSize, this.model, document, "Shipping");
                clientAddress.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 10));
                clientAddress.addElement(shippingInfoBox);
            }
            ClientInfoBox clientFullAddress = new ClientInfoBox(clientAddress);
            Map<Integer, ElementBox> clientElements = new HashMap<>();
            {
                clientElements.put(1, clientFullAddress);
                clientElements.put(2, clientInfo);
            }

            int[] list = getRandomList(clientElements.size());
            for (int i = 0; i < list.length; i++)
                secondPart.addElement(clientElements.get(list[i]), true);
            }
            new SimpleTextBoxForEvaluation("shippingAddress", pos_element).build(writerEval);
            for(int i=0;i<leftInfoClasses.size();i++){
                clientInfosOptCl.add(leftInfoClasses.get(i));
            }
            for(int i=0;i<clientInfosOptCl.size();i++){
                pos_element++;
                new SimpleTextBoxForEvaluation(clientInfosOptCl.get(i), pos_element).build(writerEval);
            }
        invoicePage.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 15));
        invoicePage.addElement(secondPart);
        if(thirdPart!=null)
        {
            invoicePage.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 50));
            invoicePage.addElement(thirdPart);
        }
        ProductBoxSSD productTableSSD = new ProductBoxSSD(0, 0, model.getProductContainer(),fonts[2], fonts[1], fontSize, model.getRandom());
        invoicePage.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 130));
        invoicePage.addElement(productTableSSD);
        for(int i=0;i<productTableSSD.getChosenFormatForEval().length;i++){
            pos_element++;
            new SimpleTextBoxForEvaluation(productTableSSD.getChosenFormatForEval()[i], pos_element).build(writerEval);
        }
        ////
        //// Products totals
        ////
        //// Begin totals part
        TableRowBox sumup = new TableRowBox(configRow1v1, 0, 0);
        VerticalContainer totalsContainer = new VerticalContainer(0,0,500f);
        if(model.getRandom().nextBoolean()) font = fonts[1];
        if(model.getProductContainer().getDiscountAvailable()) {
            HorizontalContainer totalDiscount = new HorizontalContainer(0, 0);
            totalDiscount.addElement(new SimpleTextBox(font, fontSize + 1, 0, 0, model.getProductContainer().getDiscountHead(), Color.BLACK, null, HAlign.LEFT));
            totalDiscount.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 5, 0));
            totalDiscount.addElement(new SimpleTextBox(font, fontSize, 0, 0, model.getProductContainer().getFmtTotalDiscount(), Color.BLACK, null, HAlign.CENTER, EntityTag.TD));
            totalsContainer.addElement(totalDiscount);
            pos_element++;
            new SimpleTextBoxForEvaluation("discount",pos_element).build(writerEval);
        }
        HorizontalContainer totalHT = new HorizontalContainer(0,0);
        totalHT.addElement(new SimpleTextBox(font, fontSize+1, 0, 0, model.getProductContainer().getTotalHead(), Color.BLACK, null, HAlign.LEFT));
        totalHT.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 10, 0));
        totalHT.addElement(new SimpleTextBox(font, fontSize, 0, 0, model.getProductContainer().getFmtTotal(), Color.BLACK, null, HAlign.CENTER , EntityTag.TWTX));
        totalsContainer.addElement(totalHT);
        pos_element++;
        new SimpleTextBoxForEvaluation("TWTX",pos_element).build(writerEval);
        if(model.getProductContainer().getTaxAvailable()) {
            HorizontalContainer totalTaxRate = new HorizontalContainer(0, 0);
            totalTaxRate.addElement(new SimpleTextBox(font, fontSize + 1, 0, 0, model.getProductContainer().getTaxRateHead(), Color.BLACK, null, HAlign.LEFT));
            totalTaxRate.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 10, 0));
            totalTaxRate.addElement(new SimpleTextBox(font, fontSize, 0, 0, model.getProductContainer().getFmtTotalTaxRate(), Color.BLACK, null, HAlign.CENTER, EntityTag.TXR));
            totalsContainer.addElement(totalTaxRate);
            pos_element++;
            new SimpleTextBoxForEvaluation("TXR",pos_element).build(writerEval);
        }
        HorizontalContainer totalTax = new HorizontalContainer(0,0);
        totalTax.addElement(new SimpleTextBox(font, fontSize+1, 0, 0, model.getProductContainer().getTaxTotalHead(), Color.BLACK, null, HAlign.LEFT));
        totalTax.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 10, 0));
        totalTax.addElement(new SimpleTextBox(font, fontSize, 0, 0, model.getProductContainer().getFmtTotalTax(), Color.BLACK, null, HAlign.CENTER , EntityTag.TTX));
        totalsContainer.addElement(totalTax);
        pos_element++;
        new SimpleTextBoxForEvaluation("TTX",pos_element).build(writerEval);
        HorizontalContainer totalTTC = new HorizontalContainer(0,0);
        totalTTC.addElement(new SimpleTextBox(font, fontSize+1, 0, 0, model.getProductContainer().getWithTaxTotalHead(), Color.BLACK, null, HAlign.LEFT));
        totalTTC.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 10, 0));
        totalTTC.addElement(new SimpleTextBox(font, fontSize, 0, 0, model.getProductContainer().getFmtTotalWithTax(), Color.BLACK, null, HAlign.CENTER,EntityTag.TA ));
        totalsContainer.addElement(totalTTC);
        pos_element++;
        new SimpleTextBoxForEvaluation("TA",pos_element).build(writerEval);
        HorizontalContainer hElmt = new HorizontalContainer(0,0);
        totalsContainer.alignElements(HAlign.RIGHT,500f);
        hElmt.addElement(totalsContainer);
        hElmt.setHeight(hElmt.getBBox().getHeight()+30);
        sumup.addElement(hElmt,true);
        invoicePage.addElement(sumup);
        //// End totals part
        ClientInfoBox randomClientInfo = new ClientInfoBox(getLeftInfo(false, false, false, false, true));
        if(randomClientInfo.getBBox().getWidth()!=0.0){
            fourthPart = new TableRowBox(configRow2, 0, 0, VAlign.CENTER);
            SimpleTextBox emptyBox= new SimpleTextBox(fonts[0], fontSize, 0, 0, "", Color.BLACK, null, HAlign.CENTER);
            Map<Integer, ElementBox> payInfos = new HashMap<>();
            {
                payInfos.put(1, randomClientInfo);
                payInfos.put(2, emptyBox);
            }
            int[] list = getRandomList(payInfos.size());
            for (int i = 0; i < list.length; i++)
                fourthPart.addElement(payInfos.get(list[i]), true);
            invoicePage.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 40));
            invoicePage.addElement(fourthPart);
            new SimpleTextBoxForEvaluation("shippingAddress", pos_element).build(writerEval);
            for(int i=0;i<leftInfoClasses.size();i++){
                pos_element++;
                new SimpleTextBoxForEvaluation(leftInfoClasses.get(i), pos_element).build(writerEval);
            }
        }
        invoicePage.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 700-invoicePage.getBBox().getHeight()));
        boolean footerLine = model.getRandom().nextBoolean();
        boolean footerInLineForm = model.getRandom().nextBoolean();
        if(footerLine)
        {
            invoicePage.addElement(new HorizontalLineBox(0,0, invoicePage.getBBox().getWidth(), 0));
            invoicePage.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 5));
        }
        if(footerInLineForm) {
            HAlign[] alignmentOptions = {HAlign.LEFT, HAlign.CENTER, HAlign.RIGHT};
            List<ElementBox> compInfo = new ArrayList<ElementBox>();
            compInfo.add(companyInfoBox.getCompanyNameLine());
            compInfo.add(companyInfoBox.getCompanyAddLine());
            compInfo.add(companyInfoBox.getCompanyIdLine(0));
            pos_element++;
            new SimpleTextBoxForEvaluation("SN", pos_element).build(writerEval);
            pos_element++;
            new SimpleTextBoxForEvaluation("address", pos_element).build(writerEval);
            for(int i=0;i<companyInfoBox.getIdNames().length;i++){
                pos_element++;
                new SimpleTextBoxForEvaluation(companyInfoBox.getIdNames()[i], pos_element).build(writerEval);
            }
            if(compContactAvailable!=-1)
            {
               compInfo.add(companyInfoBox.getCompanyContactLine());
                for(int i=0;i<companyInfoBox.getContactOptClasses().size();i++){
                    pos_element++;
                    new SimpleTextBoxForEvaluation(companyInfoBox.getContactOptClasses().get(i), pos_element).build(writerEval);
                }
            }
            VerticalContainer companyFoot = companyInfoBox.concatContainersVertically(compInfo.toArray(new ElementBox[compInfo.size()]));
            companyFoot.alignElements(alignmentOptions[model.getRandom().nextInt(alignmentOptions.length)], invoicePage.getBBox().getWidth());
            CompanyInfoBox companyAddIDCont = new CompanyInfoBox(companyFoot);
            invoicePage.addElement(companyAddIDCont);
        }
        else{
            fifthPart = new TableRowBox(configRow2, 0, 0);
            CompanyInfoBox companyAddress = new CompanyInfoBox(companyInfoBox.getCompanyAddressBlock());
            pos_element++;
            new SimpleTextBoxForEvaluation("address", pos_element).build(writerEval);
            List<ElementBox> compIDBox = new ArrayList<ElementBox>();
            compIDBox.add(companyInfoBox.getCompanyIdBlock());
            for(int i=0;i<companyInfoBox.getIdNames().length;i++){
                pos_element++;
                new SimpleTextBoxForEvaluation(companyInfoBox.getIdNames()[i], pos_element).build(writerEval);
            }
            if(compContactAvailable!=-1)
            {
                compIDBox.add(companyInfoBox.getCompanyContactBlock());
                for(int i=0;i<companyInfoBox.getContactOptClasses().size();i++){
                    pos_element++;
                    new SimpleTextBoxForEvaluation(companyInfoBox.getContactOptClasses().get(i), pos_element).build(writerEval);
                }
            }
            VerticalContainer companyIDBlock = companyInfoBox.concatContainersVertically(compIDBox.toArray(new ElementBox[compIDBox.size()]));
            CompanyInfoBox companyIDs = new CompanyInfoBox(companyIDBlock);
            Map<Integer, ElementBox> compElements = new HashMap<>();
            {
                compElements.put(1, companyAddress);
                compElements.put(2, companyIDs);
            }
            int[] list = getRandomList(compElements.size());
            for(int i =0; i < list.length; i++)
                fifthPart.addElement(compElements.get(list[i]), false);
            invoicePage.addElement(fifthPart);
        }
        invoicePage.translate(30,785);
        invoicePage.build(stream,writer);
        writer.writeEndElement();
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

    private HorizontalContainer getInvoiceNum() throws Exception{
        HorizontalContainer iNumContainer = new HorizontalContainer(0, 0);
        SimpleTextBox iNumLabel = new SimpleTextBox(fonts[1], fontSize+2, 0, 0, model.getReference().getLabelInvoice());
        iNumLabel.setPadding(0,0,5,0);
        iNumContainer.addElement(iNumLabel);
        SimpleTextBox iNumValue = new SimpleTextBox(fonts[2], fontSize+1, 0, 0, model.getReference().getValueInvoice(), EntityTag.IN);
        iNumValue.setPadding(5,0,0,0);
        iNumContainer.addElement(iNumValue);
        return iNumContainer;
    }

    private HorizontalContainer getIDate() throws Exception{
        HorizontalContainer iDateContainer = new HorizontalContainer(0, 0);
        SimpleTextBox dateLabel = new SimpleTextBox(fonts[1], fontSize+2, 0, 0, model.getDate().getLabelInvoice());
        dateLabel.setPadding(0,0,5,0);
        iDateContainer.addElement(dateLabel);
        SimpleTextBox dateValue = new SimpleTextBox(fonts[2], fontSize+1, 0, 0, model.getDate().getValueInvoice(), EntityTag.IDATE);
        dateValue.setPadding(5,0,0,0);
        iDateContainer.addElement(dateValue);
        return  iDateContainer;
    }

    private VerticalContainer getLeftInfo(Boolean iNumNeeded, Boolean iDateNeeded, Boolean clNumDesired, Boolean oNumDesired, Boolean pInfoDesired) throws Exception{
        VerticalContainer invoiceInfo = new VerticalContainer(0, 0, 0);
        leftInfoClasses = new ArrayList<String>();
        if(iNumNeeded && this.invoiceNumAvailable!=-1)
        {
            invoiceInfo.addElement(getInfoAsLabelValue(model.getReference().getLabelInvoice(), model.getReference().getValueInvoice(), EntityTag.IN));
            invoiceInfo.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 5));
            this.invoiceNumAvailable = -1;
            leftInfoClasses.add("InvoiceNum");
        }
        if(iDateNeeded && this.iDateAvailable!=-1)
        {
            invoiceInfo.addElement(getInfoAsLabelValue(model.getDate().getLabelInvoice(), model.getDate().getValueInvoice(), EntityTag.IDATE));
            invoiceInfo.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 5));
            this.iDateAvailable= -1;
            leftInfoClasses.add("IDate");
        }
        if(clNumDesired && this.clNumAvailable==1)
        {
            invoiceInfo.addElement(getInfoAsLabelValue(model.getReference().getLabelClient(), model.getReference().getValueClient(), EntityTag.CNUM));
            invoiceInfo.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 5));
            this.clNumAvailable = -1;
            leftInfoClasses.add("ClNum");
        }
        if(oNumDesired && this.oNumAvailable==1)
        {
            invoiceInfo.addElement(getInfoAsLabelValue(model.getReference().getLabelOrder(), model.getReference().getValueOrder(), EntityTag.ONUM));
            invoiceInfo.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 5));
            this.oNumAvailable = -1;
            leftInfoClasses.add("Onum");
        }
        if(pInfoDesired && this.pInfoAvailable==1)
        {
            invoiceInfo.addElement(getInfoAsLabelValue(model.getPaymentInfo().getLabelPaymentType(), model.getPaymentInfo().getValuePaymentType(), EntityTag.PMODE));
            invoiceInfo.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 5));
            this.pInfoAvailable = -1;
            leftInfoClasses.add("pInfo");
        }
        if(this.clNumAvailable!=-1){ this.clNumAvailable = model.getRandom().nextInt(2);}
        if(this.oNumAvailable!=-1){ this.oNumAvailable = model.getRandom().nextInt(2);}
        if(this.pInfoAvailable!=-1){ this.pInfoAvailable = model.getRandom().nextInt(2);}
        return invoiceInfo;
    }
    private TableRowBox getInfoAsLabelValue(String label, String value, EntityTag entityClass) throws  Exception{
        float[] configRow = {150f, 200f};
        TableRowBox elementInfoContainer = new TableRowBox(configRow, 0, 0);
        SimpleTextBox Label = new SimpleTextBox(fonts[1], fontSize+1, 0,0, label,Color.BLACK, null, HAlign.LEFT);
        elementInfoContainer.addElement(Label, false);
        SimpleTextBox Value = new SimpleTextBox(fonts[0], fontSize, 0,0, value, entityClass);
        elementInfoContainer.addElement(Value, false);
        return  elementInfoContainer;
    }
}
