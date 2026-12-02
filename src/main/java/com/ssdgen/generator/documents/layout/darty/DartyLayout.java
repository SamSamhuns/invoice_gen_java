package com.ssdgen.generator.documents.layout.darty;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.helper.HelperImage;
import com.ssdgen.generator.documents.layout.InvoiceLayout;

import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.PaymentInfo;
import com.ssdgen.generator.documents.data.model.Client;
import com.ssdgen.generator.documents.data.model.Address;
import com.ssdgen.generator.documents.data.model.Company;
import com.ssdgen.generator.documents.data.model.IDNumbers;
import com.ssdgen.generator.documents.data.model.ProductContainer;

import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.product.ProductTableBox;
import com.ssdgen.generator.documents.element.payment.PaymentInfoBox;
import com.ssdgen.generator.documents.element.head.VendorInfoBox;
import com.ssdgen.generator.documents.element.head.BillingInfoBox;
import com.ssdgen.generator.documents.element.head.ShippingInfoBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.container.HorizontalContainer;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.element.textbox.RotatedTextBox;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.footer.StampBox;
import com.ssdgen.generator.documents.element.footer.FootCompanyBox;

import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import jakarta.enterprise.context.ApplicationScoped;
import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.util.Random;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.ArrayList;

@ApplicationScoped
public class DartyLayout implements InvoiceLayout {

    @Override
    public String name() {
        return "Darty";
    }

