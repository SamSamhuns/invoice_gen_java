package com.ssdgen.generator.documents.layout.amazon;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.helper.HelperImage;
import com.ssdgen.generator.documents.layout.InvoiceLayout;

import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.PaymentInfo;
import com.ssdgen.generator.documents.data.model.Client;
import com.ssdgen.generator.documents.data.model.Company;
import com.ssdgen.generator.documents.data.model.ProductContainer;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.product.ProductTableBox;
import com.ssdgen.generator.documents.element.payment.PaymentInfoBox;
import com.ssdgen.generator.documents.element.head.VendorInfoBox;
import com.ssdgen.generator.documents.element.head.BillingInfoBox;
import com.ssdgen.generator.documents.element.head.ShippingInfoBox;
import com.ssdgen.generator.documents.element.footer.StampBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;

import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import jakarta.enterprise.context.ApplicationScoped;
import javax.xml.stream.XMLStreamWriter;
import java.awt.image.BufferedImage;
import java.awt.Color;
import java.util.Random;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;


@ApplicationScoped
public class AmazonLayout implements InvoiceLayout {

    @Override
    public String name() {
        return "Amazon";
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
        String cur = pc.getCurrency();

        // get gen config probability map loading from config json file, int value out of 100, 60 -> 60% proba
        Map<String, Boolean> proba = HelperCommon.getMatchedConfigMap(model.getConfigMaps(), this.name(), rnd);

        // get barcode number
        String barcodeNum = model.getReference().getValueBarcode();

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
        float topPageMargin = rightPageMargin;
        float bottomPageMargin = 8;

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

        new BorderBox(HelperCommon.getRandomColor(6, rnd), white, 4, 0, 0, pageWidth, pageHeight).build(stream,writer);

        // The left side of the logo at the top right, or the page edge when the page has no logo at the top
        float topLogoX = pageWidth;
        // Barcode top, at the right margin: the vendor box on the left can be 300 pt wide (VAL-7)
        if (proba.get("barcode_top")) {
            new ImageBox(barcodeImg, pageWidth - rightPageMargin - barcodeImg.getWidth(), pageHeight-topPageMargin, barcodeImg.getWidth(), (float)(barcodeImg.getHeight() / 1.5), "barcode:"+barcodeNum).build(stream,writer);
        }
        // Or Logo top
        else if (proba.get("logo_top")) {
            maxLogoWidth = 150;
            maxLogoHeight = 90;
            logoScale = Math.min(maxLogoWidth/logoImg.getWidth(), maxLogoHeight/logoImg.getHeight());
            logoWidth = logoImg.getWidth() * logoScale;
            logoHeight = logoImg.getHeight() * logoScale;
            posLogoX = pageWidth-logoWidth-rightPageMargin;
            posLogoY = pageHeight-topPageMargin;
            new ImageBox(logoImg, posLogoX, posLogoY, logoWidth, logoHeight, "logo").build(stream,writer);
            topLogoX = posLogoX;
        }

        // title and rext top
        VerticalContainer topTextCont = new VerticalContainer(leftPageMargin, 810, 500);
        topTextCont.addElement(new SimpleTextBox(fontN, 9, 0, 0, "Page 1 of 1" + ((rnd.nextBoolean()) ? ", 1-1/1": ".")));
        String docTitle = (rnd.nextBoolean() ? "Tax Invoice": "Invoice");
        // "<title> for <date>", "<title> dated <date>" or "<label> <number> for <date>"
        Part date = new Part(model.getDate().getValueInvoice(), EntityTag.IDATE);
        List<Part> textTopInv = List.of(new Part(docTitle, EntityTag.TITLE),
                new Part(rnd.nextBoolean() ? " for " : " dated "), date);
        if (proba.get("text_top_invoice_number") && !proba.get("invoice_number_top")) {  // inc invoice number if not mentioned below
            textTopInv = List.of(new Part(model.getReference().getLabelInvoice()+" "),
                    new Part(model.getReference().getValueInvoice(), EntityTag.IN), new Part(" for "), date);
            annot.getInvoice().setInvoiceId(model.getReference().getValueInvoice());
        }
        topTextCont.addElement(new SimpleTextBox(fontN, 9, 0, 0, textTopInv));
        topTextCont.addElement(new SimpleTextBox(fontNB, 13, 0, 0, docTitle, EntityTag.TITLE));
        // The top text is centred on the page when there is no barcode at the top, and when the centred text ends 2 pt
        // or more left of the logo. Else it starts at the left margin: a long text in a wide font goes under a wide
        // logo.
        float topTextWidth = topTextCont.getBBox().getWidth();
        if (proba.get("text_top_center") && !proba.get("barcode_top")
                && pageMiddleX + topTextWidth/2 <= topLogoX - 2) {
            topTextCont.alignElements(HAlign.CENTER, topTextWidth);
            topTextCont.translate(pageMiddleX - topTextWidth/2 - leftPageMargin, 0);
        }
        annot.setTitle(docTitle);
        annot.getInvoice().setInvoiceDate(model.getDate().getValueInvoice());
        topTextCont.build(stream,writer);

        // Vendor/Company Address
        proba.put("vendor_address_tax_number", false);
        VendorInfoBox vendorInfoBox = new VendorInfoBox(fontN,fontB,fontI,9,10,300,lineStrokeColor,model,annot,proba);
        vendorInfoBox.translate(leftPageMargin, 760);
        vendorInfoBox.build(stream,writer);

        // The info lines of each side go up from y = 670, one line height apart (VAL-7)
        float leftTopInfoY = 670;
        // if no "vendor_address_phone_fax" then Purchase Order Number, Left side
        if (proba.get("purchase_order_number_top") && !proba.get("vendor_address_phone") && !proba.get("vendor_address_fax")) {
            SimpleTextBox orderBox = new SimpleTextBox(fontN, 9, leftPageMargin, leftTopInfoY, List.of(new Part(model.getReference().getLabelOrder()+": "),
                    new Part(model.getReference().getValueOrder(), EntityTag.ONUM)));
            orderBox.build(stream,writer);
            leftTopInfoY += orderBox.getBBox().getHeight();
            annot.getInvoice().setInvoiceOrderId(model.getReference().getValueOrder());
        }
        // TAX number, Left side
        if (proba.get("vendor_tax_number_top")) {
            new SimpleTextBox(fontN, 9, leftPageMargin, leftTopInfoY, List.of(new Part(company.getIdNumbers().getVatLabel() + ": "),
                    new Part(company.getIdNumbers().getVatValue(), EntityTag.SVAT))).build(stream,writer);
            annot.getVendor().setVendorTrn(company.getIdNumbers().getVatValue());
        }

        // The info lines of the right side start at the page middle, or right of the vendor box and of its border (1.5
        // pt outside the box) when its widest line goes past the middle. A tall vendor box goes down to their height
        // (VAL-23).
        float rightInfoX = Math.max(pageWidth/2,
                vendorInfoBox.getBBox().getPosX() + vendorInfoBox.getBBox().getWidth() + 6);
        float rightTopInfoY = 670;
        // Currency Used, Right side
        if (proba.get("currency_top")) {
            SimpleTextBox currencyBox = new SimpleTextBox(fontN, 9, rightInfoX, rightTopInfoY, List.of(new Part(payment.getLabelAccountCurrency()+": "),
                    new Part(cur, EntityTag.CUR)));
            currencyBox.build(stream,writer);
            rightTopInfoY += currencyBox.getBBox().getHeight();
            annot.getTotal().setCurrency(cur);
        }
        // Payment Terms, Right side
        if (proba.get("payment_terms_top")) {
            SimpleTextBox termsBox = new SimpleTextBox(fontN, 9, rightInfoX, rightTopInfoY, List.of(new Part(payment.getLabelPaymentTerm()+": "),
                    new Part(payment.getValuePaymentTerm(), EntityTag.PTERM)));
            termsBox.build(stream,writer);
            rightTopInfoY += termsBox.getBBox().getHeight();
            annot.getInvoice().setPaymentTerm(payment.getValuePaymentTerm());
        }
        // Payment Due Date if Payment Terms is not mentioned
        else if (proba.get("payment_due_top")) {
            SimpleTextBox dueBox = new SimpleTextBox(fontN, 9, rightInfoX, rightTopInfoY, List.of(new Part(model.getDate().getLabelPaymentDue()+": "),
                    new Part(model.getDate().getValuePaymentDue(), EntityTag.DDATE)));
            dueBox.build(stream,writer);
            rightTopInfoY += dueBox.getBBox().getHeight();
            annot.getInvoice().setInvoiceDueDate(model.getDate().getValuePaymentDue());
        }
        // invoice number, Right side
        if (proba.get("invoice_number_top")) {
            new SimpleTextBox(fontN, 9, rightInfoX, rightTopInfoY, List.of(new Part(model.getReference().getLabelInvoice() + ": "),
                    new Part(model.getReference().getValueInvoice(), EntityTag.IN))).build(stream,writer);
            annot.getInvoice().setInvoiceId(model.getReference().getValueInvoice());
        }

        new HorizontalLineBox(leftPageMargin, 650, pageWidth-rightPageMargin, 650, lineStrokeColor).build(stream,writer);

        // check if billing and shipping addresses should be switched
        float rightColumnX = pageWidth/2 + rnd.nextInt(5);
        float leftAddrX = leftPageMargin;
        float rightAddrX = rightColumnX;
        if (proba.get("switch_bill_ship_addresses")) {
            float tmp = leftAddrX; leftAddrX=rightAddrX; rightAddrX=tmp;
        }
        float billX = leftAddrX; float billY = 645;
        float shipX = rightAddrX; float shipY = 645;

        // Billing Address
        BillingInfoBox billingInfoBox = new BillingInfoBox(fontN,fontNB,fontI,9,9,250,lineStrokeColor,model,annot,proba);
        billingInfoBox.translate(billX, billY);
        billingInfoBox.build(stream,writer);

        // Shipping Address
        ShippingInfoBox shippingInfoBox = new ShippingInfoBox(fontN,fontNB,fontI,9,9,250,lineStrokeColor,model,annot,proba);
        shippingInfoBox.translate(shipX, shipY);
        shippingInfoBox.build(stream,writer);

        // Product table
        float tableTopPosX = leftPageMargin;
        // the table starts below the taller address box (VAL-7)
        float tableTopPosY = Math.min(billingInfoBox.getBBox().getPosY() - billingInfoBox.getBBox().getHeight(),
                shippingInfoBox.getBBox().getPosY() - shippingInfoBox.getBBox().getHeight()) - 15;
        float tableWidth = pageWidth-rightPageMargin-leftPageMargin;
        ProductTableBox productTableBox = new ProductTableBox(
                fontN, fontB, fontI, 8, 8, 600, lineStrokeColor, tableTopPosX, tableTopPosY, tableWidth, model, annot, proba);
        productTableBox.build(stream,writer);

        // Payment Info and Address, on the other side from the signature. The footer area is below y = 140: the
        // signature text, the note, the footer line and text, the bottom logo and the bottom barcode. A payment box
        // that does not end above it is not drawn (VAL-7).
        if (proba.get("payment_address")) {
            float pAX = proba.get("signature_bottom_left") ? rightColumnX: leftPageMargin;
            float pAW = Math.min(350, pageWidth - rightPageMargin - pAX); // the box ends in the page (VAL-10)
            float pAY = productTableBox.getBBox().getPosY() - productTableBox.getBBox().getHeight() - 10;

            PaymentInfoBox paymentBox = new PaymentInfoBox(fontN,fontB,fontI,9,10,pAW,lineStrokeColor,model,annot,proba);
            if (pAY - paymentBox.getBBox().getHeight() >= 140) {
                paymentBox.translate(pAX, pAY);
                paymentBox.build(stream,writer);
            }
        }

        // Add Signature at bottom, below the body. The body can be long, thus a signature that the body reaches is not
        // drawn (VAL-7).
        float bodyBottom = productTableBox.getBBox().getPosY() - productTableBox.getBBox().getHeight();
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

            if (sigIY <= bodyBottom - 3) {
                sigTextBox.build(stream,writer);
                new HorizontalLineBox(
                        sigTX - 10, sigTY + 5,
                        sigTX + sigTextBox.getBBox().getWidth() + 5, sigTY + 5,
                        lineStrokeColor).build(stream,writer);
                new ImageBox(sigImg, sigIX, sigIY, sigW, sigH, "signature").build(stream,writer);
            }
        }

