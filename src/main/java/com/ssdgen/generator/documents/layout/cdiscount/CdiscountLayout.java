package com.ssdgen.generator.documents.layout.cdiscount;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.helper.HelperImage;
import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.data.model.Client;
import com.ssdgen.generator.documents.data.model.Company;
import com.ssdgen.generator.documents.data.model.Product;
import com.ssdgen.generator.documents.data.model.ProductContainer;
import com.ssdgen.generator.documents.data.model.PaymentInfo;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;

import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import com.ssdgen.generator.documents.element.head.VendorInfoBox;
import com.ssdgen.generator.documents.element.head.BillingInfoBox;
import com.ssdgen.generator.documents.element.head.ShippingInfoBox;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.container.HorizontalContainer;
import com.ssdgen.generator.documents.element.line.HorizontalLineBox;
import com.ssdgen.generator.documents.element.payment.PaymentInfoBox;
import com.ssdgen.generator.documents.element.product.ProductTableBox;
import com.ssdgen.generator.documents.element.border.BorderBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.footer.StampBox;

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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ArrayList;
import java.util.stream.Collectors;


@ApplicationScoped
public class CdiscountLayout implements InvoiceLayout {

    @Override
    public String name() {
        return "Cdiscount";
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

        // Set fontFaces
        HelperCommon.PDCustomFonts fontSet = HelperCommon.getRandomPDFontFamily(document, rnd);
        PDFont fontN = fontSet.getFontNormal();
        PDFont fontB = fontSet.getFontBold();
        PDFont fontI = fontSet.getFontItalic();
        PDFont fontNB = (rnd.nextBoolean()) ? fontN: fontB;

        // get gen config probability map loading from config json file, int value out of 100, 60 -> 60% proba
        Map<String, Boolean> proba = HelperCommon.getMatchedConfigMap(model.getConfigMaps(), this.name(), rnd);

        // Page coords
        float pageWidth = page.getMediaBox().getWidth();
        float pageHeight = page.getMediaBox().getHeight();
        float pageMiddleX = pageWidth/2;
        float leftPageMargin = 34;
        float rightPageMargin = 34;
        float topPageMargin = 34;
        float bottomPageMargin = 34;

        // colors
        Color white = Color.WHITE;
        Color black = Color.BLACK;
        Color lgray = Color.LIGHT_GRAY;
        Color gray = new Color(239,239,239);
        Color grayish = HelperCommon.getRandomGrayishColor(rnd);
        List<Integer> themeRGB = company.getLogo().getThemeRGB();
        themeRGB = themeRGB.stream().map(v -> Math.max((int)(v*0.9f), 0)).collect(Collectors.toList()); // darken colors
        Color themeColor = new Color(themeRGB.get(0), themeRGB.get(1), themeRGB.get(2));
        Color lineStrokeColor = proba.get("line_stroke_black") ? black: themeColor;

        // load logo img
        PDImageXObject logoImg = HelperCommon.loadImage(document, "common/logo/" + company.getLogo().getFullPath());

        ///////////////////////////////////      Build Page components now      ////////////////////////////////////

        // draw top logo
        float maxLogoWidth = 200;
        float maxLogoHeight = 60;
        float logoScale = Math.min(maxLogoWidth/logoImg.getWidth(), maxLogoHeight/logoImg.getHeight());
        float logoWidth = logoImg.getWidth() * logoScale;
        float logoHeight = logoImg.getHeight() * logoScale;
        float posLogoX = leftPageMargin;
        float posLogoY = pageHeight-3;
        new ImageBox(logoImg, posLogoX, posLogoY, logoWidth, logoHeight, "logo").build(stream,writer);

        // top left info
        // vendor address
        VendorInfoBox vendorInfoBox = new VendorInfoBox(fontN,fontB,fontI,8,9,250,lineStrokeColor,model,annot,proba);
        vendorInfoBox.translate(leftPageMargin+2, posLogoY-logoHeight-4);
        vendorInfoBox.build(stream,writer);

        // top right hdr info
        float hdrWidth = 252;
        float hdrHeight = 14;
        float posHdrX = pageWidth-rightPageMargin-hdrWidth;
        float posHdrY = pageHeight-topPageMargin-hdrHeight;

        String docTitle = (rnd.nextBoolean() ? "Tax Invoice": "Invoice");
        SimpleTextBox docTitleBox = new SimpleTextBox(fontB,15,0,0, docTitle, EntityTag.TITLE);
        docTitleBox.translate(posHdrX+hdrWidth/2-docTitleBox.getBBox().getWidth()/2, posHdrY+32);
        docTitleBox.build(stream,writer);
        // tax invoice number
        HorizontalContainer containerInvNum = new HorizontalContainer(0,0);
        containerInvNum.addElement(new SimpleTextBox(fontNB,9,0,0, model.getReference().getLabelInvoice()+" "));
        containerInvNum.addElement(new SimpleTextBox(fontB,9,0,0, model.getReference().getValueInvoice(), EntityTag.IN));
        containerInvNum.translate(posHdrX + hdrWidth/2 - containerInvNum.getBBox().getWidth()/2, posHdrY+10);
        // tax invoice date
        HorizontalContainer containerDate = new HorizontalContainer(0,0);
        containerDate.addElement(new SimpleTextBox(fontNB,9,0,0, "From "));
        containerDate.addElement(new SimpleTextBox(fontB,9,0,0, model.getDate().getValueInvoice(), EntityTag.IDATE));
        containerDate.translate(posHdrX + hdrWidth/2 - containerDate.getBBox().getWidth()/2, posHdrY-4);

        new BorderBox(gray,gray, 1, posHdrX, posHdrY-3, hdrWidth, hdrHeight).build(stream,writer);
        new BorderBox(gray,gray, 1, posHdrX, posHdrY-hdrHeight-5, hdrWidth, hdrHeight).build(stream,writer);

        annot.setTitle(docTitle);
        annot.getInvoice().setInvoiceId(model.getReference().getValueInvoice());
        annot.getInvoice().setInvoiceDate(model.getDate().getValueInvoice());
        containerInvNum.build(stream,writer);
        containerDate.build(stream,writer);

        // Payment Info and Address top right. The layout draws a payment box at the bottom after the body.
        proba.put("vendor_tax_number_top", proba.get("vendor_address_tax_number"));
        // The top of the address boxes. They start below the vendor box at the top left (VAL-20) and below the payment
        // box at the top right (VAL-15). 8 pt: the address borders start 2 pt above the boxes, thus they are 6 pt
        // below the box above them.
        float addrTop = Math.min(pageHeight-158,
                vendorInfoBox.getBBox().getPosY() - vendorInfoBox.getBBox().getHeight() - 8);
        if (proba.get("payment_address_top")) {
            float pAX = posHdrX;
            float pAY = containerDate.getBBox().getPosY() - containerDate.getBBox().getHeight() - 5;
            float pAW = Math.min(400, pageWidth - rightPageMargin - pAX); // the box ends in the page (VAL-10)

            PaymentInfoBox paymentBox = new PaymentInfoBox(fontN,fontB,fontI,7,9,pAW,lineStrokeColor,model,annot,proba);
            paymentBox.translate(pAX, pAY);
            paymentBox.build(stream,writer);
            addrTop = Math.min(addrTop, pAY - paymentBox.getBBox().getHeight() - 8);
        }

        // border box around invoice body, 6 pt above the address boxes and below the boxes at the top. The white fill
        // of the box hides the text that is under it (VAL-20).
        new BorderBox(themeColor,white,1,leftPageMargin,bottomPageMargin,pageWidth-rightPageMargin-leftPageMargin,
                Math.min(655, addrTop+6-bottomPageMargin)).build(stream,writer);

        // check if billing and shipping addresses should be switched
        float addrShift = rnd.nextInt(10);
        float leftAddrX = leftPageMargin+30;
        float rightAddrX = leftPageMargin+290;
        if (proba.get("switch_bill_ship_addresses")) {
            float tmp = leftAddrX; leftAddrX=rightAddrX; rightAddrX=tmp;
        }
        float billX = leftAddrX+addrShift; float billY = addrTop;
        float shipX = rightAddrX+addrShift; float shipY = billY;

        // save orig bordered mode and reset later
        Boolean origBorderMode = proba.get("addresses_bordered");
        proba.put("addresses_bordered", false);
        // Billing address
        BillingInfoBox billingInfoBox = new BillingInfoBox(fontN,fontNB,fontI,7,8,250,themeColor,model,annot,proba);
        billingInfoBox.translate(billX, billY);

        // Shipping Address
        ShippingInfoBox shippingInfoBox = new ShippingInfoBox(fontN,fontNB,fontI,7,8,250,themeColor,model,annot,proba);
        shippingInfoBox.translate(shipX, shipY);

        // draw borders around bill+ship addresses & then build addresses. The borders have the height of the taller
        // address box (VAL-7). A client without a shipping name has no shipping address, thus the layout draws no
        // shipping box (VAL-14).
        boolean shipping = !client.getShippingName().isEmpty();
        float bAY = billY;
        float bAH = Math.max(billingInfoBox.getBBox().getHeight(), shipping ? shippingInfoBox.getBBox().getHeight() : 0);
        float leftBorderX = leftPageMargin+27;
        float rightBorderX = leftPageMargin+27+245;
        // The bottom side of a border, 1 pt high, is 0.5 pt below the taller address box.
        new BorderBox(themeColor,white,1, billX < shipX ? leftBorderX : rightBorderX, bAY-bAH-1.5f, 227,bAH+3.5f)
                .build(stream,writer);
        if (shipping) {
            new BorderBox(themeColor,white,1, billX < shipX ? rightBorderX : leftBorderX, bAY-bAH-1.5f, 227,bAH+3.5f)
                    .build(stream,writer);
        }
        billingInfoBox.build(stream,writer);
        if (shipping) {
            shippingInfoBox.build(stream,writer);
        }
        proba.put("addresses_bordered", origBorderMode);  // reset to origBorderMode

        // client mail & payment info under billing addr, below the taller address box (VAL-7)
        float box1PosX = billX;
        float box1PosY = bAY - bAH - 6;
        float box1W = 85;
        float box1H = 11;
        Color box1Color = grayish;

        // labels info 1
        List<BorderBox> boxes1 = new ArrayList<BorderBox>();
        VerticalContainer labelInfo1 = new VerticalContainer(box1PosX, box1PosY, 250);
        labelInfo1.addElement(new SimpleTextBox(fontN,8,0,0,(rnd.nextBoolean()?"E":"E-")+"mail address"));
        boxes1.add(new BorderBox(box1Color,box1Color,1,labelInfo1.getBBox().getPosX(),labelInfo1.getBBox().getPosY()-labelInfo1.getBBox().getHeight()-1,box1W,box1H));
        labelInfo1.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        labelInfo1.addElement(new SimpleTextBox(fontN,8,0,0,model.getReference().getLabelOrder()));
        boxes1.add(new BorderBox(box1Color,box1Color,1,labelInfo1.getBBox().getPosX(),labelInfo1.getBBox().getPosY()-labelInfo1.getBBox().getHeight()-1,box1W,box1H));
        labelInfo1.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        labelInfo1.addElement(new SimpleTextBox(fontN,8,0,0,model.getPaymentInfo().getLabelPaymentType()+""));
        boxes1.add(new BorderBox(box1Color,box1Color,1,labelInfo1.getBBox().getPosX(),labelInfo1.getBBox().getPosY()-labelInfo1.getBBox().getHeight()-1,box1W,box1H));
        labelInfo1.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        labelInfo1.addElement(new SimpleTextBox(fontN,8,0,0,model.getPaymentInfo().getLabelPaymentTerm()+""));
        boxes1.add(new BorderBox(box1Color,box1Color,1,labelInfo1.getBBox().getPosX(),labelInfo1.getBBox().getPosY()-labelInfo1.getBBox().getHeight()-1,box1W,box1H));
        labelInfo1.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        labelInfo1.addElement(new SimpleTextBox(fontN,8,0,0,model.getPaymentInfo().getLabelAccountCurrency()+""));
        boxes1.add(new BorderBox(box1Color,box1Color,1,labelInfo1.getBBox().getPosX(),labelInfo1.getBBox().getPosY()-labelInfo1.getBBox().getHeight()-1,box1W,box1H));

        for (BorderBox box : boxes1) box.build(stream,writer);
        labelInfo1.build(stream,writer);

        // values info 1
        VerticalContainer valueInfo1 = new VerticalContainer(box1PosX+box1W+3,box1PosY,250);
        valueInfo1.addElement(new SimpleTextBox(fontN,8,0,0,
                client.getBillingName().split("\\s+")[0].toLowerCase(Locale.ROOT)+"@gmail.com"));
        valueInfo1.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        valueInfo1.addElement(new SimpleTextBox(fontN,8,0,0,model.getReference().getValueOrder(),EntityTag.ONUM));
        valueInfo1.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        valueInfo1.addElement(new SimpleTextBox(fontN,8,0,0,model.getPaymentInfo().getValuePaymentType(),EntityTag.PMODE));
        valueInfo1.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        valueInfo1.addElement(new SimpleTextBox(fontN,8,0,0,model.getPaymentInfo().getValuePaymentTerm(),EntityTag.PTERM));
        valueInfo1.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        valueInfo1.addElement(new SimpleTextBox(fontN,8,0,0,model.getPaymentInfo().getValueAccountCurrency(),EntityTag.CUR));

        annot.getInvoice().setInvoiceOrderId(model.getReference().getValueOrder());
        annot.getInvoice().setPaymentTerm(model.getPaymentInfo().getValuePaymentTerm());
        annot.getTotal().setCurrency(cur);
        valueInfo1.build(stream,writer);

        // client ID & shipping info under shipping addr
        float box2PosX = shipX;
        float box2PosY = box1PosY;
        float box2W = 85;
        float box2H = 11;
        Color box2Color = grayish;

        // labels info 2
        List<BorderBox> boxes2 = new ArrayList<BorderBox>();
        VerticalContainer labelInfo2 = new VerticalContainer(box2PosX, box2PosY, 250);
        labelInfo2.addElement(new SimpleTextBox(fontN,8,0,0,model.getReference().getLabelClient()));
        boxes2.add(new BorderBox(box2Color,box2Color,1,labelInfo2.getBBox().getPosX(),labelInfo2.getBBox().getPosY()-labelInfo2.getBBox().getHeight()-1,box2W,box2H));
        labelInfo2.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        labelInfo2.addElement(new SimpleTextBox(fontN,8,0,0,model.getDate().getLabelOrder()));
        boxes2.add(new BorderBox(box2Color,box2Color,1,labelInfo2.getBBox().getPosX(),labelInfo2.getBBox().getPosY()-labelInfo2.getBBox().getHeight()-1,box2W,box2H));
        labelInfo2.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        labelInfo2.addElement(new SimpleTextBox(fontN,8,0,0,model.getDate().getLabelShipping()));
        boxes2.add(new BorderBox(box2Color,box2Color,1,labelInfo2.getBBox().getPosX(),labelInfo2.getBBox().getPosY()-labelInfo2.getBBox().getHeight()-1,box2W,box2H));
        labelInfo2.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        labelInfo2.addElement(new SimpleTextBox(fontN,8,0,0,model.getDate().getLabelInvoice()));
        boxes2.add(new BorderBox(box2Color,box2Color,1,labelInfo2.getBBox().getPosX(),labelInfo2.getBBox().getPosY()-labelInfo2.getBBox().getHeight()-1,box2W,box2H));
        labelInfo2.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        labelInfo2.addElement(new SimpleTextBox(fontN,8,0,0,model.getDate().getValueInvoice(),EntityTag.IDATE));

        annot.getInvoice().setInvoiceDate(model.getDate().getValueInvoice());
        for (BorderBox box : boxes2) box.build(stream,writer);
        labelInfo2.build(stream,writer);

        // values info 2
        VerticalContainer valueInfo2 = new VerticalContainer(box2PosX+box2W+3,box2PosY,250);
        valueInfo2.addElement(new SimpleTextBox(fontN,8,0,0,model.getReference().getValueClient(),EntityTag.CNUM));
        valueInfo2.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        valueInfo2.addElement(new SimpleTextBox(fontN,8,0,0,model.getDate().getValueOrder(),EntityTag.ODATE));
        valueInfo2.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        valueInfo2.addElement(new SimpleTextBox(fontN,8,0,0,model.getDate().getValueShipping(),EntityTag.SHDATE));
        valueInfo2.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        valueInfo2.addElement(new SimpleTextBox(fontN,8,0,0,model.getDate().getLabelPaymentDue()));
        new BorderBox(box2Color,box2Color,1,valueInfo2.getBBox().getPosX(),valueInfo2.getBBox().getPosY()-valueInfo2.getBBox().getHeight()-1,box2W,box2H).build(stream,writer);
        valueInfo2.addElement(new BorderBox(white,white,0,0,0,0,2.5f));
        valueInfo2.addElement(new SimpleTextBox(fontN,8,0,0,model.getDate().getValuePaymentDue(),EntityTag.DDATE));

        annot.getInvoice().setInvoiceDueDate(model.getDate().getValuePaymentDue());
        valueInfo2.build(stream,writer);

        ////////////////////////////////////      Building Table      ////////////////////////////////////
        // check if cur should be included in table amt items
        String amtSuffix = "";
        if (proba.get("currency_in_table_items")) {
            amtSuffix = " "+cur;
            annot.getTotal().setCurrency(cur);
        }

        float tableTopPosX = leftPageMargin+2;
        float tableTopPosY = labelInfo1.getBBox().getPosY() - labelInfo1.getBBox().getHeight() - 30;
        float tableWidth = pageWidth - leftPageMargin - rightPageMargin - 5;
        int maxHdrNum = 14;
        ProductTableBox productTableBox = new ProductTableBox(
                maxHdrNum, fontN, fontB, fontI, 8, 8, 600, lineStrokeColor, tableTopPosX, tableTopPosY, tableWidth, model, annot, proba);
        productTableBox.build(stream,writer);

        // tabel footer returns information
        float posMsgX = leftPageMargin+2;
        float posMsgY = productTableBox.getBBox().getPosY()-productTableBox.getBBox().getHeight()-10;

        VerticalContainer tableFooterMsg = new VerticalContainer(posMsgX, posMsgY, 300);
        tableFooterMsg.addElement(new SimpleTextBox(fontN,10,0,0,"To return an item, go to the customer service section to obtain a return agreement."));
        tableFooterMsg.addElement(new SimpleTextBox(fontN,8,0,0,"* Order preparation costs include shipping costs"));
        tableFooterMsg.build(stream,writer);

        // label totals container sub-table. Below each row is a bar of 1 pt. The top of the bar is 0.5 pt below the
        // text of the row, thus the bottom of the bar is barBelow below the row. The bottom side of the frame is at the
        // bar of the last row. The left side of the frame ends at x = labelTCPosX, and the labels start 0.5 pt right of
        // it.
        int labelTCPosX = 370;
        int labelTCWidth = 110;
        float barBelow = 1.5f;
        List<BorderBox> labelTCBorders = new ArrayList<BorderBox>();
        VerticalContainer labelTC = new VerticalContainer(labelTCPosX+0.5f,posMsgY-2,250);

        labelTC.addElement(new SimpleTextBox(fontNB,8,0,0,
                pc.getWithTaxAndDiscountTotalHead().toUpperCase(Locale.ROOT)));
        labelTCBorders.add(new BorderBox(lgray,lgray,1,labelTCPosX-1,labelTC.getBBox().getPosY()-labelTC.getBBox().getHeight()-barBelow,labelTCWidth,1));
        labelTC.addElement(new BorderBox(gray,gray,0,5,0,0,4));
        labelTC.addElement(new SimpleTextBox(fontN,8,0,0,"Credit/Gift Card"));
        labelTCBorders.add(new BorderBox(lgray,lgray,1,labelTCPosX-1,labelTC.getBBox().getPosY()-labelTC.getBBox().getHeight()-barBelow,labelTCWidth,1));
        labelTC.addElement(new BorderBox(gray,gray,0,0,0,0,4));
        labelTC.addElement(new SimpleTextBox(fontN,8,0,0,"Delivery Cost"));
        labelTCBorders.add(new BorderBox(lgray,lgray,1,labelTCPosX-1,labelTC.getBBox().getPosY()-labelTC.getBBox().getHeight()-barBelow,labelTCWidth,1));
        labelTC.addElement(new BorderBox(gray,gray,0,0,0,0,4));
        labelTC.addElement(new SimpleTextBox(fontN,8,0,0,"Preparation Fees* "));
        labelTCBorders.add(new BorderBox(lgray,lgray,1,labelTCPosX-1,labelTC.getBBox().getPosY()-labelTC.getBBox().getHeight()-barBelow,labelTCWidth,1));
        labelTC.addElement(new BorderBox(gray,gray,0,0,0,0,4));
        labelTC.addElement(new SimpleTextBox(fontN,8,0,0,pc.getWithTaxTotalHead()));
        labelTCBorders.add(new BorderBox(lgray,lgray,1,labelTCPosX-1,labelTC.getBBox().getPosY()-labelTC.getBBox().getHeight()-barBelow,labelTCWidth,1));
        labelTC.addElement(new BorderBox(gray,gray,0,0,0,0,4));
        labelTC.addElement(new SimpleTextBox(fontN,8,0,0,pc.getTaxTotalHead().toUpperCase(Locale.ROOT)));
        labelTCBorders.add(new BorderBox(lgray,lgray,1,labelTCPosX-1,labelTC.getBBox().getPosY()-labelTC.getBBox().getHeight()-barBelow,labelTCWidth,1));
        labelTC.addElement(new BorderBox(gray,gray,0,0,0,0,4));
        labelTC.addElement(new SimpleTextBox(fontN,8,0,0,pc.getTotalHead().toUpperCase(Locale.ROOT)));
        labelTCBorders.add(new BorderBox(lgray,lgray,1,labelTCPosX-1,labelTC.getBBox().getPosY()-labelTC.getBBox().getHeight()-barBelow,labelTCWidth,1));

        new BorderBox(lgray,gray,1,labelTCPosX-1,posMsgY-labelTC.getBBox().getHeight()-2-barBelow,labelTCWidth,labelTC.getBBox().getHeight()+1+barBelow).build(stream,writer);
        for (BorderBox labelBox: labelTCBorders) labelBox.build(stream,writer);
        labelTC.build(stream,writer);

        // value totals container sub-table. Its bars and its frame are as for the labels. The font boxes of the bold
        // font and of the normal font can have different heights. Thus the first value has the font of the first label
        // (bold or normal), and the other values are normal as the other labels. Each value row then has the top and
        // the bottom of its label row, and the bars and the frames of the two columns align.
        int valueTCPosX = 480;
        int valueTCWidth = 82;
        List<BorderBox> valueTCBorders = new ArrayList<BorderBox>();
        VerticalContainer valueTC = new VerticalContainer(valueTCPosX,posMsgY-2,250);

        valueTC.addElement(new SimpleTextBox(fontNB,8,0,0,Part.withCurrency(pc.getFmtTotalWithTaxAndDiscount(),EntityTag.TA,amtSuffix)));
        valueTCBorders.add(new BorderBox(lgray,lgray,1,valueTCPosX-3,valueTC.getBBox().getPosY()-valueTC.getBBox().getHeight()-barBelow,valueTCWidth,1));
        valueTC.addElement(new BorderBox(white,white,0,0,0,0,4));
        valueTC.addElement(new SimpleTextBox(fontN,8,0,0,"0.00"));
        valueTCBorders.add(new BorderBox(lgray,lgray,1,valueTCPosX-3,valueTC.getBBox().getPosY()-valueTC.getBBox().getHeight()-barBelow,valueTCWidth,1));
        valueTC.addElement(new BorderBox(white,white,0,0,0,0,4));
        valueTC.addElement(new SimpleTextBox(fontN,8,0,0,"--"));
        valueTCBorders.add(new BorderBox(lgray,lgray,1,valueTCPosX-3,valueTC.getBBox().getPosY()-valueTC.getBBox().getHeight()-barBelow,valueTCWidth,1));
        valueTC.addElement(new BorderBox(white,white,0,0,0, 0,4));
        valueTC.addElement(new SimpleTextBox(fontN,8,0,0,"0.00"));
        valueTCBorders.add(new BorderBox(lgray,lgray,1,valueTCPosX-3,valueTC.getBBox().getPosY()-valueTC.getBBox().getHeight()-barBelow,valueTCWidth,1));
        valueTC.addElement(new BorderBox(white,white,0,0,0,0,4));
        valueTC.addElement(new SimpleTextBox(fontN,8,0,0,Part.withCurrency(pc.getFmtTotalWithTax(),EntityTag.TA,amtSuffix)));
        valueTCBorders.add(new BorderBox(lgray,lgray,1,valueTCPosX-3,valueTC.getBBox().getPosY()-valueTC.getBBox().getHeight()-barBelow,valueTCWidth,1));
        valueTC.addElement(new BorderBox(white,white,0,0,0,0,4));
        valueTC.addElement(new SimpleTextBox(fontN,8,0,0,Part.withCurrency(pc.getFmtTotalTax(),EntityTag.TTX,amtSuffix)));
        valueTCBorders.add(new BorderBox(lgray,lgray,1,valueTCPosX-3,valueTC.getBBox().getPosY()-valueTC.getBBox().getHeight()-barBelow,valueTCWidth,1));
        valueTC.addElement(new BorderBox(white,white,0,0,0,0,4));
        valueTC.addElement(new SimpleTextBox(fontN,8,0,0,Part.withCurrency(pc.getFmtTotal(),EntityTag.TWTX,amtSuffix)));
        valueTCBorders.add(new BorderBox(lgray,lgray,1,valueTCPosX-3,valueTC.getBBox().getPosY()-valueTC.getBBox().getHeight()-barBelow,valueTCWidth,1));

        new BorderBox(lgray,white,1,valueTCPosX-3,posMsgY-valueTC.getBBox().getHeight()-2-barBelow,valueTCWidth,valueTC.getBBox().getHeight()+1+barBelow).build(stream,writer);
        for (BorderBox valueBox: valueTCBorders) valueBox.build(stream,writer);
        valueTC.build(stream,writer);

        // The amounts are numbers. The currency is total.currency (ANN-3).
        annot.getTotal().setSubtotalPrice(pc.getFmtTotal());
        annot.getTotal().setTaxPrice(pc.getFmtTotalTax());
        annot.getTotal().setTotalPrice(pc.getFmtTotalWithTaxAndDiscount());
        ////////////////////////////////////      Finished Table      ////////////////////////////////////

        float posTableFooterY = valueTC.getBBox().getPosY() - valueTC.getBBox().getHeight() - 3;
        SimpleTextBox discInfoBox = new SimpleTextBox(fontI,9,0,0,"No discount will be applied in case of early payment");
        discInfoBox.translate(pageMiddleX - discInfoBox.getBBox().getWidth()/2, posTableFooterY);
        discInfoBox.build(stream,writer);
        float bodyBottom = posTableFooterY - discInfoBox.getBBox().getHeight();

        // The blocks at the bottom of the frame: the signature with its image (up to y = bottomPageMargin + 113), the
        // payment box (up to y = bottomPageMargin + 124) and the note (up to y = 60). The eco-participation table shows
        // the rows that end above these blocks, and a block that the body reaches is not drawn (VAL-7).
        boolean paymentBottom = !proba.get("payment_address_top") && proba.get("payment_address_bottom")
                && pc.getProducts().size() < 6;
        boolean note = !proba.get("signature_bottom") && !proba.get("stamp_bottom");
        float blocksTop = note ? 60 : bottomPageMargin;
        if (paymentBottom) {
            blocksTop = bottomPageMargin + 124;
        } else if (proba.get("signature_bottom")) {
            blocksTop = bottomPageMargin + 113;
        }
        // The table ends 47 pt below posTableFooterY, and 13 pt lower for each row
        int sizeTab1 = Math.min(Math.max(pc.getProducts().size()-2, 1),
                (int) ((posTableFooterY - 50 - blocksTop) / 13));
        if (sizeTab1 > 0) {
            new BorderBox(lgray,white,1,124,posTableFooterY-34,351,14).build(stream,writer);
            new BorderBox(lgray,white,1,124,posTableFooterY-47,351,14).build(stream,writer);
            for (int row = 0; row < sizeTab1; row++) {
                new BorderBox(lgray,white,1,124,posTableFooterY-47-13*row,351,14).build(stream,writer);
            }
            new BorderBox(lgray,white,1,124,posTableFooterY-47-13*(sizeTab1),351,14).build(stream,writer);

            new SimpleTextBox(fontN,8,189,posTableFooterY-21,"Details of eco-participation and private copy remuneration").build(stream,writer);
            // The head texts start at the bottom of the line above them, as the other texts of the table. Thus the
            // descenders of a font with a tall font box stay above the line below them.
            new SimpleTextBox(fontN,8,170,posTableFooterY-34,"Serial").build(stream,writer);
            new SimpleTextBox(fontN,8,250,posTableFooterY-34,"ECO-PARTICIPATION Tax").build(stream,writer);
            new SimpleTextBox(fontN,8,380,posTableFooterY-34,"Private Copy Tax").build(stream,writer);

            new BorderBox(lgray,lgray,1,240,posTableFooterY-60-14*(sizeTab1-1)+sizeTab1,1,13*(sizeTab1+1)).build(stream,writer);
            new BorderBox(lgray,lgray,1,360,posTableFooterY-60-14*(sizeTab1-1)+sizeTab1,1,13*(sizeTab1+1)).build(stream,writer);

            for (int row = 0; row < sizeTab1; row++) {
                Product randomProduct = pc.getProducts().get(row);
                new SimpleTextBox(fontN, 8, 155, posTableFooterY-47-13*row, randomProduct.getEan(), EntityTag.SNO).build(stream,writer);
                new SimpleTextBox(fontN, 8, 283, posTableFooterY-47-13*row, "N/A").build(stream,writer);
            }
            bodyBottom = posTableFooterY - 47 - 13 * sizeTab1;
        }

        // Payment Info and Address bottom left or bottom right, below the body and above the note
        if (paymentBottom) {
            float pAX = proba.get("signature_bottom_left") ? posHdrX: 90;
            float pAY = bottomPageMargin + 120 + rnd.nextInt(5);
            float pAW = Math.min(400, pageWidth - rightPageMargin - pAX); // the box ends in the page (VAL-10)

            PaymentInfoBox paymentBox = new PaymentInfoBox(fontN,fontB,fontI,7,9,pAW,lineStrokeColor,model,annot,proba);
            if (pAY <= bodyBottom - 3 && pAY - paymentBox.getBBox().getHeight() >= (note ? 63 : bottomPageMargin + 2)) {
                paymentBox.translate(pAX, pAY);
                paymentBox.build(stream,writer);
            }
        }

        // Add Signature at bottom, below the body
        if (proba.get("signature_bottom")) {
            String compSignatureName = company.getName();
            compSignatureName = compSignatureName.length() < 25? compSignatureName: "";
            SimpleTextBox sigTextBox = new SimpleTextBox(fontN,8,0,0, List.of(new Part(company.getSignature().getLabel()+" "),
                    new Part(compSignatureName, EntityTag.SN)));

            float sigTX, sigTY = bottomPageMargin + 43;
            if (proba.get("signature_bottom_left")) {  // bottom left
                sigTX = leftPageMargin + 55;
            } else {                                     // bottom right
                sigTX = pageWidth - sigTextBox.getBBox().getWidth() - 75;
            }
            sigTextBox.translate(sigTX,sigTY);

            PDImageXObject sigImg = HelperCommon.loadImage(document, "common/signature/" + company.getSignature().getFullPath());

            float maxSW = 120, maxSH = 60;
            float sigScale = Math.min(maxSW/sigImg.getWidth(), maxSH/sigImg.getHeight());
            float sigW = sigImg.getWidth() * sigScale;
            float sigH = sigImg.getHeight() * sigScale;
            // align signature to center of sigTextBox bbox
            float sigIX = sigTextBox.getBBox().getPosX() + sigTextBox.getBBox().getWidth()/2 - sigW/2;
            float sigIY = sigTY + sigH + 10;

            if (sigIY <= bodyBottom - 3) {
                sigTextBox.build(stream,writer);
                new HorizontalLineBox(
                        sigTX - 10, sigTY + 2,
                        sigTX + sigTextBox.getBBox().getWidth() + 5, sigTY + 2,
                        lineStrokeColor).build(stream,writer);
                new ImageBox(sigImg, sigIX, sigIY, sigW, sigH, "signature").build(stream,writer);
            }
        }
        // no stamp or signature req info, below the body
        if (note && 60 <= bodyBottom - 3) {
            String noStampSignMsg = "*This document is computer generated and does not require a signature or \nthe Company's stamp in order to be considered valid";
            SimpleTextBox noStampSignBox = new SimpleTextBox(fontN,7,0,0,noStampSignMsg);
            noStampSignBox.translate(pageMiddleX-noStampSignBox.getBBox().getWidth()/2, 60);
            noStampSignBox.build(stream,writer);
        }
        // Add company stamp watermark, 40% prob
        if (proba.get("stamp_bottom")) {
            float alpha = HelperCommon.rand_uniform(0.6f, 0.8f, rnd);
            float resDim = 105 + rnd.nextInt(20);
            float xPosStamp, yPosStamp;
            // draw to lower right if signature in bottom or lower left if signature in bottom left
            if (proba.get("signature_bottom") && rnd.nextInt(3) < 2) {
                xPosStamp = ((proba.get("signature_bottom_left")) ? leftPageMargin+6 : pageMiddleX - 80) + rnd.nextInt(10);
                yPosStamp = bottomPageMargin + 50 + rnd.nextInt(5);
            }
            else {  // draw to lower center
                xPosStamp = pageWidth/2 - (resDim/2) + rnd.nextInt(5) - 5;
                yPosStamp = bottomPageMargin + 50 + rnd.nextInt(5);
            }
            StampBox stampBox = new StampBox(resDim,resDim,alpha,model,document,company,proba);
            // yPosStamp is the bottom of the stamp, and the box keeps its top
            stampBox.translate(xPosStamp, yPosStamp + stampBox.getBBox().getHeight());
            stampBox.build(stream,writer);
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

        // footer website & addr info
        SimpleTextBox footerEmail = new SimpleTextBox(fontB,8,0,0,company.getWebsite(),EntityTag.SWEB);
        footerEmail.translate(pageMiddleX-footerEmail.getBBox().getWidth()/2, bottomPageMargin-5);
        footerEmail.build(stream,writer);
        // the address line goes below the website line (VAL-7)
        HorizontalContainer footercontainer = new HorizontalContainer(0,0);
        if (model.getLang().matches("fr")) {
            footercontainer.addElement(new SimpleTextBox(fontN,8,0,0,"N°RCS : "));
            footercontainer.addElement(new SimpleTextBox(fontN,8,0,0,company.getIdNumbers().getCidValue(),EntityTag.SRCS));
        }
        footercontainer.addElement(new SimpleTextBox(fontN,8,0,0," "+company.getAddress().getCity(),EntityTag.SA));
        footercontainer.translate(pageMiddleX - footercontainer.getBBox().getWidth()/2,
                footerEmail.getBBox().getPosY() - footerEmail.getBBox().getHeight());
        footercontainer.build(stream,writer);

        writer.writeEndElement();
    }
}
