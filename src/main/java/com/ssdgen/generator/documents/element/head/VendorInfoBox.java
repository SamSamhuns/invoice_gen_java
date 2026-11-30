package com.ssdgen.generator.documents.element.head;

import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.Company;
import com.ssdgen.generator.documents.data.model.Address;
import com.ssdgen.generator.documents.data.model.IDNumbers;
import com.ssdgen.generator.documents.data.model.ContactNumber;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox.Part;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.border.BorderBox;

import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;

import java.awt.Color;
import javax.xml.stream.XMLStreamWriter;
import java.util.List;
import java.util.Map;

public class VendorInfoBox extends ElementBox {

    private final PDFont fontN;
    private final PDFont fontB;
    private final PDFont fontI;
    private final float fontSizeSmall;
    private final float fontSizeBig;
    private final float width;
    private final Color lineStrokeColor;

    private final InvoiceModel model;
    private final InvoiceAnnotModel annot;
    private final Map<String, Boolean> proba;

    private VerticalContainer vContainer;

    public void setBorderThickness(float thick) {
        vContainer.setBorderThickness(thick);
    }

    public void setBorderColor(Color color) {
        vContainer.setBorderColor(color);
    }

    public void setBackgroundColor(Color color) {
        vContainer.setBackgroundColor(color);
    }

    public VendorInfoBox(PDFont fontN, PDFont fontB, PDFont fontI,
            float fontSizeSmall, float fontSizeBig,
            float width, Color lineStrokeColor,
            InvoiceModel model, InvoiceAnnotModel annot, Map<String, Boolean> proba) throws Exception {
        this.fontN = fontN;
        this.fontB = fontB;
        this.fontI = fontI;
        this.fontSizeSmall = fontSizeSmall;
        this.fontSizeBig = fontSizeBig;
        this.width = width;
        this.lineStrokeColor = lineStrokeColor;

        this.model = model;
        this.annot = annot;
        this.proba = proba;
        this.init();
    }

    private void init() throws Exception {
        PDFont fontNB = model.getRandom().nextBoolean() ? fontN : fontB;

        vContainer = new VerticalContainer(0, 0, width);

        Company company = model.getCompany();
        Address address = company.getAddress();
        IDNumbers idNumber = company.getIdNumbers();
        ContactNumber contact = company.getContact();
        String compName = company.getName();
        String compAddr = address.getLine1() + " " + address.getZip() + " " + address.getCity();
        String compZip = address.getZip();

        vContainer.addElement(new SimpleTextBox(fontB, fontSizeBig + 1, 0, 0, compName + "", EntityTag.SN));
        vContainer.addElement(new SimpleTextBox(fontN, fontSizeBig, 0, 0, address.getLine1(), EntityTag.SA));
        vContainer.addElement(new SimpleTextBox(fontN, fontSizeBig, 0, 0,
                address.getZip() + "  " + address.getCity(), EntityTag.SA));
        vContainer.addElement(new BorderBox(Color.WHITE, Color.WHITE, 0, 0, 0, 0, 3));
        if (proba.get("vendor_address_country")) {
            vContainer.addElement(new SimpleTextBox(fontN, fontSizeSmall, 0, 0, address.getCountry(), EntityTag.SA));
            compAddr += " " + address.getCountry();
        } else {
            if (proba.get("vendor_address_phone")) {
                vContainer.addElement(new SimpleTextBox(fontN, fontSizeSmall, 0, 0, List.of(
                        new Part(contact.getPhoneLabel() + ": "), new Part(contact.getPhoneValue(), EntityTag.SCN))));
            }
            if (proba.get("vendor_address_fax")) {
                vContainer.addElement(new SimpleTextBox(fontN, fontSizeSmall, 0, 0, List.of(
                        new Part(contact.getFaxLabel() + ": "), new Part(contact.getFaxValue(), EntityTag.SFAX))));
            }
        }
        if (proba.get("vendor_address_tax_number")) {
            vContainer.addElement(new SimpleTextBox(fontN, fontSizeSmall, 0, 0, List.of(
                    new Part(idNumber.getVatLabel() + ": "), new Part(idNumber.getVatValue(), EntityTag.SVAT))));
            annot.getVendor().setVendorTrn(idNumber.getVatValue());
        }

        if (proba.get("addresses_bordered")) {
            vContainer.setBorderColor(lineStrokeColor);
            vContainer.setBorderThickness(0.5f);
        }
        annot.getVendor().setVendorName(VerifCharEncoding.shownText(compName, fontB));
        annot.getVendor().setVendorAddr(VerifCharEncoding.shownText(compAddr, fontN));
        annot.getVendor().setVendorPOBox(VerifCharEncoding.shownText(compZip, fontN));
    }

    @Override
    public BoundingBox getBBox() {
        return vContainer.getBBox();
    }

    @Override
    public void setWidth(float width) throws Exception {
        throw new Exception("Not allowed");
    }

    @Override
    public void setHeight(float height) throws Exception {
        throw new Exception("Not allowed");
    }

    @Override
    public void translate(float offsetX, float offsetY) {
        vContainer.translate(offsetX, offsetY);
    }

    @Override
    public void build(PDPageContentStream stream, XMLStreamWriter writer) throws Exception {
        vContainer.build(stream, writer);
    }
}