        float footerHLineY = 110;
        float footerBottom = footerHLineY; // the bottom of the footer text
        List<SimpleTextBox> footerLines = List.of(); // the lines of the footer text
        // Add footer line and info if footer_info to be used and number of items less than 5
        if (proba.get("footer_info") && pc.getProducts().size() < 5) {
            new HorizontalLineBox(leftPageMargin, footerHLineY, pageWidth-rightPageMargin, footerHLineY, lineStrokeColor).build(stream,writer);

            VerticalContainer verticalFooterCont = new VerticalContainer(leftPageMargin, footerHLineY-10, 450);
            String compEmail = ((company.getWebsite() == null) ? "company.domain.com" :  company.getWebsite());
            String footerLine1 = (rnd.nextBoolean()) ? String.format("To return an item, visit %s/returns", compEmail) : String.format("For feedback, visit %s/feedback", compEmail);
            String footerLine2 = (rnd.nextBoolean()) ? "For more information on orders, visit http://" : "For queries on orders, visit http://";
            String footerLine3 = (rnd.nextBoolean()) ? String.format("%s/account-name", compEmail) : String.format("%s/orders", compEmail);
            footerLines = List.of(new SimpleTextBox(fontB, 9, 0, 0, footerLine1), new SimpleTextBox(fontB, 9, 0, 0, footerLine2),
                    new SimpleTextBox(fontB, 9, 0, 0, footerLine3),
                    new SimpleTextBox(((rnd.nextInt(100) < 40) ? fontN : fontB), 9, 0, 0, barcodeNum));
            for (SimpleTextBox line : footerLines) {
                verticalFooterCont.addElement(line);
            }

            if (proba.get("footer_info_center")) {
                float footerWidth = verticalFooterCont.getBBox().getWidth();
                verticalFooterCont.alignElements(HAlign.CENTER, footerWidth);
                verticalFooterCont.translate(pageMiddleX - footerWidth/2 - leftPageMargin, 0);
            }
            verticalFooterCont.build(stream,writer);
            footerBottom = verticalFooterCont.getBBox().getPosY() - verticalFooterCont.getBBox().getHeight();
        }

