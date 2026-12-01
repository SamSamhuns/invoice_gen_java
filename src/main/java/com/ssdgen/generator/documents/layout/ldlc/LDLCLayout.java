package com.ssdgen.generator.documents.layout.ldlc;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.helper.HelperImage;

import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.PaymentInfo;
import com.ssdgen.generator.documents.data.model.InvoiceNumber;
import com.ssdgen.generator.documents.data.model.Client;
import com.ssdgen.generator.documents.data.model.Address;
import com.ssdgen.generator.documents.data.model.IDNumbers;
import com.ssdgen.generator.documents.data.model.Company;
import com.ssdgen.generator.documents.data.model.ProductContainer;

import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.head.BillingInfoBox;
import com.ssdgen.generator.documents.element.head.ShippingInfoBox;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.product.ProductTableBox;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.container.HorizontalContainer;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.payment.PaymentInfoBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.footer.StampBox;

import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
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
public class LDLCLayout implements InvoiceLayout {

    @Override
    public String name() {
        return "LDLC";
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
        Address address = company.getAddress();
        IDNumbers idNumbers = company.getIdNumbers();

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
        float leftPageMargin = 20;
        float rightPageMargin = 20;
        float bottomPageMargin = 5;
        float topPageMargin = 5;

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

        // Logo top
        maxLogoWidth = 150;
        maxLogoHeight = 80;
        logoScale = Math.min(maxLogoWidth/logoImg.getWidth(), maxLogoHeight/logoImg.getHeight());
        logoWidth = logoImg.getWidth() * logoScale;
        logoHeight = logoImg.getHeight() * logoScale;
        posLogoX = leftPageMargin;
        posLogoY = pageHeight-topPageMargin;
        new ImageBox(logoImg, posLogoX, posLogoY, logoWidth, logoHeight, "logo").build(stream,writer);

        // title top
        String docTitle = (rnd.nextBoolean() ? "Tax Invoice": "Invoice");
        SimpleTextBox docTitleBox = new SimpleTextBox(fontNB, 15, 0, 0, docTitle, EntityTag.TITLE);
        docTitleBox.translate(pageMiddleX-docTitleBox.getBBox().getWidth()/2, pageHeight-topPageMargin-30);
        annot.setTitle(docTitle);
        docTitleBox.build(stream,writer);

        // Vendor simplified address, below the logo and below the title. A long first line in a wide font goes under
        // the centred title, and a flat logo puts it at the height of the title (VAL-21).
        VerticalContainer infoCompanyCont = new VerticalContainer(leftPageMargin, Math.min(posLogoY-logoHeight-20,
                docTitleBox.getBBox().getPosY()-docTitleBox.getBBox().getHeight()-4), 400);

        HorizontalContainer infoCompany1 = new HorizontalContainer(0,0);
        List<Part> info1 = List.of(new Part(company.getName(), EntityTag.SN));
        annot.getVendor().setVendorName(VerifCharEncoding.shownText(company.getName(), fontN));
        if (proba.get("vendor_tax_number_top")) {
            info1 = List.of(new Part(company.getName(), EntityTag.SN), new Part(" , "+idNumbers.getVatLabel()+": "),
                    new Part(idNumbers.getVatValue(), EntityTag.SVAT));
            annot.getVendor().setVendorTrn(idNumbers.getVatValue());
        }
        infoCompany1.addElement(new SimpleTextBox(fontN,6,0,0, info1));

        HorizontalContainer infoCompany2 = new HorizontalContainer(0,0);
        infoCompany2.addElement(new SimpleTextBox(fontN,6,0,0, address.getLine1()+" , ",EntityTag.SA));
        infoCompany2.addElement(new SimpleTextBox(fontN,6,0,0, address.getZip() + " - " +address.getCity(),EntityTag.SA));
        annot.getVendor().setVendorAddr(VerifCharEncoding.shownText(address.getLine1()+" , "+address.getZip()+" - "+address.getCity(), fontN));
        annot.getVendor().setVendorPOBox(VerifCharEncoding.shownText(address.getZip(), fontN));

        HorizontalContainer infoCompany3 = new HorizontalContainer(0,0);
        infoCompany3.addElement(new SimpleTextBox(fontN,6,0,0, "Non-surcharged Customer Service number : "));
        infoCompany3.addElement(new SimpleTextBox(fontN,6,0,0, company.getContact().getPhoneValue(),EntityTag.SCN));

        // The website and the comma after it are in one text. Thus the comma is a part of the last word of the
        // website, as OCR reads it.
        HorizontalContainer infoCompany4 = new HorizontalContainer(0,0);
        infoCompany4.addElement(new SimpleTextBox(fontN,6,0,0, List.of(
                new Part("Find all of our contact details on our website. "),
                new Part(company.getWebsite(), EntityTag.SWEB), new Part(",  section \"Need help\""))));

        infoCompanyCont.addElement(infoCompany1);
        infoCompanyCont.addElement(infoCompany2);
        infoCompanyCont.addElement(new BorderBox(white,white,0,0,0,0,9));
        infoCompanyCont.addElement(infoCompany3);
        infoCompanyCont.addElement(new BorderBox(white,white,0,0,0,0,9));
        infoCompanyCont.addElement(infoCompany4);

        infoCompanyCont.build(stream,writer);

        // Barcode top
        float sizeBarcode = barcodeImg.getWidth() - 30;
        float ratioBarcode = barcodeImg.getWidth() / barcodeImg.getHeight();
        float posBarcodeX = pageWidth/2-sizeBarcode/2;
        float posBarcodeY = pageHeight-145-(sizeBarcode/ratioBarcode)/2;
        if (proba.get("barcode_top")) {
            new ImageBox(barcodeImg, posBarcodeX, posBarcodeY, sizeBarcode, (float)(barcodeImg.getHeight() / 1.5), "barcode:"+barcodeNum).build(stream,writer);
        }

        // top right invoice num+date reference info
        VerticalContainer vertLabelCont = new VerticalContainer(0,0,250);
        vertLabelCont.addElement(new SimpleTextBox(fontN,9,0, 0, ref.getLabelInvoice()));
        vertLabelCont.addElement(new BorderBox(white,white,0, 0,0, 0,5));
        vertLabelCont.addElement(new SimpleTextBox(fontN,9,0,0, model.getDate().getLabelInvoice()));
        vertLabelCont.addElement(new BorderBox(white,white,0, 0,0, 0,5));
        vertLabelCont.addElement(new SimpleTextBox(fontN,9,0,0, ref.getLabelClient()));
        vertLabelCont.addElement(new BorderBox(white,white,0, 0,0, 0,5));
        vertLabelCont.addElement(new SimpleTextBox(fontN,9,0,0, ref.getLabelOrder()));
        vertLabelCont.addElement(new BorderBox(white,white,0, 0,0, 0,5));
        vertLabelCont.addElement(new SimpleTextBox(fontN,9,0,0, model.getDate().getLabelOrder()));

        VerticalContainer vertValueCont = new VerticalContainer(0,0,250);
        vertValueCont.addElement(new SimpleTextBox(fontNB,9,0,0, ref.getValueInvoice(),EntityTag.IN));
        vertValueCont.addElement(new BorderBox(white,white,0, 0,0, 0,5));
        vertValueCont.addElement(new SimpleTextBox(fontNB,9,0,0, model.getDate().getValueInvoice(),EntityTag.IDATE));
        vertValueCont.addElement(new BorderBox(white,white,0, 0,0, 0,5));
        vertValueCont.addElement(new SimpleTextBox(fontNB,9,0,0, ref.getValueClient(),EntityTag.CNUM));
        vertValueCont.addElement(new BorderBox(white,white,0, 0,0, 0,5));
        vertValueCont.addElement(new SimpleTextBox(fontNB,9,0,0, ref.getValueOrder(),EntityTag.ONUM));
        vertValueCont.addElement(new BorderBox(white,white,0, 0,0, 0,5));
        vertValueCont.addElement(new SimpleTextBox(fontNB,9,0,0, model.getDate().getValueOrder(),EntityTag.ODATE));

        annot.getInvoice().setInvoiceDate(model.getDate().getValueInvoice());
        annot.getInvoice().setInvoiceId(ref.getValueInvoice());
        annot.getInvoice().setInvoiceOrderId(ref.getValueOrder());

        float refBoxH = Math.max(vertLabelCont.getBBox().getHeight(), vertValueCont.getBBox().getHeight()) + 10;
        float refPosX = docTitleBox.getBBox().getPosX() + docTitleBox.getBBox().getWidth() + 15;
        float refPosY = pageHeight - topPageMargin -5;
        // the values start 105 pt right of the labels, or after the longest label (VAL-7)
        float refValueX = refPosX + 5 + Math.max(105, vertLabelCont.getBBox().getWidth() + 5);
        float refBoxW = Math.max(vertLabelCont.getBBox().getWidth() + vertValueCont.getBBox().getWidth() + 55,
                refValueX - refPosX + vertValueCont.getBBox().getWidth() + 5);

        new BorderBox(lineStrokeColor,white,1, refPosX, refPosY-refBoxH, refBoxW, refBoxH).build(stream,writer);
        vertLabelCont.translate(refPosX+5, refPosY-5);
        vertValueCont.translate(refValueX, refPosY-5);
        vertLabelCont.build(stream,writer);
        vertValueCont.build(stream,writer);

        // check if billing and shipping addresses should be switched
        float leftX = leftPageMargin, rightX = posBarcodeX+sizeBarcode+5;
        if (proba.get("switch_bill_ship_addresses")) {
            float tmp = leftX; leftX=rightX; rightX=tmp;
        }
        float billX = leftX; float billY = infoCompanyCont.getBBox().getPosY() - infoCompanyCont.getBBox().getHeight() - 10;
        float shipX = rightX; float shipY = infoCompanyCont.getBBox().getPosY() - infoCompanyCont.getBBox().getHeight() - 10;

        // Billing Address, in its 170 pt border (VAL-7)
        BillingInfoBox billingInfoBox = new BillingInfoBox(fontN,fontNB,fontI,9,9,160,lineStrokeColor,model,annot,proba);
        billingInfoBox.translate(billX+5, billY-10);

        // Shipping Address, in its 170 pt border
        ShippingInfoBox shippingInfoBox = new ShippingInfoBox(fontN,fontNB,fontI,9,9,160,lineStrokeColor,model,annot,proba);
        shippingInfoBox.translate(shipX+5, shipY-10);

        float billH = billingInfoBox.getBBox().getHeight();
        float shipH = shippingInfoBox.getBBox().getHeight();
        float maxAddrH = Math.max(billH, shipH)+30;

        new BorderBox(lineStrokeColor, white, 1, shipX,shipY-maxAddrH+2, 170,maxAddrH).build(stream,writer);
        new BorderBox(lineStrokeColor, white, 1, billX,billY-maxAddrH+2, 170,maxAddrH).build(stream,writer);
        billingInfoBox.build(stream,writer);
        shippingInfoBox.build(stream,writer);

        //guaranteed line + number of pages
        float posGuaY = Math.min(posBarcodeY-(float)(barcodeImg.getHeight() / 1.5), billY-maxAddrH+2) - 10;
        String guaText = rnd.nextBoolean() ? "WARRANTY: The packaging and labels stuck on new parts should not be discarded.": "WARRANTY: Void after 1 year.";
        SimpleTextBox guaTextBox1 = new SimpleTextBox(fontB,7,0,0, guaText);
        SimpleTextBox guaTextBox2 = new SimpleTextBox(fontB,9,0,0, "page 1/"+document.getNumberOfPages());
        guaTextBox1.translate(leftPageMargin, posGuaY);
        guaTextBox2.translate(pageWidth-rightPageMargin-guaTextBox2.getBBox().getWidth(), posGuaY);
        guaTextBox1.build(stream,writer);
        guaTextBox2.build(stream,writer);

        // Product table
        float tableTopPosX = leftPageMargin;
        float tableTopPosY = posGuaY - 10;
        float tableWidth = pageWidth-rightPageMargin-leftPageMargin;
        ProductTableBox productTableBox = new ProductTableBox(
                12, fontN, fontB, fontI, 8, 8, 600, lineStrokeColor, tableTopPosX, tableTopPosY, tableWidth, model, annot, proba);
        productTableBox.build(stream,writer);

        // The totals and the payment boxes have their places from y = 260 down. A long table ends below y = 260, thus
        // they move down by the difference (VAL-25).
        float down = Math.max(0, 260 - (productTableBox.getBBox().getPosY() - productTableBox.getBBox().getHeight()));
        new HorizontalLineBox(leftPageMargin,260-down, pageWidth-rightPageMargin, 0, lineStrokeColor).build(stream,writer);

        // table footer left side tax info
        float[] configRowVAT = {60f, 90f};
        TableRowBox headerLineVAT = new TableRowBox(configRowVAT, 0, 0);
        headerLineVAT.addElement(new SimpleTextBox(fontB, 8, 2, 0, pc.getTaxRateTotalHead(), black, white), true);
        headerLineVAT.addElement(new SimpleTextBox(fontB, 8, 2, 0, pc.getTaxTotalHead(), black, white), true);
        TableRowBox valueLineVAT = new TableRowBox(configRowVAT, 0, 0);
        valueLineVAT.addElement(new SimpleTextBox(fontN, 8, 2, 0, pc.getFmtTotalTaxRate(), EntityTag.TXR), true);
        valueLineVAT.addElement(new SimpleTextBox(fontN, 8, 2, 0, pc.getFmtTotalTax(), EntityTag.TTX), true);

        annot.getTotal().setTaxRate(pc.getFmtTotalTaxRate());
        annot.getTotal().setTaxPrice(pc.getFmtTotalTax());

        VerticalContainer vertInvoiceVATCont = new VerticalContainer(leftPageMargin, 250-down, 600);

        vertInvoiceVATCont.addElement(new HorizontalLineBox(0,0, headerLineVAT.getBBox().getWidth(), 0, lineStrokeColor));
        vertInvoiceVATCont.addElement(new BorderBox(white,white, 0,0, 0, 0, 5));
        vertInvoiceVATCont.addElement(headerLineVAT);
        vertInvoiceVATCont.addElement(new BorderBox(white,white, 0,0, 0, 0, 5));
        vertInvoiceVATCont.addElement(new HorizontalLineBox(0,0, headerLineVAT.getBBox().getWidth(), 0, lineStrokeColor));
        vertInvoiceVATCont.addElement(new BorderBox(white,white, 0,0, 0, 0, 5));
        vertInvoiceVATCont.addElement(valueLineVAT);
        vertInvoiceVATCont.addElement(new BorderBox(white,white, 0,0, 0, 0, 5));
        vertInvoiceVATCont.addElement(new HorizontalLineBox(0,0, headerLineVAT.getBBox().getWidth(), 0, lineStrokeColor));

        vertInvoiceVATCont.build(stream,writer);

        new SimpleTextBox(fontB,9,leftPageMargin, 182-down, List.of(new Part(rnd.nextBoolean() ? "Our invoices are denominated in " : "Currency used: "),
                new Part(cur, EntityTag.CUR), new Part("."))).build(stream,writer);
        annot.getTotal().setCurrency(cur);
        new SimpleTextBox(fontB,9,leftPageMargin, 162-down, (rnd.nextBoolean() ? "No discount for early payment." : "Discounts not applicable")).build(stream,writer);

        // table footer right side totals. The frame goes down to 1.5 pt below y = posTotalY. The five lines of a font
        // with a tall font box (Palatino, 9 pt) end 1.6 pt below posTotalY, and their descenders end 0.7 pt above the
        // bottom side of the frame.
        float posTotalX = 340;
        float posTotalY = 175-down;
        new BorderBox(lineStrokeColor,white,1, posTotalX,posTotalY-1.5f, 235,76.5f).build(stream,writer);
        VerticalContainer vertTotal1 = new VerticalContainer(posTotalX+2, posTotalY+75-2, 250 );
        vertTotal1.addElement(new SimpleTextBox(fontB, 9, 0, 0, pc.getDiscountHead()));
        vertTotal1.addElement(new SimpleTextBox(fontB, 9, 0, 0, pc.getTotalHead()));
        vertTotal1.addElement(new SimpleTextBox(fontB, 9, 0, 0, pc.getTaxRateTotalHead()));
        vertTotal1.addElement(new SimpleTextBox(fontB, 9, 0, 0, pc.getWithTaxTotalHead()));
        vertTotal1.addElement(new SimpleTextBox(fontB, 9, 0, 0, rnd.nextBoolean() ? "Your payment": "Payment"));
        vertTotal1.build(stream,writer);

        VerticalContainer vertTotal2 = new VerticalContainer(posTotalX+150, posTotalY+75-2, 250 );
        vertTotal2.addElement(new SimpleTextBox(fontN, 9, 0, 0, pc.getFmtTotalDiscount(), EntityTag.TD));
        vertTotal2.addElement(new SimpleTextBox(fontN, 9, 0, 0, pc.getFmtTotal(), EntityTag.TWTX));
        vertTotal2.addElement(new SimpleTextBox(fontN, 9, 0, 0, pc.getFmtTotalTaxRate(), EntityTag.TXR));
        vertTotal2.addElement(new SimpleTextBox(fontN, 9, 0, 0, pc.getFmtTotalWithTax(), EntityTag.TA));
        vertTotal2.addElement(new SimpleTextBox(fontN, 9, 0, 0, pc.getFmtTotalWithTax(), EntityTag.TA));

        annot.getTotal().setSubtotalPrice(pc.getFmtTotal());
        annot.getTotal().setDiscountPrice(pc.getFmtTotalDiscount());
        vertTotal2.build(stream,writer);

        // bottom right payment info
        new BorderBox(lineStrokeColor,white,1, posTotalX,posTotalY-35, 235,32).build(stream,writer);
        VerticalContainer verticalNet = new VerticalContainer(posTotalX+3, posTotalY-5, 250 );
        verticalNet.addElement(new SimpleTextBox(fontB, 9, 0, 0, pc.getWithTaxAndDiscountTotalHead()));
        verticalNet.addElement(new SimpleTextBox(fontB, 9, 0, 0, model.getDate().getLabelPaymentDue()));
        verticalNet.build(stream,writer);

        VerticalContainer verticalNet2 = new VerticalContainer(posTotalX+150, posTotalY-5, 250 );
        verticalNet2.addElement(new SimpleTextBox(fontB, 9, 0, 0, pc.getFmtTotalWithTaxAndDiscount()+"", EntityTag.TA));
        verticalNet2.addElement(new SimpleTextBox(fontN, 9, 0, 0, model.getDate().getValuePaymentDue(),EntityTag.DDATE));

        annot.getTotal().setTotalPrice(pc.getFmtTotalWithTaxAndDiscount());
        annot.getInvoice().setInvoiceDueDate(model.getDate().getValuePaymentDue());
        verticalNet2.build(stream,writer);

        // bottom left payment address
        float pAW = 300, pAX = leftPageMargin, pAY = 140-down;
        proba.put("addresses_bordered", true);
        PaymentInfoBox paymentBox = new PaymentInfoBox(fontN,fontB,fontI,8,9,pAW,lineStrokeColor,model,annot,proba);
        paymentBox.translate(pAX, pAY);
        paymentBox.build(stream,writer);

        // Add Signature at bottom
        if (proba.get("signature_bottom")) {
            String sigName = company.getName().length() < 25 ? company.getName() : "";
            SimpleTextBox sigTextBox = new SimpleTextBox(fontN,8,0,0,List.of(new Part(company.getSignature().getLabel()+" "),
                    new Part(sigName, EntityTag.SN)));

            float sigTX;
            float sigTY = 50;
            if (proba.get("signature_bottom_left")) {  // bottom left
                sigTX = leftPageMargin + 25;
            } else {                                     // bottom right
                sigTX = pageWidth - sigTextBox.getBBox().getWidth() - 50;
            }
            sigTextBox.translate(sigTX, sigTY);
            sigTextBox.build(stream,writer);

            new HorizontalLineBox(
                    sigTX - 10, sigTY + 5,
                    sigTX + sigTextBox.getBBox().getWidth() + 5, sigTY + 5,
                    lineStrokeColor).build(stream,writer);

            PDImageXObject sigImg = HelperCommon.loadImage(document, "common/signature/" + company.getSignature().getFullPath());

            float maxSW = 110, maxSH = 65;
            float sigScale = Math.min(maxSW/sigImg.getWidth(), maxSH/sigImg.getHeight());
            float sigW = sigImg.getWidth() * sigScale;
            float sigH = sigImg.getHeight() * sigScale;
            // align signature to center of sigTextBox bbox
            float sigIX = sigTextBox.getBBox().getPosX() + sigTextBox.getBBox().getWidth()/2 - sigW/2;
            float sigIY = sigTY + sigH + 10;

            new ImageBox(sigImg, sigIX, sigIY, sigW, sigH, "signature").build(stream,writer);
        }

        // Barcode bottom. The note ends left of it (VAL-7).
        float noteWidth = pageWidth - leftPageMargin - rightPageMargin;
        if (proba.get("barcode_bottom") && !proba.get("barcode_top") && !proba.get("signature_bottom") && !proba.get("stamp_bottom")) {
            float bW = barcodeImg.getWidth() - 50, bH = barcodeImg.getHeight() - 80;
            ImageBox botBarcode = new ImageBox(barcodeImg,0,0, bW,bH, "barcode:"+barcodeNum);
            botBarcode.translate(pageWidth-bW-rightPageMargin, bH+bottomPageMargin);
            botBarcode.build(stream,writer);
            noteWidth = botBarcode.getBBox().getPosX() - 10 - leftPageMargin;
        }

        // Add company stamp watermark
        if (proba.get("stamp_bottom")) {
            float alpha = HelperCommon.rand_uniform(0.6f, 0.8f, rnd);
            float resDim = 105 + rnd.nextInt(20);
            float xPosStamp, yPosStamp;
            // draw to lower right if signature in bottom or lower left if signature in bottom left
            if (proba.get("signature_bottom") && rnd.nextInt(3) < 2) {
                xPosStamp = ((proba.get("signature_bottom_left")) ? leftPageMargin + 5 : 405) + rnd.nextInt(10);
                yPosStamp = 50 + rnd.nextInt(5);
            }
            else {  // draw to lower center
                xPosStamp = pageWidth/2 - (resDim/2) + rnd.nextInt(5) - 5;
                yPosStamp = 50 + rnd.nextInt(5);
            }
            StampBox stampBox = new StampBox(resDim,resDim,alpha,model,document,company,proba);
            // yPosStamp is the bottom of the stamp, and the box keeps its top
            stampBox.translate(xPosStamp, yPosStamp + stampBox.getBBox().getHeight());
            stampBox.build(stream,writer);
        }
        // if no signature and no stamp, then add a footer note, 3 pt or more below the payment box (its border is 1.75 pt
        // outside the box). A tall payment box goes down to the note, thus the page then has no note (VAL-24).
        else if (!proba.get("signature_bottom")
                && 45 <= paymentBox.getBBox().getPosY() - paymentBox.getBBox().getHeight() - 3) {
            String noStampMsg = "*This document is computer generated and does not require a signature or \nthe Company's stamp in order to be considered valid";
            SimpleTextBox noteBox = new SimpleTextBox(fontN, 7, leftPageMargin, 45, noStampMsg);
            if (noteBox.getBBox().getWidth() > noteWidth) {
                noteBox.setWidth(noteWidth);
            }
            noteBox.build(stream,writer);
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