    @Override
    public void buildInvoice(InvoiceModel model, PDDocument document, XMLStreamWriter writer, InvoiceAnnotModel annot) throws Exception {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        // The stream closes also when the layout fails (STAB-6)
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            buildPage(model, document, page, stream, writer, annot);
        }
    }

    // Builds the page of the document with its content stream
    private void buildPage(InvoiceModel model, PDDocument document, PDPage page, PDPageContentStream stream,
            XMLStreamWriter writer, InvoiceAnnotModel annot) throws Exception {
        writer.writeStartElement("DL_PAGE");
        writer.writeAttribute("gedi_type", "DL_PAGE");
        writer.writeAttribute("pageID", "1");
        writer.writeAttribute("width", "" + ElementBox.pixels(page.getMediaBox().getWidth()));
        writer.writeAttribute("height", "" + ElementBox.pixels(page.getMediaBox().getHeight()));

        // init invoice annotation objects
        annot.setVendor(new InvoiceAnnotModel.Vendor());
        annot.setInvoice(new InvoiceAnnotModel.Invoice());
        annot.setBillto(new InvoiceAnnotModel.Billto());
        annot.setTotal(new InvoiceAnnotModel.Total());
        annot.setItems(new ArrayList<InvoiceAnnotModel.Item>());

        // set frequently accessed vars
        Random rnd = model.getRandom();
        Client client = model.getClient();
        Company company = model.getCompany();
        PaymentInfo payment = model.getPaymentInfo();
        ProductContainer pc = model.getProductContainer();

        IDNumbers idNumbers = company.getIdNumbers();
        Address address = company.getAddress();
        String cur = pc.getCurrency();

        // get gen config probability map loading from config json file, int value out of 100, 60 -> 60% proba
        Map<String, Boolean> proba = HelperCommon.getMatchedConfigMap(model.getConfigMaps(), this.name(), rnd);

        // Set fontFaces
        HelperCommon.PDCustomFonts fontSet = HelperCommon.getRandomPDFontFamily(document, rnd);
        PDFont fontN = fontSet.getFontNormal();
        PDFont fontB = fontSet.getFontBold();
        PDFont fontI = fontSet.getFontItalic();
        PDFont fontNB = (rnd.nextBoolean()) ? fontN : fontB;

        float pageWidth = page.getMediaBox().getWidth();
        float pageHeight = page.getMediaBox().getHeight();
        float pageMiddleX = pageWidth/2;
        float leftPageMargin = 20;
        float rightPageMargin = 20;
        float topPageMargin = 10;
        float bottomPageMargin = 10;

        // colors
        Color white = Color.WHITE;
        Color black = Color.BLACK;
        Color lgray = new Color(220,220,220);
        List<Integer> themeRGB = company.getLogo().getThemeRGB();
        Color themeColor = new Color(themeRGB.get(0), themeRGB.get(1), themeRGB.get(2));
        Color lineStrokeColor = proba.get("line_stroke_black") ? black: themeColor;

        // load logo img
        PDImageXObject logoImg = HelperCommon.loadImage(document, "common/logo/" + company.getLogo().getFullPath());
        float logoWidth; float logoHeight;
        float maxLogoWidth; float maxLogoHeight;
        float posLogoX; float posLogoY;
        float logoScale;

        /*//////////////////   Build Page components now   //////////////////*/

        // logo top
        maxLogoWidth = 130;
        maxLogoHeight = 90;
        logoScale = Math.min(maxLogoWidth/logoImg.getWidth(), maxLogoHeight/logoImg.getHeight());
        logoWidth = logoImg.getWidth() * logoScale;
        logoHeight = logoImg.getHeight() * logoScale;
        posLogoX = leftPageMargin;
        posLogoY = pageHeight-topPageMargin;
        ImageBox logoImgBox = new ImageBox(logoImg, posLogoX, posLogoY, logoWidth, logoHeight, "logo");
        logoImgBox.build(stream,writer);

        // Vendor/Company Address
        VendorInfoBox vendorInfoBox = new VendorInfoBox(fontN,fontB,fontI,9,10,300,lineStrokeColor,model,annot,proba);
        vendorInfoBox.translate(posLogoX, posLogoY-logoImgBox.getBBox().getHeight()-5);
        vendorInfoBox.build(stream,writer);

        // Billing Shipping Address
        float heightBH = 200;
        float widthBH = 225;
        float posBHX = 350;
        float posBHY = pageHeight-topPageMargin-heightBH;
        new BorderBox(lineStrokeColor,white,1, posBHX, posBHY, widthBH, heightBH).build(stream,writer);  // wntire addr block
        new BorderBox(lineStrokeColor,lineStrokeColor,1, posBHX, posBHY+heightBH/2, widthBH, 1).build(stream,writer);  // mid-way addr line box

        float shipX = posBHX+5; float shipY = posBHY+heightBH-10;
        float billX = posBHX+5; float billY = posBHY+heightBH/2-10;

        // remove bordering temporarily
        Boolean addresses_bordered_actual = proba.get("addresses_bordered");
        proba.put("addresses_bordered", false);

        // Shipping Address
        // ship head outside
        new RotatedTextBox(fontNB, 9, posBHX-20, pageHeight-80,  90f, pageWidth, client.getShippingHead()).build(stream,writer);
        model.getClient().setShippingHead("");
        ShippingInfoBox shippingInfoBox = new ShippingInfoBox(fontN,fontNB,fontI,9,9,250,lineStrokeColor,model,annot,proba);
        shippingInfoBox.translate(shipX, shipY);
        shippingInfoBox.build(stream,writer);

        // Billing Address
        // bill head outside
        new RotatedTextBox(fontNB, 9, posBHX-20, pageHeight-170, 90f, pageWidth, client.getBillingHead()).build(stream,writer);
        model.getClient().setBillingHead("");
        BillingInfoBox billingInfoBox = new BillingInfoBox(fontN,fontNB,fontI,9,9,250,lineStrokeColor,model,annot,proba);
        billingInfoBox.translate(billX, billY);
        billingInfoBox.build(stream,writer);
        // restore actual addresses_bordered
        proba.put("addresses_bordered", addresses_bordered_actual);

        // table top information
        float rectGrayY = vendorInfoBox.getBBox().getPosY()-vendorInfoBox.getBBox().getHeight()-5;
        float rectGrayW = 270;
        float rectGrayH = 42;

        // add doc title
        String docTitle = rnd.nextBoolean() ? "Invoice": "Tax Invoice";
        new BorderBox(lgray,lgray,1, leftPageMargin-2, rectGrayY-42, rectGrayW, rectGrayH).build(stream,writer);
        SimpleTextBox titleBox = new SimpleTextBox(fontB,11,0,0, docTitle, EntityTag.TITLE);
        titleBox.translate(leftPageMargin + rectGrayW/2 - titleBox.getBBox().getWidth()/2, rectGrayY-3);  // move to rectGray center
        titleBox.build(stream,writer);
        annot.setTitle(docTitle);

        // invoice ref and date, centred 2 pt right of the centre of the gray box, as the title. A line that is wider
        // than the box less 8 pt gets a smaller font. Thus it ends 2 pt or more inside the box, and it does not start
        // left of the page (VAL-28).
        HorizontalContainer HDateCont = invoiceRefAndDate(model, fontN, 8);
        if (HDateCont.getBBox().getWidth() > rectGrayW - 8) {
            HDateCont = invoiceRefAndDate(model, fontN, 8 * (rectGrayW - 8) / HDateCont.getBBox().getWidth());
        }
        annot.getInvoice().setInvoiceId(model.getReference().getValueInvoice());
        annot.getInvoice().setInvoiceDate(model.getDate().getValueInvoice());
        HDateCont.translate(leftPageMargin + rectGrayW/2 - HDateCont.getBBox().getWidth()/2, rectGrayY-25);
        HDateCont.build(stream,writer);

        // payment order ref and due date
        HorizontalContainer HPayDateCont = new HorizontalContainer(leftPageMargin, 595 );
        HPayDateCont.addElement(new SimpleTextBox(fontB,9,0,0, model.getReference().getLabelOrder()+":  "));
        HPayDateCont.addElement(new SimpleTextBox(fontNB,9,0,0, model.getReference().getValueOrder()+"  ",EntityTag.ONUM ));
        annot.getInvoice().setInvoiceOrderId(model.getReference().getValueOrder());
        HPayDateCont.addElement(new SimpleTextBox(fontB,9,0,0,
                model.getDate().getLabelPaymentDue().toLowerCase(Locale.ROOT)+" "));
        HPayDateCont.addElement(new SimpleTextBox(fontNB,9,0,0, model.getDate().getValuePaymentDue(), EntityTag.DDATE ));
        annot.getInvoice().setInvoiceDueDate(model.getDate().getValuePaymentDue());
        HPayDateCont.build(stream,writer);

        // Product table
        float tableTopPosX = leftPageMargin;
        float tableTopPosY = 580;
        float tableWidth = pageWidth-rightPageMargin-leftPageMargin;
        ProductTableBox productTableBox = new ProductTableBox(
                fontN, fontB, fontI, 8, 8, 600, lineStrokeColor, tableTopPosX, tableTopPosY, tableWidth, model, annot, proba);
        productTableBox.build(stream,writer);

        // payment and table bottom info
        float posMsgX = leftPageMargin, posMsgY = productTableBox.getBBox().getPosY()-productTableBox.getBBox().getHeight()-30;
        VerticalContainer tableFooterInfo = new VerticalContainer(posMsgX, posMsgY, 200);

        HorizontalContainer payCont = new HorizontalContainer(0,0);
        payCont.addElement(new SimpleTextBox(fontNB,9,0,0, payment.getLabelPaymentType()+": "));
        payCont.addElement(new SimpleTextBox(fontNB,9,0,0, payment.getValuePaymentType()+", ",EntityTag.PMODE));
        payCont.addElement(new SimpleTextBox(fontB,9,0,0, pc.getFmtTotalWithTaxAndDiscount(),EntityTag.TA));

        tableFooterInfo.addElement(payCont);
        tableFooterInfo.addElement(new SimpleTextBox(fontN,8,0,0, "The contract of the trust specifies the guarantees and services you benefit from"));
        tableFooterInfo.build(stream,writer);
        float tableBottom = productTableBox.getBBox().getPosY() - productTableBox.getBBox().getHeight();
        float footerInfoBottom = tableFooterInfo.getBBox().getPosY() - tableFooterInfo.getBBox().getHeight();

        // The disclaimer and the company info are at the page bottom, the company info above the disclaimer. The
        // payment box, the signature and the note are drawn only in the space between these blocks and the text above
        // them (VAL-7).
        HorizontalContainer footerExtraInfo = new HorizontalContainer(0,0);
        footerExtraInfo.addElement(new SimpleTextBox(fontN,7,0,0, "Disclaimer: The legal terms and conditions that apply to this Order shall be exclusively as per the company's Purchase Order Conditions"));
        footerExtraInfo.translate(pageMiddleX-footerExtraInfo.getBBox().getWidth()/2, bottomPageMargin+10);
        footerExtraInfo.build(stream,writer);
        float footerTop = footerExtraInfo.getBBox().getPosY();

        // Footer company info
        if (proba.get("vendor_info_footer")) {
            int fSize = 7 + rnd.nextInt(3);
            FootCompanyBox footCompanyBox = new FootCompanyBox(fontN,fontB,fontI,fSize,fSize+1,themeColor, pageWidth-leftPageMargin-rightPageMargin,model,annot,proba);
            float fW = footCompanyBox.getBBox().getWidth();
            footCompanyBox.alignElements(HAlign.CENTER, fW);
            footerTop = Math.max(60, footerTop + 2 + footCompanyBox.getBBox().getHeight());
            footCompanyBox.translate(pageMiddleX-fW/2, footerTop);
            footCompanyBox.build(stream,writer);
        }

        // Payment Info and Address, on the other side from the signature
        PaymentInfoBox paymentBox = null;
        if (proba.get("payment_address")) {
            float pAX = proba.get("signature_bottom_left") ? billX: leftPageMargin;
            float pAW = Math.min(350, pageWidth - rightPageMargin - pAX); // the box ends in the page (VAL-10)
            float pAY = footerInfoBottom - 15;

            proba.put("vendor_tax_number_top", proba.get("vendor_address_tax_number"));
            paymentBox = new PaymentInfoBox(fontN,fontB,fontI,9,10,pAW,lineStrokeColor,model,annot,proba);
            if (pAY - paymentBox.getBBox().getHeight() >= footerTop + 3) {
                paymentBox.translate(pAX, pAY);
                paymentBox.build(stream,writer);
            } else {
                paymentBox = null;
            }
        }

        // Add Signature at bottom, below the text above it
        if (proba.get("signature_bottom")) {
            String sigName = company.getName().length() < 25 ? company.getName() : "";
            SimpleTextBox sigTextBox = new SimpleTextBox(fontN,8,0,0,List.of(new Part(company.getSignature().getLabel()+" "),
                    new Part(sigName, EntityTag.SN)));

            float sigTX;
            float sigTY = 130;
            if (proba.get("signature_bottom_left")) {  // bottom left
                sigTX = leftPageMargin + 25;
            } else {                                     // bottom right
                sigTX = pageWidth - sigTextBox.getBBox().getWidth() - 50;
            }
            sigTextBox.translate(sigTX, sigTY);

            PDImageXObject sigImg = HelperCommon.loadImage(document, "common/signature/" + company.getSignature().getFullPath());

            float maxSW = 110, maxSH = 65;
            float sigScale = Math.min(maxSW/sigImg.getWidth(), maxSH/sigImg.getHeight());
            float sigW = sigImg.getWidth() * sigScale;
            float sigH = sigImg.getHeight() * sigScale;
            // align signature to center of sigTextBox bbox
            float sigIX = sigTextBox.getBBox().getPosX() + sigTextBox.getBBox().getWidth()/2 - sigW/2;
            float sigIY = sigTY + sigH + 10;

            // The lowest text above the signature: the table, and the boxes below it that the signature is under
            float sigLeft = Math.min(sigTX - 10, sigIX);
            float sigRight = Math.max(sigTX + sigTextBox.getBBox().getWidth() + 5, sigIX + sigW);
            float above = tableBottom;
            for (ElementBox box : new ElementBox[] {tableFooterInfo, paymentBox}) {
                if (box != null && box.getBBox().getPosX() < sigRight
                        && box.getBBox().getPosX() + box.getBBox().getWidth() > sigLeft) {
                    above = Math.min(above, box.getBBox().getPosY() - box.getBBox().getHeight());
                }
            }
            if (sigIY <= above - 3) {
                sigTextBox.build(stream,writer);
                new HorizontalLineBox(
                        sigTX - 10, sigTY + 5,
                        sigTX + sigTextBox.getBBox().getWidth() + 5, sigTY + 5,
                        lineStrokeColor).build(stream,writer);
                new ImageBox(sigImg, sigIX, sigIY, sigW, sigH, "signature").build(stream,writer);
            }
        }

        // Add company stamp watermark
        if (proba.get("stamp_bottom")) {
            float alpha = HelperCommon.rand_uniform(0.6f, 0.8f, rnd);
            float resDim = 105 + rnd.nextInt(20);
            float xPosStamp, yPosStamp;
            // draw to lower right if signature in bottom or lower left if signature in bottom left
            if (proba.get("signature_bottom") && rnd.nextInt(3) < 2) {
                xPosStamp = ((proba.get("signature_bottom_left")) ? leftPageMargin + 5 : 405) + rnd.nextInt(10);
                yPosStamp = 125 + rnd.nextInt(5);
            }
            else {  // draw to lower center
                xPosStamp = pageWidth/2 - (resDim/2) + rnd.nextInt(5) - 5;
                yPosStamp = 125 + rnd.nextInt(5);
            }
            StampBox stampBox = new StampBox(resDim,resDim,alpha,model,document,company,proba);
            // yPosStamp is the bottom of the stamp, and the box keeps its top
            stampBox.translate(xPosStamp, yPosStamp + stampBox.getBBox().getHeight());
            stampBox.build(stream,writer);
        }
        // if no signature and no stamp, then add a footer note below the text on the left, left of a payment box on
        // the right
        else if (!proba.get("signature_bottom")) {
            String noStampMsg = "*This document is computer generated and does not require a signature or \nthe Company's stamp in order to be considered valid";
            float noteY = footerInfoBottom - 10;
            if (paymentBox != null && paymentBox.getBBox().getPosX() == leftPageMargin) {
                noteY = paymentBox.getBBox().getPosY() - paymentBox.getBBox().getHeight() - 10;
            }
            SimpleTextBox noteBox = new SimpleTextBox(fontN, 7, leftPageMargin, noteY, noStampMsg);
            if (noteBox.getBBox().getWidth() > billX - 10 - leftPageMargin) {
                noteBox.setWidth(billX - 10 - leftPageMargin);
            }
            if (noteY - noteBox.getBBox().getHeight() >= footerTop + 3) {
                noteBox.build(stream,writer);
            }
        }

        // Add bg logo watermark or confidential stamp, but not both at once
        if (proba.get("confidential_watermark")) {
            // Add confidential watermark
            HelperImage.addWatermarkTextPDF(document, page, StandardFonts.HELVETICA, "confidential", rnd);
        }
        else if (proba.get("logo_watermark")) {
            // Add watermarked background logo
            HelperImage.addWatermarkImagePDF(document, page, logoImg, rnd);
        }

        writer.writeEndElement();
    }

    // The line of the invoice reference and the invoice date, in the font size
    private static HorizontalContainer invoiceRefAndDate(InvoiceModel model, PDFont font, float size)
            throws Exception {
        HorizontalContainer line = new HorizontalContainer(0,0);
        line.addElement(new SimpleTextBox(font,size,0,0, model.getReference().getLabelInvoice()+":  "));
        line.addElement(new SimpleTextBox(font,size,0,0, model.getReference().getValueInvoice()+"  ", EntityTag.IN ));
        line.addElement(new SimpleTextBox(font,size,0,0,
                model.getDate().getLabelInvoice().toLowerCase(Locale.ROOT)+" "));
        line.addElement(new SimpleTextBox(font,size,0,0, model.getDate().getValueInvoice(), EntityTag.IDATE ));
        return line;
    }
}
