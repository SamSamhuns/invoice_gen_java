package com.ssdgen.generator.documents.layout.naturedecouvertes;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.helper.HelperImage;
import com.ssdgen.generator.documents.data.helper.HelperRegex;

import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.ProductContainer;
import com.ssdgen.generator.documents.data.model.PaymentInfo;
import com.ssdgen.generator.documents.data.model.Company;
import com.ssdgen.generator.documents.data.model.Client;

import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.head.VendorInfoBox;
import com.ssdgen.generator.documents.element.head.BillingInfoBox;
import com.ssdgen.generator.documents.element.head.ShippingInfoBox;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.product.ProductTableBox;
import com.ssdgen.generator.documents.element.payment.PaymentInfoBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.line.VerticalLineBox;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.footer.StampBox;
import com.ssdgen.generator.documents.element.footer.FootCompanyBox;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;

import jakarta.enterprise.context.ApplicationScoped;
import javax.xml.stream.XMLStreamWriter;
import java.awt.image.BufferedImage;
import java.util.Random;
import java.awt.Color;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;


@ApplicationScoped
public class NatureDecouvertesLayout implements InvoiceLayout {

    @Override
    public String name() {
        return "Nature&Decouvertes";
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
        float leftPageMargin = 30;
        float rightPageMargin = 30;
        float topPageMargin = 10;
        float bottomPageMargin = 10;

        // colors
        Color white = Color.WHITE;
        Color black = Color.BLACK;
        Color grayish = HelperCommon.getRandomGrayishColor(rnd);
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

        // Logo top
        if (proba.get("logo_top")) {
            maxLogoWidth = 150;
            maxLogoHeight = 90;
            logoScale = Math.min(maxLogoWidth/logoImg.getWidth(), maxLogoHeight/logoImg.getHeight());
            logoWidth = logoImg.getWidth() * logoScale;
            logoHeight = logoImg.getHeight() * logoScale;
            posLogoX = leftPageMargin;
            posLogoY = pageHeight-topPageMargin;
            new ImageBox(logoImg, posLogoX, posLogoY, logoWidth, logoHeight, "logo").build(stream,writer);
        } else {  // Barcode top
            new ImageBox(barcodeImg, leftPageMargin, pageHeight-topPageMargin, barcodeImg.getWidth(), (float)(barcodeImg.getHeight()/2), "barcode:"+barcodeNum).build(stream,writer);
        }

        float topAddrX = 307;
        float topAddrY = pageHeight - topPageMargin;
        ElementBox topBox; // the box at the top right
        // company/vendor info top (switch with billing address sometimes)
        if (proba.get("vendor_address_top")) {
            VendorInfoBox vendorInfoBox = new VendorInfoBox(fontN,fontB,fontI,9,11,250,lineStrokeColor,model,annot,proba);
            vendorInfoBox.translate(topAddrX, topAddrY);
            vendorInfoBox.build(stream,writer);
            topBox = vendorInfoBox;
        }
        else { // add the Payment Info and address
            float pAX = topAddrX;
            float pAW = pageWidth - rightPageMargin - pAX; // the box ends in the page (VAL-10)
            float pAY = topAddrY;
            proba.put("vendor_tax_number_top", proba.get("vendor_address_tax_number"));

            PaymentInfoBox paymentBox = new PaymentInfoBox(fontN,fontB,fontI,8,9,pAW,lineStrokeColor,model,annot,proba);
            paymentBox.translate(pAX, pAY);
            paymentBox.build(stream,writer);
            topBox = paymentBox;
        }

        // check if billing and shipping addresses should be switched
        float leftAddrX = leftPageMargin;
        float rightAddrX = topAddrX;
        if (proba.get("switch_bill_ship_addresses")) {
            float tmp = leftAddrX; leftAddrX=rightAddrX; rightAddrX=tmp;
        }
        // the addresses start below the box at the top right (VAL-7)
        float billX = leftAddrX;
        float billY = Math.min(pageHeight - topPageMargin - 100, topBox.getBBox().getPosY() - topBox.getBBox().getHeight() - 5);
        float shipX = rightAddrX; float shipY = billY;

        // billing address
        BillingInfoBox billingInfoBox = new BillingInfoBox(fontN,fontNB,fontI,9,11,250,lineStrokeColor,model,annot,proba);
        billingInfoBox.translate(billX, billY);
        billingInfoBox.build(stream,writer);

        // shipping address
        ShippingInfoBox shippingInfoBox = new ShippingInfoBox(fontN,fontNB,fontI,9,11,250,lineStrokeColor,model,annot,proba);
        shippingInfoBox.translate(shipX, shipY);
        shippingInfoBox.build(stream,writer);

        // table top order num, order id, invoice id, inv date and due date info, below the taller address box. A
        // container puts each line one line height below the line above it (VAL-7). The right lines end at the right
        // margin, thus a long line wraps (VAL-29).
        float tableTopY = Math.min(billingInfoBox.getBBox().getPosY() - billingInfoBox.getBBox().getHeight(),
                shippingInfoBox.getBBox().getPosY() - shippingInfoBox.getBBox().getHeight()) - 25;
        VerticalContainer leftInfo = new VerticalContainer(leftPageMargin, tableTopY, 0);
        VerticalContainer rightInfo = new VerticalContainer(topAddrX, tableTopY, pageWidth - rightPageMargin - topAddrX);

        if (proba.get("currency_top")) {
            leftInfo.addElement(new SimpleTextBox(fontB,12,0,0, List.of(new Part(payment.getLabelAccountCurrency()+": "),
                    new Part(cur,EntityTag.CUR))));
            annot.getTotal().setCurrency(cur);
        }
        else if (proba.get("purchase_order_number_top")) {
            leftInfo.addElement(new SimpleTextBox(fontB,12,0,0, List.of(new Part(model.getReference().getLabelOrder()+": "),
                    new Part(model.getReference().getValueOrder(),EntityTag.ONUM))));
            annot.getInvoice().setInvoiceOrderId(model.getReference().getValueOrder());

            leftInfo.addElement(new SimpleTextBox(fontNB,12,0,0, List.of(new Part(model.getDate().getLabelPaymentDue()+": "),
                    new Part(model.getDate().getValuePaymentDue(),EntityTag.DDATE))));
            annot.getInvoice().setInvoiceDueDate(model.getDate().getValuePaymentDue());
        }
        if (proba.get("invoice_number_top")) {
            rightInfo.addElement(new SimpleTextBox(fontB,12,0,0, List.of(new Part(model.getReference().getLabelInvoice()+": "),
                    new Part(model.getReference().getValueInvoice(),EntityTag.IN))));
            annot.getInvoice().setInvoiceId(model.getReference().getValueInvoice());

            rightInfo.addElement(new SimpleTextBox(fontNB,12,0,0, List.of(new Part(model.getDate().getLabelInvoice()+": "),
                    new Part(model.getDate().getValueInvoice(),EntityTag.IDATE))));
            annot.getInvoice().setInvoiceDate(model.getDate().getValueInvoice());
        }
        leftInfo.build(stream,writer);
        rightInfo.build(stream,writer);
        ////////////////////////////////////      Building Table      ////////////////////////////////////

        // the table starts below the info lines
        float tableTopPosX = leftPageMargin;
        float tableTopPosY = Math.min(tableTopY - 35,
                tableTopY - Math.max(leftInfo.getBBox().getHeight(), rightInfo.getBBox().getHeight()) - 2);
        float tableWidth = pageWidth - leftPageMargin - rightPageMargin;
        int maxHdrNum = 14;
        ProductTableBox productTableBox = new ProductTableBox(
                maxHdrNum, fontN, fontB, fontI, 8, 8, 600, lineStrokeColor, tableTopPosX, tableTopPosY, tableWidth, model, annot, proba);
        productTableBox.build(stream,writer);

        float xPos = leftPageMargin;
        float yPos = tableTopPosY-12;
        // The frame of the table is 350 pt high. Its bottom is at y = 250 or higher, thus the total, the tax table and
        // the signature below the frame end above the footer (VAL-7).
        float tableHeight = Math.min(350, yPos - 250);
        float[] configRow = productTableBox.getConfigRow();

        // table footer payment & total info. The line left of the last column goes down through the frame below the
        // table. Its place depends on the column widths, for example x = 361 in a table of 3 columns. The total label
        // and the payment means start at x = 340, or more to the left, and end 3 pt or more left of that line (VAL-16).
        float totalLineX = leftPageMargin - 2;
        for (int i = 0; i < configRow.length - 1; i++) {
            totalLineX += configRow[i];
        }
        VerticalContainer paymentInfoCont = new VerticalContainer(340, yPos-tableHeight-5, 250);
        paymentInfoCont.addElement(new SimpleTextBox(fontB,11,0,0,pc.getWithTaxAndDiscountTotalHead()));
        paymentInfoCont.addElement(new SimpleTextBox(fontN,8,0,0,List.of(new Part(payment.getLabelPaymentType()+": "),
                new Part(payment.getValuePaymentType(),EntityTag.PMODE))));
        paymentInfoCont.translate(Math.min(0, totalLineX - 3 - 340 - paymentInfoCont.getBBox().getWidth()), 0);
        paymentInfoCont.build(stream,writer);

        VerticalContainer totalCont = new VerticalContainer(500, yPos-tableHeight-5, 250);
        totalCont.addElement(new SimpleTextBox(fontN,11,0,0,pc.getFmtTotalWithTaxAndDiscount(),EntityTag.TA));
        annot.getTotal().setTotalPrice(pc.getFmtTotalWithTaxAndDiscount());
        totalCont.build(stream,writer);

        float tableBottomY = yPos-tableHeight-paymentInfoCont.getBBox().getHeight()-10;
        // Add vertical borders across columns in table
        new VerticalLineBox(xPos, yPos, xPos, tableBottomY, lineStrokeColor).build(stream,writer);  // first line extends down more
        xPos += configRow[0];
        for (int i=1; i < configRow.length; i++) {
            if (i < configRow.length - 1) {
                new VerticalLineBox(xPos-2, yPos, xPos-2, yPos-tableHeight, lineStrokeColor).build(stream,writer);
            } else {
                new VerticalLineBox(xPos-2, yPos, xPos-2, tableBottomY, lineStrokeColor).build(stream,writer); // penultimate line extends down more
            }
            xPos += configRow[i];
        }
        new VerticalLineBox(xPos, yPos, xPos, tableBottomY, lineStrokeColor).build(stream,writer);  // final line extends down more
        // add table bottom horizontal lines
        new HorizontalLineBox(leftPageMargin, yPos - tableHeight, pageWidth-rightPageMargin, yPos - tableHeight, lineStrokeColor).build(stream,writer);
        new HorizontalLineBox(leftPageMargin, tableBottomY, pageWidth-rightPageMargin, tableBottomY, lineStrokeColor).build(stream,writer);

        ////////////////////////////////////      Finished Table      ////////////////////////////////////

        // text above barcode bottom left
        VerticalContainer backContainer = new VerticalContainer(82, bottomPageMargin+165, 150);
        backContainer.addElement(new SimpleTextBox(fontN,10,0,0,"Label to stick on your package in case of return. "));
        backContainer.addElement(new SimpleTextBox(fontN,8,0,0,List.of(new Part("Order "), new Part(model.getReference().getValueOrder(),EntityTag.ONUM))));
        annot.getInvoice().setInvoiceOrderId(model.getReference().getValueOrder());
        backContainer.build(stream,writer);

        // barcode bottom left
        new ImageBox(barcodeImg, leftPageMargin+20, backContainer.getBBox().getPosY()-backContainer.getBBox().getHeight()-3, 160, 50, "barcode:"+barcodeNum).build(stream,writer);

        // footer table with total amt + total taxFCont info
        float[] footerConfigRow = {55,55,45,60};
        float tFX = 345, tFY = tableBottomY - 10;

        VerticalContainer taxFCont = new VerticalContainer(tFX, tFY, 230);
        HAlign taxAlign = HAlign.CENTER;

        // tax+total label heads
        TableRowBox taxLabelRow = new TableRowBox(footerConfigRow,0,0);
        taxLabelRow.addElement(new SimpleTextBox(fontB,8,0,0, "VAT Code", black,null,taxAlign), false);
        taxLabelRow.addElement(new SimpleTextBox(fontB,8,0,0, pc.getTotalHead(), black,null,taxAlign), false);
        taxLabelRow.addElement(new SimpleTextBox(fontB,8,0,0, pc.getTaxRateHead(), black,null,taxAlign), false);
        taxLabelRow.addElement(new SimpleTextBox(fontB,8,0,0, pc.getTaxTotalHead(), black,null,taxAlign), false);
        taxLabelRow.setBackgroundColor(grayish);
        taxLabelRow.setBorderColor(black);
        taxFCont.addElement(taxLabelRow);

        // The border of a row is 1 pt outside the row. With 1.5 pt between the rows, the top border of the value row is
        // 0.5 pt below the label row.
        taxFCont.addElement(new BorderBox(white,white,0,0,0,0,1.5f));

        // tax+total value heads
        TableRowBox taxValueRow = new TableRowBox(footerConfigRow,0,0);
        taxValueRow.addElement(new SimpleTextBox(fontN,8,0,0, HelperRegex.generate("[0-9]{5}", rnd), black,null,taxAlign), false);
        taxValueRow.addElement(new SimpleTextBox(fontN,8,0,0, pc.getFmtTotal(), black,null,taxAlign,EntityTag.TWTX), false);
        taxValueRow.addElement(new SimpleTextBox(fontN,8,0,0, pc.getFmtTotalTaxRate(), black,null,taxAlign,EntityTag.TXR), false);
        taxValueRow.addElement(new SimpleTextBox(fontN,8,0,0, pc.getFmtTotalTax(), black,null,taxAlign,EntityTag.TTX), false);
        taxValueRow.setBorderColor(black);
        taxFCont.addElement(taxValueRow);

        annot.getTotal().setSubtotalPrice(pc.getFmtTotal());
        annot.getTotal().setTaxRate(pc.getFmtTotalTaxRate());
        annot.getTotal().setTaxPrice(pc.getFmtTotalTax());

        taxFCont.build(stream,writer);

        // Add Signature at bottom right. The signature image is below the tax table (VAL-7).
        float taxBottom = taxFCont.getBBox().getPosY() - taxFCont.getBBox().getHeight();
        if (proba.get("signature_bottom")) {
            String compSignatureName = company.getName();
            compSignatureName = compSignatureName.length() < 25? compSignatureName: "";
            PDImageXObject sigImg = HelperCommon.loadImage(document, "common/signature/" + company.getSignature().getFullPath());

            float maxSW = 100, maxSH = 60;
            float sigScale = Math.min(maxSW/sigImg.getWidth(), maxSH/sigImg.getHeight());
            float sigW = sigImg.getWidth() * sigScale;
            float sigH = sigImg.getHeight() * sigScale;

            float sigTX = tFX;
            float sigTY = Math.min(taxBottom - 60, taxBottom - 15 - sigH);
            SimpleTextBox sigTextBox = new SimpleTextBox(fontN, 8,sigTX,sigTY, List.of(new Part(company.getSignature().getLabel()+" "),
                    new Part(compSignatureName, EntityTag.SN)));
            sigTextBox.build(stream,writer);

            new HorizontalLineBox(
                    sigTX - 10, sigTY + 5,
                    sigTX + sigTextBox.getBBox().getWidth() + 5, sigTY + 5,
                    lineStrokeColor).build(stream,writer);

            // align signature to center of sigTextBox bbox
            float sigIX = sigTextBox.getBBox().getPosX() + sigTextBox.getBBox().getWidth()/2 - sigW/2;
            float sigIY = sigTY + sigH + 10;

            new ImageBox(sigImg, sigIX, sigIY, sigW, sigH, "signature").build(stream,writer);
        }

        // Add company stamp watermark, 40% prob
        if (proba.get("stamp_bottom")) {
            float alpha = HelperCommon.rand_uniform(0.6f, 0.8f, rnd);
            float resDim = 105 + rnd.nextInt(20);
            float xPosStamp, yPosStamp;
            // draw to lower right if signature in bottom
            if (proba.get("signature_bottom") && rnd.nextInt(3) < 2) {
                xPosStamp = 400 + rnd.nextInt(15);
                yPosStamp = 80 + rnd.nextInt(20);
            }
            else {  // draw to lower center
                xPosStamp = pageWidth/2 - (resDim/2) + rnd.nextInt(10) - 10;
                yPosStamp = 80 + rnd.nextInt(20);
            }

            StampBox stampBox = new StampBox(resDim,resDim,alpha,model,document,company,proba);
            // yPosStamp is the bottom of the stamp, and the box keeps its top
            stampBox.translate(xPosStamp, yPosStamp + stampBox.getBBox().getHeight());
            stampBox.build(stream,writer);
        }
        // if no signature and no stamp, then add a footer note at the place of the signature. On the left, the note can
        // meet the label to stick on the package (VAL-7).
        else if (!proba.get("signature_bottom")) {
            String noStampText = "*This document is computer generated and does not require a signature or \nthe Company's stamp in order to be considered valid";
            VerticalContainer noStampCont = new VerticalContainer(tFX, taxBottom - 20, pageWidth - rightPageMargin - tFX);
            noStampCont.addElement(new SimpleTextBox(fontN,7,0,0, noStampText));
            noStampCont.build(stream,writer);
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
            FootCompanyBox footCompanyBox = new FootCompanyBox(fontN,fontB,fontI,7,8, themeColor, pageWidth-leftPageMargin-rightPageMargin,model,annot,proba);
            float fW = footCompanyBox.getBBox().getWidth();
            footCompanyBox.alignElements(HAlign.CENTER, fW);
            footCompanyBox.translate(pageMiddleX-fW/2,55);
            footCompanyBox.build(stream,writer);
        }

        writer.writeEndElement();
    }
  }
