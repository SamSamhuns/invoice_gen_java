package com.ssdgen.generator.documents.layout.receipt;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.model.IDNumbers;
import com.ssdgen.generator.documents.data.model.ProductReceiptContainer;
import com.ssdgen.generator.documents.data.model.ReceiptAnnotModel;
import com.ssdgen.generator.documents.data.model.ReceiptModel;
import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.container.HorizontalContainer;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.head.CompanyInfoBoxPayslip;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.product.ReceiptGSTSummary;
import com.ssdgen.generator.documents.element.product.ReceiptProductBox;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBoxForEvaluation;
import com.ssdgen.generator.documents.layout.ReceiptLayout;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import jakarta.enterprise.context.ApplicationScoped;
import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

@ApplicationScoped
public class GenericReceiptLayout implements ReceiptLayout {
    // The white border around the receipt in the image, in points
    private static final float MARGIN = 20;
    private final float fontSize = 9.5f;
    private PDFont[] fonts;
    ReceiptModel model;
    private boolean timeAvailable;
    private int receiptNumberPos;
    private boolean logo_available;
    private boolean referenceWithName;
    private boolean faxAvailable;
    private int datePos;
    private int titlePos;
    private boolean receiptNumberAvailable;
    private boolean printedDateAvailable;
    private boolean NameAvailable;
    private boolean orderNumAvailable;
    private boolean cashierAvailable;
    private boolean billToAddrAvailable;
    private boolean refAvailable;
    private boolean receiptInfoOneColumn;
    private boolean sumUpAvailable;
    private boolean companyInfoAvailable;
    private int pos_element;


    @Override
    public String name() {
        return "Generic Receipt";
    }
    private static final List<PDFont[]> FONTS = new ArrayList<>();
    static {
        FONTS.add(new PDFont[] {StandardFonts.HELVETICA, StandardFonts.HELVETICA_BOLD, StandardFonts.HELVETICA_OBLIQUE} );
        FONTS.add(new PDFont[] {StandardFonts.COURIER, StandardFonts.COURIER_BOLD, StandardFonts.COURIER_OBLIQUE} );
        FONTS.add(new PDFont[] {StandardFonts.TIMES_ROMAN, StandardFonts.TIMES_BOLD, StandardFonts.TIMES_ITALIC} );
    }

