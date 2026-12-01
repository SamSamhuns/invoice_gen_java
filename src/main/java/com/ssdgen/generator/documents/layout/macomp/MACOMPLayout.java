package com.ssdgen.generator.documents.layout.macomp;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.helper.HelperImage;

import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.PaymentInfo;
import com.ssdgen.generator.documents.data.model.InvoiceNumber;
import com.ssdgen.generator.documents.data.model.Client;
import com.ssdgen.generator.documents.data.model.Company;
import com.ssdgen.generator.documents.data.model.ProductContainer;

import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.head.VendorInfoBox;
import com.ssdgen.generator.documents.element.head.BillingInfoBox;
import com.ssdgen.generator.documents.element.head.ShippingInfoBox;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.product.ProductTableBox;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.payment.PaymentInfoBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.footer.StampBox;
import com.ssdgen.generator.documents.element.footer.FootCompanyBox;

import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.xml.stream.XMLStreamWriter;
import java.awt.image.BufferedImage;
import java.awt.Color;
import java.util.Random;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;


public class MACOMPLayout implements InvoiceLayout {

    @Override
    public String name() {
        return "MACOMP";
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
        InvoiceNumber ref = model.getReference();
        PaymentInfo payment = model.getPaymentInfo();
        ProductContainer pc = model.getProductContainer();
        String cur = pc.getCurrency();

        // get gen config probability map loading from config json file, int value out of 100, 60 -> 60% proba
        Map<String, Boolean> proba = HelperCommon.getMatchedConfigMap(model.getConfigMaps(), this.name(), rnd);

        // get barcode number
        String barcodeNum = ref.getValueBarcode();

        // Set fontFaces
        HelperCommon.PDCustomFonts fontSet = HelperCommon.getRandomPDFontFamily(document, rnd);
        PDFont fontN = fontSet.getFontNormal();
        PDFont fontB = fontSet.getFontBold();
        PDFont fontI = fontSet.getFontItalic();
        PDFont fontNB = (rnd.nextBoolean()) ? fontN: fontB;

        // Page coords
        float pageWidth = page.getMediaBox().getWidth();
        float pageHeight = page.getMediaBox().getHeight();
        float pageMiddleX = pageWidth/2;
        float leftPageMargin = 25;
        float rightPageMargin = 25;
        float bottomPageMargin = 8;
        float topPageMargin = 8;
        float fontSize = 8;

        // colors
        Color white = Color.WHITE;
        Color black = Color.BLACK;
        List<Integer> themeRGB = company.getLogo().getThemeRGB();
        themeRGB = themeRGB.stream().map(v -> Math.max((int)(v*0.7f), 0)).collect(Collectors.toList()); // darken colors
        Color themeColor = new Color(themeRGB.get(0), themeRGB.get(1), themeRGB.get(2));
        Color lineStrokeColor = proba.get("line_stroke_black") ? black: themeColor;

        // load logo img
        PDImageXObject logoImg = HelperCommon.loadImage(document, "common/logo/" + company.getLogo().getFullPath());
        float logoWidth; float logoHeight;
        float maxLogoWidth; float maxLogoHeight;
        float posLogoX; float posLogoY;
        float logoScale;
        // gen barcode img
        BufferedImage barcodeBufImg = HelperImage.generateEAN13BarcodeImage(barcodeNum);
        PDImageXObject barcodeImg = LosslessFactory.createFromImage(document, barcodeBufImg);

        ///////////////////////////////////      Build Page components now      ////////////////////////////////////

        String docTitle = (rnd.nextBoolean() ? "Tax Invoice": "Invoice");
        float vendorWidth = 260; // the vendor box ends left of the title (VAL-7)
        if (proba.get("doc_title_top")) {
            SimpleTextBox docTitleBox = new SimpleTextBox(fontB, 15,0,0, docTitle,EntityTag.TITLE);
            docTitleBox.translate(pageMiddleX-docTitleBox.getBBox().getWidth()/2, pageHeight-topPageMargin);
            docTitleBox.build(stream,writer);
            annot.setTitle(docTitle);
            vendorWidth = Math.min(vendorWidth, docTitleBox.getBBox().getPosX() - 10 - leftPageMargin);
        }

        // Logo top
        if (proba.get("logo_top")) {
            maxLogoWidth = 150;
            maxLogoHeight = 90;
            logoScale = Math.min(maxLogoWidth/logoImg.getWidth(), maxLogoHeight/logoImg.getHeight());
            logoWidth = logoImg.getWidth() * logoScale;
            logoHeight = logoImg.getHeight() * logoScale;
            posLogoX = pageWidth-logoWidth-rightPageMargin;
            posLogoY = pageHeight-topPageMargin;
            new ImageBox(logoImg, posLogoX, posLogoY, logoWidth, logoHeight, "logo").build(stream,writer);
        }
        else if (proba.get("barcode_top")) {
            float bW = (float)(barcodeImg.getWidth() / 1.5);
            float bH = (float)(barcodeImg.getHeight() / 2);
            new ImageBox(barcodeImg, pageWidth-bW-rightPageMargin, pageHeight-topPageMargin, bW, bH, "barcode:"+barcodeNum).build(stream,writer);
        }

        // Invoice number
        new SimpleTextBox(fontB, fontSize+2, pageMiddleX, 740, List.of(new Part(ref.getLabelInvoice()+" : "),
                new Part(ref.getValueInvoice(), EntityTag.IN))).build(stream,writer);
        annot.getInvoice().setInvoiceId(ref.getValueInvoice());

        // Vendor/company address
        VendorInfoBox vendorInfoBox = new VendorInfoBox(fontN,fontB,fontI,9,10,vendorWidth,lineStrokeColor,model,annot,proba);
        vendorInfoBox.translate(leftPageMargin, pageHeight-topPageMargin);
        vendorInfoBox.build(stream,writer);

        // Billing Address
        BillingInfoBox billingInfoBox = new BillingInfoBox(fontN,fontNB,fontI,8,9,260,lineStrokeColor,model,annot,proba);

        // Shipping Address
        ShippingInfoBox shippingInfoBox = new ShippingInfoBox(fontN,fontNB,fontI,8,9,260,lineStrokeColor,model,annot,proba);

        // check if billing and shipping addresses should be switched. The upper address box starts at y = 700, the
        // lower one at y = 600 or below the upper one (VAL-7).
        float topY = 700, botY = 600;
        ElementBox upperAddress = billingInfoBox, lowerAddress = shippingInfoBox;
        if (proba.get("switch_bill_ship_addresses")) {
            upperAddress = shippingInfoBox;
            lowerAddress = billingInfoBox;
        }
        upperAddress.translate(leftPageMargin, topY);
        lowerAddress.translate(leftPageMargin, Math.min(botY, topY - upperAddress.getBBox().getHeight() - 5));
        billingInfoBox.build(stream,writer);
        shippingInfoBox.build(stream,writer);
        float addressBottom = lowerAddress.getBBox().getPosY() - lowerAddress.getBBox().getHeight();

        // Payment Info and Address
        float infoTop = botY;
        if (proba.get("payment_address")) {
            float pAX = pageMiddleX, pAY = topY;
            float pAW = Math.min(300, pageWidth - rightPageMargin - pAX); // the box ends in the page (VAL-10)
            proba.put("vendor_tax_number_top", proba.get("vendor_address_tax_number"));

            PaymentInfoBox paymentBox = new PaymentInfoBox(fontN,fontB,fontI,8,9,pAW,lineStrokeColor,model,annot,proba);
            paymentBox.translate(pAX, pAY);
            paymentBox.build(stream,writer);
            // the invoice info starts below the payment box (VAL-7)
            infoTop = Math.min(infoTop, pAY - paymentBox.getBBox().getHeight() - 5);
        }

        // table top invoice info
        VerticalContainer invoiceInfoCont = new VerticalContainer(pageMiddleX, infoTop, 400);

        float[] configRowInfo = {150f, 200f};
        if (proba.get("invoice_date_top")) {
            TableRowBox infoRow1 = new TableRowBox(configRowInfo, 0, 0);
            infoRow1.addElement(new SimpleTextBox(fontB, fontSize+1, 0,0, model.getDate().getLabelInvoice(),black, null, HAlign.LEFT));
            infoRow1.addElement(new SimpleTextBox(fontN, fontSize, 0,0, model.getDate().getValueInvoice(), EntityTag.IDATE));
            invoiceInfoCont.addElement(infoRow1);
            invoiceInfoCont.addElement(new BorderBox(white,white, 0,0, 0,0,2));
            annot.getInvoice().setInvoiceDate(model.getDate().getValueInvoice());
        }
        else {  // payment due date
            TableRowBox infoRow1 = new TableRowBox(configRowInfo, 0, 0);
            infoRow1.addElement(new SimpleTextBox(fontB, fontSize+1, 0,0, model.getDate().getLabelPaymentDue(),black, null, HAlign.LEFT));
            infoRow1.addElement(new SimpleTextBox(fontN, fontSize, 0,0, model.getDate().getValuePaymentDue(), EntityTag.DDATE));
            invoiceInfoCont.addElement(infoRow1);
            invoiceInfoCont.addElement(new BorderBox(white,white, 0,0, 0,0,2));
            annot.getInvoice().setInvoiceDueDate(model.getDate().getValuePaymentDue());
        }
        // client number
        TableRowBox infoRow2 = new TableRowBox(configRowInfo,0, 0);
        infoRow2.addElement(new SimpleTextBox(fontB, fontSize+1, 0,0, ref.getLabelClient(),black, null, HAlign.LEFT));
        infoRow2.addElement(new SimpleTextBox(fontN, fontSize, 0,0, ref.getValueClient(), EntityTag.CNUM));
        invoiceInfoCont.addElement(infoRow2);
        invoiceInfoCont.addElement(new BorderBox(white,white, 0,0, 0,0,2));
        // purchase order id
        TableRowBox infoRow3 = new TableRowBox(configRowInfo,0, 0);
        infoRow3.addElement(new SimpleTextBox(fontB, fontSize+1, 0,0, ref.getLabelOrder(),black, null, HAlign.LEFT));
        infoRow3.addElement(new SimpleTextBox(fontN, fontSize, 0,0, ref.getValueOrder(),black, null, HAlign.LEFT, EntityTag.ONUM));
        invoiceInfoCont.addElement(infoRow3);
        invoiceInfoCont.addElement(new BorderBox(white,white, 0,0, 0,0,2));
        annot.getInvoice().setInvoiceOrderId(ref.getValueOrder());

        if (proba.get("payment_terms_top")) {
            TableRowBox infoRow4 = new TableRowBox(configRowInfo,0, 0);
            infoRow4.addElement(new SimpleTextBox(fontB, fontSize+1, 0,0, payment.getLabelPaymentTerm(),black, null, HAlign.LEFT));
            infoRow4.addElement(new SimpleTextBox(fontN, fontSize, 0,0, payment.getValuePaymentTerm(),black, null, HAlign.LEFT, EntityTag.PTERM));
            invoiceInfoCont.addElement(infoRow4);
            invoiceInfoCont.addElement(new BorderBox(white,white, 0,0, 0,0,2));
            annot.getInvoice().setPaymentTerm(payment.getValuePaymentTerm());
        }
        else {  // payment type
            TableRowBox infoRow4 = new TableRowBox(configRowInfo,0, 0);
            infoRow4.addElement(new SimpleTextBox(fontB, fontSize+1, 0,0, payment.getLabelPaymentType(),black, null, HAlign.LEFT));
            infoRow4.addElement(new SimpleTextBox(fontN, fontSize, 0,0, payment.getValuePaymentType(),black, null, HAlign.LEFT, EntityTag.PMODE));
            invoiceInfoCont.addElement(infoRow4);
            invoiceInfoCont.addElement(new BorderBox(white,white, 0,0, 0, 0, 2));
        }
        invoiceInfoCont.build(stream,writer);

        // Product table, below the invoice info and the address boxes (VAL-7)
        float tableTopPosX = leftPageMargin;
        float tableTopPosY = Math.min(invoiceInfoCont.getBBox().getPosY() - invoiceInfoCont.getBBox().getHeight(),
                addressBottom) - 10;
        float tableWidth = pageWidth-rightPageMargin-leftPageMargin;
        ProductTableBox productTableBox = new ProductTableBox(
                fontN, fontB, fontI, 8, 8, 600, lineStrokeColor, tableTopPosX, tableTopPosY, tableWidth, model, annot, proba);
        productTableBox.build(stream,writer);
        float tableBottom = productTableBox.getBBox().getPosY() - productTableBox.getBBox().getHeight();

        float footerLineY = 100;
        new HorizontalLineBox(leftPageMargin,footerLineY,pageWidth-rightPageMargin,footerLineY).build(stream,writer);

        // Add Signature at bottom, below the table (VAL-7)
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

            if (sigIY <= tableBottom - 3) {
                sigTextBox.build(stream,writer);
                new HorizontalLineBox(
                        sigTX - 10, sigTY + 5,
                        sigTX + sigTextBox.getBBox().getWidth() + 5, sigTY + 5,
                        lineStrokeColor).build(stream,writer);
                new ImageBox(sigImg, sigIX, sigIY, sigW, sigH, "signature").build(stream,writer);
            }
        }