        // Logo Bottom if logo is not at top or barcode at top, below the body, and only where it does not meet a line of
        // the footer text. A long website makes a long footer line (VAL-27).
        if (!proba.get("logo_top") | proba.get("barcode_top")) {
            maxLogoWidth = 120;
            maxLogoHeight = 80;
            logoScale = Math.min(maxLogoWidth/logoImg.getWidth(), maxLogoHeight/logoImg.getHeight());
            logoWidth = logoImg.getWidth() * logoScale;
            logoHeight = logoImg.getHeight() * logoScale;
            posLogoX = pageWidth-logoWidth-rightPageMargin;
            posLogoY = bottomPageMargin+logoHeight+footerHLineY/2-logoHeight/2;
            boolean apart = true;
            for (SimpleTextBox line : footerLines) {
                BoundingBox box = line.getBBox();
                apart &= box.getPosX() + box.getWidth() <= posLogoX - 2 || box.getPosY() <= posLogoY - logoHeight
                        || box.getPosY() - box.getHeight() >= posLogoY;
            }
            if (posLogoY <= bodyBottom - 3 && apart) {
                new ImageBox(logoImg, posLogoX, posLogoY, logoWidth, logoHeight, "logo").build(stream,writer);
            }
        }

        // Barcode bottom, below the footer text: a font with a tall font box makes the text end lower (VAL-7)
        if (proba.get("barcode_bottom")) {
            float bW = barcodeImg.getWidth() - 15;
            float bH = Math.min(barcodeImg.getHeight() - 72, footerBottom - 2 - bottomPageMargin);
            new ImageBox(barcodeImg, leftPageMargin, bottomPageMargin+bH, bW, bH, "barcode:"+barcodeNum).build(stream,writer);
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
        // if no signature and no stamp, then add a footer note, below the body. The note ends 0.5 pt or more above the
        // footer line, which is 1 pt wide. Thus, in a font with a tall font box, the note starts higher than y = 130.
        else if (!proba.get("signature_bottom")) {
            String noStampMsg = "*This document is computer generated and does not require a signature or \nthe Company's stamp in order to be considered valid";
            SimpleTextBox noteBox = new SimpleTextBox(fontN, 7, 20, 0, noStampMsg);
            float noteY = Math.max(130, footerHLineY + 1 + noteBox.getBBox().getHeight());
            if (noteY <= bodyBottom - 3) {
                noteBox.translate(0, noteY);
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
}