    /**
     * The rows of receipt information in two columns of 145 pt, with a gap of 10 pt. The left column gets the first half
     * of the rows, and the middle row when the number is odd. The gap keeps the right column apart from the text of the
     * left column, also on the line of a right-column value that wraps (RCPT-6).
     */
    public static HorizontalContainer infoColumns(List<HorizontalContainer> rows) throws Exception {
        VerticalContainer left = new VerticalContainer(0,0,145f);
        VerticalContainer right = new VerticalContainer(0,0,145f);
        int half = (rows.size() + 1) / 2;
        for (int i=0;i<half;i++){
            left.addElement(rows.get(i));
        }
        for (int i=half;i<rows.size();i++){
            right.addElement(rows.get(i));
        }
        HorizontalContainer columns = new HorizontalContainer(0,0);
        columns.addElement(left);
        columns.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 10, 0));
        columns.addElement(right);
        return columns;
    }

    @Override
    public void builtReceipt(ReceiptModel model, PDDocument document, XMLStreamWriter writer, XMLStreamWriter writerEval,
            ReceiptAnnotModel annot) throws Exception {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        // The stream closes also when the layout fails (STAB-6)
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            buildPage(model, document, page, stream, writer, writerEval, annot);
        }
    }

    // Builds the page of the document with its content stream
    private void buildPage(ReceiptModel model, PDDocument document, PDPage page, PDPageContentStream stream,
            XMLStreamWriter writer, XMLStreamWriter writerEval, ReceiptAnnotModel annot) throws Exception {
        this.model = model;
        this.timeAvailable = model.getRandom().nextBoolean();
        this.receiptNumberPos = model.getRandom().nextInt(4);
        // Each receipt shows its date and its title. These are the positions that the layout has (RCPT-3).
        this.datePos = model.getRandom().nextInt(3);
        this.titlePos = model.getRandom().nextInt(2);
        this.logo_available = model.getRandom().nextBoolean();
        this.referenceWithName = model.getRandom().nextBoolean();
        this.faxAvailable = model.getRandom().nextBoolean();
        this.receiptNumberAvailable = model.getRandom().nextBoolean();
        this. printedDateAvailable = model.getRandom().nextBoolean();
        this.NameAvailable = model.getRandom().nextBoolean();
        this.orderNumAvailable = model.getRandom().nextBoolean();
        this.cashierAvailable = model.getRandom().nextBoolean();
        this.billToAddrAvailable = model.getRandom().nextBoolean();
        this.refAvailable = model.getRandom().nextBoolean();
        this.receiptInfoOneColumn = model.getRandom().nextBoolean();
        this.sumUpAvailable = model.getRandom().nextBoolean();
        this.companyInfoAvailable = model.getRandom().nextBoolean();
        this.pos_element =0;
        Boolean modeEval = true;
        if(writerEval== null) {
            modeEval = false;
        }

        // sets of table row possible sizes
        float[] configRow1v1 = {300f};//500f};
        if(modeEval) {
            writerEval.writeStartElement("DL_PAGE");
            writerEval.writeAttribute("gedi_type", "DL_PAGE");
            writerEval.writeAttribute("pageID", "1");
            writerEval.writeCharacters(System.getProperty("line.separator"));
        }
        PDFont font = StandardFonts.HELVETICA_BOLD;
        this.fonts = FONTS.get(model.getRandom().nextInt(FONTS.size()));
        VerticalContainer receiptPage = new VerticalContainer(0,0,0);
        //payslip parts
        TableRowBox firstPart = null, secondPart = null,  sumup = null, thirdPart = null, fourthPart= null, fifthPart= null, sixthPart= null;
        //companyInfo
        CompanyInfoBoxPayslip companyInfoBox = new CompanyInfoBoxPayslip(fonts[2], fonts[1], fontSize, model, document);
        ImageBox companyLogo =  companyInfoBox.getLogoBox(14, Color.WHITE); // 42
        // Date and Time horizontal
        HorizontalContainer b03 = new HorizontalContainer(0,0);
        b03.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getDate().getValue(),Color.BLACK, null, HAlign.CENTER, EntityTag.IDATE ));
        if(this.timeAvailable){
            b03.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 5, 0));
            b03.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getDate().getTime(),Color.BLACK, null, HAlign.CENTER ));
        }
        // Title and date
        if(model.getRandom().nextBoolean()) font = fonts[1];
        else font = fonts[0];
        SimpleTextBox title = new SimpleTextBox(font, fontSize, 0, 0, this.model.getHeadTitle(), EntityTag.TITLE);
        // Each receipt draws its title, before or after the info block
        annot.setTitle(VerifCharEncoding.shownText(this.model.getHeadTitle(), font));
        if(model.getRandom().nextBoolean()) font = fonts[1];
        else font = fonts[0];
        String name = model.getCompany().getName().toUpperCase();
        SimpleTextBox companyName = new SimpleTextBox(font, fontSize, 0, 0, name, Color.BLACK, null, HAlign.CENTER, EntityTag.SN);
        annot.getVendor().setVendorName(VerifCharEncoding.shownText(name, font));
        SimpleTextBox emptyBox= new SimpleTextBox(fonts[0], fontSize, 0, 0, "", Color.BLACK, null, HAlign.CENTER);
        String addressLine1 = model.getCompany().getAddress().getLine1();
        String addressLine2 = model.getCompany().getAddress().getZip() + " " + model.getCompany().getAddress().getCity();
        String addressLine3 = model.getCompany().getAddress().getCountry();
        SimpleTextBox companyAddressline1 = new SimpleTextBox(fonts[0], fontSize, 0, 0, addressLine1, Color.BLACK, null, HAlign.CENTER, EntityTag.SA);
        SimpleTextBox companyAddressline2 = new SimpleTextBox(fonts[0], fontSize, 0, 0, addressLine2, Color.BLACK, null, HAlign.CENTER, EntityTag.SA);
        SimpleTextBox companyAddressline3 = new SimpleTextBox(fonts[0], fontSize, 0, 0, addressLine3, Color.BLACK, null, HAlign.CENTER, EntityTag.SA);
        // Each receipt draws the three address lines, one below the other
        annot.getVendor().setVendorAddr(VerifCharEncoding.shownText(
                String.join(" ", addressLine1, addressLine2, addressLine3), fonts[0]));
        SimpleTextBox phone = new SimpleTextBox(fonts[0], 9, 0, 0, List.of(new Part(model.getCompany().getContact().getPhoneLabel()+" "),
                new Part(model.getCompany().getContact().getPhoneValue(), EntityTag.SCN)), Color.BLACK, null, HAlign.CENTER);
        SimpleTextBox fax = new SimpleTextBox(fonts[0], 9, 0, 0, List.of(new Part(model.getCompany().getContact().getFaxLabel()+"  "),
                new Part(model.getCompany().getContact().getFaxValue(), EntityTag.SFAX)));
        String orderNumber = this.model.getReference().getValueOrder();
        SimpleTextBox reference = new SimpleTextBox(fonts[0], 9, 0, 0, List.of(new Part("("), new Part(orderNumber, EntityTag.ONUM),
                new Part(")")), Color.BLACK, null, HAlign.CENTER);
        firstPart = new TableRowBox(configRow1v1, 0, 0);
        HorizontalContainer b0 = new HorizontalContainer(0,0);
        if(logo_available){
            b0.addElement(companyLogo);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("logo", pos_element).build(writerEval);
            }
            b0.addElement(companyName);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("SN", pos_element).build(writerEval);
            }
        }else {
            b0.addElement(companyName);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("SN", pos_element).build(writerEval);
            }
            if(referenceWithName){
                b0.addElement(reference);
                annot.getInvoice().setInvoiceOrderId(VerifCharEncoding.shownText(orderNumber, fonts[0]));
                if(modeEval) {
                    pos_element++;
                    new SimpleTextBoxForEvaluation("orderNumber", pos_element).build(writerEval);
                }
            }
        }
        VerticalContainer a = new VerticalContainer(0,0,300f);
        a.addElement(b0);
        if(!referenceWithName){
            a.addElement(reference);
            annot.getInvoice().setInvoiceOrderId(VerifCharEncoding.shownText(orderNumber, fonts[0]));
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("orderNumber", pos_element).build(writerEval);
            }
        }
        a.alignElements(HAlign.CENTER,300f);
        HorizontalContainer b = new HorizontalContainer(0,0);
        b.addElement(a);
        firstPart.addElement(a,true);
        receiptPage.addElement(firstPart);
        secondPart = new TableRowBox(configRow1v1, 0, 0);
        VerticalContainer a1 = new VerticalContainer(0,0,300f);
        String date = this.model.getDate().getValue();
        if (datePos==0) {
            a1.addElement(b03);
            annot.getInvoice().setInvoiceDate(VerifCharEncoding.shownText(date, fonts[0]));
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("date", pos_element).build(writerEval);
                if (this.timeAvailable) {
                    pos_element++;
                    new SimpleTextBoxForEvaluation("date", pos_element).build(writerEval);
                }
            }
        }
        a1.addElement(companyAddressline1);
        a1.addElement(companyAddressline2);
        a1.addElement(companyAddressline3);
        a1.alignElements(HAlign.CENTER,300f);
        HorizontalContainer b1 = new HorizontalContainer(0,0);
        b1.addElement(a1);
        secondPart.addElement(b1,true);
        if(modeEval) {
            pos_element++;
            new SimpleTextBoxForEvaluation("address", pos_element).build(writerEval);
        }
        receiptPage.addElement(secondPart);
        thirdPart = new TableRowBox(configRow1v1, 0, 0);
        VerticalContainer a2 = new VerticalContainer(0,0,150f);
        a2.addElement(phone);
        HorizontalContainer b2 = new HorizontalContainer(0,0);
        b2.addElement(a2);
        if(modeEval) {
            pos_element++;
            new SimpleTextBoxForEvaluation("phone", pos_element).build(writerEval);
        }
        if (faxAvailable) {
            VerticalContainer a3 = new VerticalContainer(0, 0, 150f);
            a3.addElement(fax);
            b2.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 5, 0));
            b2.addElement(a3);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("fax", pos_element).build(writerEval);
            }
        }
        VerticalContainer a4 = new VerticalContainer(0,0,300f);
        a4.addElement(b2);
        a4.alignElements(HAlign.CENTER,300f);
        thirdPart.addElement(a4, true);
        receiptPage.addElement(thirdPart);
        fourthPart = new TableRowBox(configRow1v1, 0, 0);
        VerticalContainer titleVC= new VerticalContainer(0,0,0);
        title.setHalign(HAlign.CENTER);
        titleVC.addElement(title);
        fourthPart.addElement(titleVC,true);
        if (titlePos==0) {
            receiptPage.addElement(fourthPart);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("title", pos_element).build(writerEval);
            }
        }
        fifthPart = new TableRowBox(configRow1v1, 0, 0);
        // The info block. It has the date only at position 1. The other items do not depend on the date position.
        ArrayList<HorizontalContainer> infolist = new ArrayList<HorizontalContainer>();
        ArrayList<String> infolistForEval = new ArrayList<>();
        if (datePos==1){
            if(receiptInfoOneColumn){
                HorizontalContainer dateH= new HorizontalContainer(0,0);
                dateH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getDate().getLabel() + " : ",Color.BLACK, null, HAlign.CENTER ));
                dateH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, date,Color.BLACK, null, HAlign.CENTER, EntityTag.IDATE ));
                if(this.timeAvailable){
                    dateH.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 5, 0));
                    dateH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getDate().getTime(),Color.BLACK, null, HAlign.CENTER));
                }
                infolist.add(dateH);
                infolistForEval.add("date");
            }else {
                HorizontalContainer dateH= new HorizontalContainer(0,0);
                dateH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getDate().getLabel() + " : ",Color.BLACK, null, HAlign.CENTER ));
                dateH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, date,Color.BLACK, null, HAlign.CENTER, EntityTag.IDATE ));
                infolistForEval.add("date");
                infolist.add(dateH);
                if(this.timeAvailable){
                    HorizontalContainer timeH= new HorizontalContainer(0,0);
                    timeH.addElement(new SimpleTextBox(font, 9, 0, 0, this.model.getDate().getTimeLabel() + " : ",Color.BLACK, null, HAlign.CENTER));
                    timeH.addElement(new SimpleTextBox(font, 9, 0, 0, this.model.getDate().getTime(),Color.BLACK, null, HAlign.CENTER ));
                    infolist.add(timeH);
                    infolistForEval.add("time");
                }
            }
            annot.getInvoice().setInvoiceDate(VerifCharEncoding.shownText(date, fonts[0]));
        }
        if (receiptNumberAvailable){
            String receiptNumber = this.model.getReference().getValueInvoice();
            HorizontalContainer recNumH= new HorizontalContainer(0,0);
            recNumH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getReference().getLabelInvoice() +" : ",Color.BLACK, null, HAlign.CENTER ));
            recNumH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, receiptNumber,Color.BLACK, null, HAlign.CENTER, EntityTag.IN ));
            infolist.add(recNumH);
            infolistForEval.add("reference");
            annot.getInvoice().setInvoiceId(VerifCharEncoding.shownText(receiptNumber, fonts[0]));
        }
        if(orderNumAvailable){
            HorizontalContainer recNumH= new HorizontalContainer(0,0);
            recNumH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getReference().getLabelOrder() +" : ",Color.BLACK, null, HAlign.CENTER ));
            recNumH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, orderNumber,Color.BLACK, null, HAlign.CENTER, EntityTag.ONUM ));
            infolist.add(recNumH);
            infolistForEval.add("orderNumber");
            annot.getInvoice().setInvoiceOrderId(VerifCharEncoding.shownText(orderNumber, fonts[0]));
        }
        if(refAvailable){
            HorizontalContainer recNumH= new HorizontalContainer(0,0);
            recNumH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getReference().getLabelClient() +" : ",Color.BLACK, null, HAlign.CENTER ));
            recNumH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getReference().getValueClient(),Color.BLACK, null, HAlign.CENTER, EntityTag.CNUM ));
            infolist.add(recNumH);
            infolistForEval.add("clientRef");
        }
        if(printedDateAvailable){
            HorizontalContainer dateH= new HorizontalContainer(0,0);
            dateH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getDate().getprintedDateLabel()+" : ",Color.BLACK, null, HAlign.CENTER));
            dateH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, date,Color.BLACK, null, HAlign.CENTER, EntityTag.IDATE ));
            infolist.add(dateH);
            infolistForEval.add("printedDate");
            annot.getInvoice().setInvoiceDate(VerifCharEncoding.shownText(date, fonts[0]));
        }
        if(cashierAvailable){
            // The value is the number of the cashier. Before, it was the label and the number (RCPT-3).
            HorizontalContainer cashH= new HorizontalContainer(0,0);
            cashH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getCashierLabel() +" : ",Color.BLACK, null, HAlign.CENTER ));
            cashH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, String.valueOf(model.getRandom().nextInt(6)),Color.BLACK, null, HAlign.CENTER ));
            infolist.add(cashH);
            infolistForEval.add("cashier");
        }
        if (!infolist.isEmpty()) {
            long seed = model.getRandom().nextLong(); // the two lists get the same order
            Collections.shuffle(infolist, new Random(seed));
            Collections.shuffle(infolistForEval, new Random(seed));
            // In one column, the time is on the line of the date
            if(datePos==1 && receiptInfoOneColumn && this.timeAvailable){
                int index = infolistForEval.indexOf("date");
                infolistForEval.add(index+1,"time");
            }
            VerticalContainer infoBlock = new VerticalContainer(0,0,300f);
            HorizontalContainer infoBlockHF = new HorizontalContainer(0,0);
            if(receiptInfoOneColumn){
                for (int i=0;i<infolist.size();i++){
                    infoBlock.addElement(infolist.get(i));
                }
                infoBlock.alignElements(HAlign.LEFT,300f);
                infoBlockHF.addElement(infoBlock);
            }else {
                infoBlock.addElement(infoColumns(infolist));
                infoBlock.alignElements(HAlign.CENTER,300f);
                infoBlockHF.addElement(infoBlock);
            }
            if(modeEval) {
                for (int i = 0; i < infolistForEval.size(); i++) {
                    pos_element++;
                    new SimpleTextBoxForEvaluation(infolistForEval.get(i), pos_element).build(writerEval);
                }
            }
            fifthPart.addElement(infoBlockHF,true);
            receiptPage.addElement(fifthPart);
        }
        if (titlePos==1) {
            receiptPage.addElement(fourthPart);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("title", pos_element).build(writerEval);
            }
        }
        ReceiptProductBox receiptProductTableBox = new ReceiptProductBox(0, 0, this.model.getProductReceiptContainer(),fonts[2], fonts[1], fontSize, model.getRandom(), annot);
        receiptPage.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 0, 10));
        receiptPage.addElement(receiptProductTableBox);
        if(modeEval) {
            for (int i = 0; i < receiptProductTableBox.getChosenFormatHeaders().length; i++) {
                pos_element++;
                new SimpleTextBoxForEvaluation(receiptProductTableBox.getChosenFormatHeaders()[i], pos_element).build(writerEval);
            }
        }
        sumup = new TableRowBox(configRow1v1, 0, 0);
        VerticalContainer a6 = new VerticalContainer(0,0,300f);
        // The amounts show the currency, and the JSON has the number only (owner decision "ANN-3 tag list"). The currency
        // after an amount is a word of its own (CUR).
        ProductReceiptContainer products = this.model.getProductReceiptContainer();
        String amountSuffix = " " + products.getCurrency();
        if(this.model.getProductReceiptContainer().getTotaltaxAvailable()) {
            HorizontalContainer totalHT = new HorizontalContainer(0, 0);
            totalHT.addElement(new SimpleTextBox(fonts[0], fontSize, 0, 0, this.model.getProductReceiptContainer().getTotalHead(), Color.BLACK, null, HAlign.LEFT));
            totalHT.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 5, 0));
            totalHT.addElement(new SimpleTextBox(fonts[0], fontSize, 0, 0,
                    Part.withCurrency(products.getFmtTotal(), EntityTag.TWTX, amountSuffix), Color.BLACK, null, HAlign.CENTER));
            annot.getTotal().setSubtotalPrice(products.getFmtTotal());
            a6.addElement(totalHT);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("totalHT", pos_element).build(writerEval);
            }
            HorizontalContainer totalTax = new HorizontalContainer(0, 0);
            totalTax.addElement(new SimpleTextBox(fonts[0], fontSize, 0, 0, this.model.getProductReceiptContainer().getTaxTotalHead(), Color.BLACK, null, HAlign.LEFT));
            totalTax.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 5, 0));
            totalTax.addElement(new SimpleTextBox(fonts[0], fontSize, 0, 0,
                    Part.withCurrency(products.getFmtTotalTax(), EntityTag.TTX, amountSuffix), Color.BLACK, null, HAlign.CENTER));
            annot.getTotal().setTaxPrice(products.getFmtTotalTax());
            //totalTax.setHeight(5);
            a6.addElement(totalTax);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("totalTax", pos_element).build(writerEval);
            }
        }
        // The discount comes before the amount to pay, because the amount to pay is the total with tax minus the discount
        if(this.model.getProductReceiptContainer().getDiscountAvailable()) {
            HorizontalContainer totalDiscount = new HorizontalContainer(0, 0);
            totalDiscount.addElement(new SimpleTextBox(fonts[0], fontSize + 1, 0, 0, this.model.getProductReceiptContainer().getDiscountHead(), Color.BLACK, null, HAlign.LEFT));
            totalDiscount.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 5, 0));
            totalDiscount.addElement(new SimpleTextBox(fonts[0], fontSize, 0, 0, this.model.getProductReceiptContainer().getFmtTotalDiscount(), Color.BLACK, null, HAlign.CENTER, EntityTag.TD));
            annot.getTotal().setDiscountPrice(products.getFmtTotalDiscount());
            a6.addElement(totalDiscount);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("discount", pos_element).build(writerEval);
            }
        }
        HorizontalContainer totalTTC = new HorizontalContainer(0,0);
        totalTTC.addElement(new SimpleTextBox(fonts[0], fontSize+1, 0, 0, this.model.getProductReceiptContainer().getWithTaxTotalHead(), Color.BLACK, null, HAlign.LEFT));
        totalTTC.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 5, 0));
        annot.getTotal().setCurrency(VerifCharEncoding.shownText(products.getCurrency(), fonts[0]));
        if(this.model.getProductReceiptContainer().getRoundAvailable()) {
            // The total before the rounding is not the amount to pay. It has no tag.
            totalTTC.addElement(new SimpleTextBox(fonts[0], fontSize, 0, 0, Part.withCurrency(
                    products.getFmtTotalWithTaxAndDiscount(), EntityTag.undefined, amountSuffix), Color.BLACK, null, HAlign.CENTER));
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("rounded", pos_element).build(writerEval);
            }
        }
        else {
            totalTTC.addElement(new SimpleTextBox(fonts[0], fontSize, 0, 0, Part.withCurrency(
                    products.getFmtTotalWithTaxAndDiscount(), EntityTag.TA, amountSuffix), Color.BLACK, null, HAlign.CENTER));
            annot.getTotal().setTotalPrice(products.getFmtTotalWithTaxAndDiscount());
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("TA", pos_element).build(writerEval);
            }
        }
        a6.addElement(totalTTC);
        if(this.model.getProductReceiptContainer().getRoundAvailable()) {
            HorizontalContainer totalRounding = new HorizontalContainer(0, 0);
            totalRounding.addElement(new SimpleTextBox(fonts[0], fontSize + 1, 0, 0, this.model.getProductReceiptContainer().getRoundingHead(), Color.BLACK, null, HAlign.LEFT));
            totalRounding.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 5, 0));
            totalRounding.addElement(new SimpleTextBox(fonts[0], fontSize, 0, 0, this.model.getProductReceiptContainer().getTotalRounding(), Color.BLACK, null, HAlign.CENTER, EntityTag.TRND));
            annot.getTotal().setRoundingPrice(products.getTotalRounding());
            a6.addElement(totalRounding);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("rounding", pos_element).build(writerEval);
            }
            if(model.getRandom().nextBoolean()) font = fonts[1];
            else font = fonts[0];
            HorizontalContainer totalRounded = new HorizontalContainer(0, 0);
            totalRounded.addElement(new SimpleTextBox(font, fontSize + 1, 0, 0, this.model.getProductReceiptContainer().getRoundedHead(), Color.BLACK, null, HAlign.LEFT));
            totalRounded.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 5, 0));
            totalRounded.addElement(new SimpleTextBox(font, fontSize, 0, 0, this.model.getProductReceiptContainer().getTotalRounded(), Color.BLACK, null, HAlign.CENTER, EntityTag.TA));
            // The amount to pay is the rounded total
            annot.getTotal().setTotalPrice(products.getTotalRounded());
            a6.addElement(totalRounded);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("TA", pos_element).build(writerEval);
            }
        }
        if(model.getRandom().nextBoolean()) font = fonts[1];
        else font = fonts[0];
        HorizontalContainer cash = new HorizontalContainer(0,0);
        cash.addElement(new SimpleTextBox(font, fontSize+1, 0, 0, this.model.getProductReceiptContainer().getCashHead(), Color.BLACK, null, HAlign.LEFT));
        cash.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 5, 0));
        cash.addElement(new SimpleTextBox(font, fontSize, 0, 0, this.model.getProductReceiptContainer().getCash(), Color.BLACK, null, HAlign.CENTER ));
        a6.addElement(cash);
        if(modeEval) {
            pos_element++;
            new SimpleTextBoxForEvaluation("cash", pos_element).build(writerEval);
        }
        if(model.getRandom().nextBoolean()) font = fonts[1];
        else font = fonts[0];
        HorizontalContainer change = new HorizontalContainer(0,0);
        change.addElement(new SimpleTextBox(font, fontSize+1, 0, 0, this.model.getProductReceiptContainer().getChangeHead(), Color.BLACK, null, HAlign.LEFT));
        change.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 5, 0));
        change.addElement(new SimpleTextBox(font, fontSize, 0, 0, this.model.getProductReceiptContainer().getChange(), Color.BLACK, null, HAlign.CENTER));
        a6.addElement(change);
        if(modeEval) {
            pos_element++;
            new SimpleTextBoxForEvaluation("change", pos_element).build(writerEval);
        }
        HorizontalContainer hElmt = new HorizontalContainer(0,0);
        a6.alignElements(HAlign.RIGHT,300f);
        hElmt.addElement(a6);
        hElmt.setHeight(hElmt.getBBox().getHeight()+30);
        sumup.addElement(hElmt,true);
        receiptPage.addElement(sumup);
        if(sumUpAvailable) {
            VerticalContainer GST = new VerticalContainer(0, 0, 0);
            ReceiptGSTSummary GSTTable = new ReceiptGSTSummary(0, 0, this.model.getProductReceiptContainer(), fonts[2], fonts[1], fontSize, model.getRandom());
            GST.addElement(GSTTable);
            receiptPage.addElement(GSTTable);
            if(modeEval) {
                for (int i = 0; i < GSTTable.getChosenFormatHeaders().length; i++) {
                    pos_element++;
                    new SimpleTextBoxForEvaluation(GSTTable.getChosenFormatHeaders()[i], pos_element).build(writerEval);
                }
            }
        }
        if(datePos==2){
            VerticalContainer dateTime = new VerticalContainer(0, 0, 0);
            HorizontalContainer dateH= new HorizontalContainer(0,0);
            dateH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, date,Color.BLACK, null, HAlign.CENTER, EntityTag.IDATE ));
            dateH.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 5, 0));
            dateH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, this.model.getDate().getTime(),Color.BLACK, null, HAlign.CENTER ));
            dateH.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 5, 0));
            dateH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, orderNumber,Color.BLACK, null, HAlign.CENTER, EntityTag.ONUM ));
            annot.getInvoice().setInvoiceDate(VerifCharEncoding.shownText(date, fonts[0]));
            annot.getInvoice().setInvoiceOrderId(VerifCharEncoding.shownText(orderNumber, fonts[0]));
            dateTime.addElement(dateH);
            dateTime.alignElements(HAlign.LEFT,300);
            receiptPage.addElement(dateTime);
            if(modeEval) {
                pos_element++;
                new SimpleTextBoxForEvaluation("date", pos_element).build(writerEval);
                pos_element++;
                new SimpleTextBoxForEvaluation("time", pos_element).build(writerEval);
                pos_element++;
                new SimpleTextBoxForEvaluation("orderNumber", pos_element).build(writerEval);
            }
        }
        if(companyInfoAvailable){
            TableRowBox companyInfoPart = new TableRowBox(configRow1v1, 0, 0);
            VerticalContainer companyInfoV = new VerticalContainer(0, 0, 0);
            HorizontalContainer companyInfoH= new HorizontalContainer(0,0);
            // The row shows only the IDs with a value. A company that is not French has no Siret and no NAF (RCPT-5).
            record Id(String evalName, String label, String value, EntityTag tag) {
            }
            IDNumbers ids = model.getCompany().getIdNumbers();
            for (Id id : List.of(new Id("siret", ids.getSiretLabel(), ids.getSiretValue(), EntityTag.SSIRET),
                    new Id("vat", ids.getVatLabel(), ids.getVatValue(), EntityTag.SVAT),
                    new Id("toa", ids.getToaLabel(), ids.getToaValue(), EntityTag.STOA))) {
                if (id.value().isEmpty()) {
                    continue;
                }
                if (companyInfoH.getBBox().getWidth() > 0) {
                    companyInfoH.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 5, 0));
                }
                companyInfoH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, id.label(),Color.BLACK, null, HAlign.CENTER ));
                companyInfoH.addElement(new BorderBox(Color.WHITE,Color.WHITE, 0,0, 0, 5, 0));
                companyInfoH.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, id.value(),Color.BLACK, null, HAlign.CENTER, id.tag()));
                if (id.tag() == EntityTag.SVAT) {
                    annot.getVendor().setVendorTrn(VerifCharEncoding.shownText(id.value(), fonts[0]));
                }
                if(modeEval) {
                    pos_element++;
                    new SimpleTextBoxForEvaluation(id.evalName(), pos_element).build(writerEval);
                }
            }
            companyInfoV.addElement(companyInfoH);
            companyInfoV.alignElements(HAlign.CENTER,300);
            companyInfoPart.addElement(companyInfoV,true);
            receiptPage.addElement(companyInfoPart);
        }
        sixthPart = new TableRowBox(configRow1v1, 0, 0);
        // A footnote that is wider than the column wraps, and each line is centred in the column (RCPT-4)
        VerticalContainer foot = new VerticalContainer(0,0,300f);
        for (String footnote : this.model.getFootnotes()) {
            foot.addElement(new SimpleTextBox(fonts[0], 9, 0, 0, footnote, Color.BLACK, null, HAlign.CENTER));
        }
        foot.alignElements(HAlign.CENTER,300f);
        if(modeEval) {
            pos_element++;
            new SimpleTextBoxForEvaluation("footnote", pos_element).build(writerEval);
        }
        sixthPart.addElement(foot,true);
        receiptPage.addElement(sixthPart);
        receiptPage.translate(20,785); //830
        // The image shows the receipt and a margin, not the A4 page (RCPT-2). The XML page has the size of the image
        // that PDFBox renders from the crop box. The zones are in pixels from the top left corner of the crop box.
        BoundingBox receipt = receiptPage.getBBox();
        page.setCropBox(new PDRectangle(receipt.getPosX() - MARGIN, receipt.getPosY() - receipt.getHeight() - MARGIN,
                receipt.getWidth() + 2 * MARGIN, receipt.getHeight() + 2 * MARGIN));
        PDRectangle crop = page.getCropBox();
        model.getContext().setImageOrigin(crop.getLowerLeftX(), crop.getUpperRightY());
        writer.writeStartElement("DL_PAGE");
        writer.writeAttribute("gedi_type", "DL_PAGE");
        writer.writeAttribute("pageID", "1");
        writer.writeAttribute("width", "" + ElementBox.pixels(crop.getWidth()));
        writer.writeAttribute("height", "" + ElementBox.pixels(crop.getHeight()));
        writer.writeCharacters(System.getProperty("line.separator"));
        receiptPage.build(stream,writer);
        writer.writeEndElement();
        if(modeEval) {
            writerEval.writeEndElement();
        }
    }
}