        // Logo Bottom if logo is not at top. The footer company info is left of the logo (VAL-7).
        float footerWidth = pageWidth-leftPageMargin-rightPageMargin;
        if (!proba.get("logo_top")) {
            maxLogoWidth = 120;
            maxLogoHeight = 80;
            logoScale = Math.min(maxLogoWidth/logoImg.getWidth(), maxLogoHeight/logoImg.getHeight());
            logoWidth = logoImg.getWidth() * logoScale;
            logoHeight = logoImg.getHeight() * logoScale;
            posLogoX = pageWidth-logoWidth-rightPageMargin;
            posLogoY = bottomPageMargin+logoHeight;
            new ImageBox(logoImg, posLogoX, posLogoY, logoWidth, logoHeight, "logo").build(stream,writer);
            footerWidth = posLogoX - 5 - leftPageMargin;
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
        // if no signature and no stamp, then add a footer note below the table. The note ends 0.5 pt or more above the
        // footer line, which is 1 pt wide. Thus, in a font with a tall font box, the note starts higher than y = 120.
        else if (!proba.get("signature_bottom")) {
            String noStampMsg = "*This document is computer generated and does not require a signature or \nthe Company's stamp in order to be considered valid";
            SimpleTextBox noStampMsgBox = new SimpleTextBox(fontN,7,0,0, noStampMsg);
            float noteY = Math.max(120, footerLineY + 1 + noStampMsgBox.getBBox().getHeight());
            if (noteY <= tableBottom - 3) {
                noStampMsgBox.translate(pageMiddleX-noStampMsgBox.getBBox().getWidth()/2, noteY);
                noStampMsgBox.build(stream,writer);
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

        // footer company name, info, address & contact information at bottom center
        if (proba.get("vendor_info_footer")) {
            FootCompanyBox footCompanyBox = new FootCompanyBox(
                        fontN,fontB,fontI,7,8, themeColor, footerWidth,
                        model,annot,proba);
            float fW = footCompanyBox.getBBox().getWidth();
            footCompanyBox.alignElements(HAlign.CENTER, fW);
            footCompanyBox.translate(leftPageMargin + (footerWidth-fW)/2,55);
            footCompanyBox.build(stream,writer);
        }

        writer.writeEndElement();
    }
}
