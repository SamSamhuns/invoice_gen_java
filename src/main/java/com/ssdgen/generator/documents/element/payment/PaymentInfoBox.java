package com.ssdgen.generator.documents.element.payment;

import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.PaymentInfo;
import com.ssdgen.generator.documents.data.model.Company;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.table.TableRowBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import com.ssdgen.generator.documents.element.container.HorizontalContainer;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;

import java.awt.Color;
import javax.xml.stream.XMLStreamWriter;
import java.util.Map;

public class PaymentInfoBox extends ElementBox {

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
    // The JSON values of the box. The box writes them to the annotation when it is drawn. Thus a layout can make a box,
    // measure it and not draw it (VAL-7).
    private final InvoiceAnnotModel.Paymentto paymentto = new InvoiceAnnotModel.Paymentto();
    private String vendorTrn;

    public PaymentInfoBox(PDFont fontN, PDFont fontB, PDFont fontI,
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
        Company company = model.getCompany();
        PaymentInfo payment = model.getPaymentInfo();

        SimpleTextBox paymentHeader = new SimpleTextBox(fontB, fontSizeBig, 0, 0, payment.getAddressHeader());
        SimpleTextBox bankNameLabel = new SimpleTextBox(fontNB, fontSizeSmall, 0, 0, payment.getLabelBankName() + ": ");
        SimpleTextBox bankNameValue = new SimpleTextBox(fontN, fontSizeSmall, 0, 0, payment.getValueBankName(),
                EntityTag.PBN);
        SimpleTextBox accountNameLabel = new SimpleTextBox(fontNB, fontSizeSmall, 0, 0,
                payment.getLabelAccountName() + ": ");
        SimpleTextBox accountNameValue = new SimpleTextBox(fontN, fontSizeSmall, 0, 0, payment.getValueAccountName(),
                EntityTag.PAName);
        SimpleTextBox accountNumberLabel = new SimpleTextBox(fontNB, fontSizeSmall, 0, 0,
                payment.getLabelAccountNumber() + ": ");
        SimpleTextBox accountNumberValue = new SimpleTextBox(fontN, fontSizeSmall, 0, 0,
                payment.getValueAccountNumber(), EntityTag.PANum);
        SimpleTextBox branchNameLabel = new SimpleTextBox(fontNB, fontSizeSmall, 0, 0,
                payment.getLabelBranchName() + ": ");
        SimpleTextBox branchNameValue = new SimpleTextBox(fontN, fontSizeSmall, 0, 0, payment.getValueBranchName(),
                EntityTag.PBName);
        SimpleTextBox ibanNumberLabel = new SimpleTextBox(fontNB, fontSizeSmall, 0, 0,
                payment.getLabelIBANNumber() + ": ");
        SimpleTextBox ibanNumberValue = new SimpleTextBox(fontN, fontSizeSmall, 0, 0, payment.getValueIBANNumber(),
                EntityTag.PBNum);
        SimpleTextBox routingNumberLabel = new SimpleTextBox(fontNB, fontSizeSmall, 0, 0,
                payment.getLabelRoutingNumber() + ": ");
        SimpleTextBox routingNumberValue = new SimpleTextBox(fontN, fontSizeSmall, 0, 0,
                payment.getValueRoutingNumber(), EntityTag.PRNum);
        SimpleTextBox swiftCodeLabel = new SimpleTextBox(fontNB, fontSizeSmall, 0, 0,
                payment.getLabelSwiftCode() + ": ");
        SimpleTextBox swiftCodeValue = new SimpleTextBox(fontN, fontSizeSmall, 0, 0, payment.getValueSwiftCode(),
                EntityTag.PSNum);
        SimpleTextBox vatNumberLabel = new SimpleTextBox(fontNB, fontSizeSmall, 0, 0,
                company.getIdNumbers().getVatLabel() + ": ");
        SimpleTextBox vatNumberValue = new SimpleTextBox(fontN, fontSizeSmall, 0, 0,
                company.getIdNumbers().getVatValue(), EntityTag.SVAT);

        if (proba.get("payment_address_tabular")) {
            // The columns get the measured width of the widest label and of the widest value. A row that is wider
            // than the box gets a narrower value column, and the value wraps (STAB-5).
            float maxLabelWidth = 12 + widest(bankNameLabel, accountNameLabel, accountNumberLabel, branchNameLabel,
                    ibanNumberLabel, routingNumberLabel, swiftCodeLabel, vatNumberLabel);
            float maxValueWidth = 20 + widest(bankNameValue, accountNameValue, accountNumberValue, branchNameValue,
                    ibanNumberValue, routingNumberValue, swiftCodeValue, vatNumberValue);
            float[] configRow = { maxLabelWidth, maxValueWidth };

            vContainer = new VerticalContainer(0, 0, width);
            vContainer.addElement(paymentHeader);

            TableRowBox bankNameCont = new TableRowBox(configRow, 0, 0);
            bankNameCont.addElement(bankNameLabel);
            bankNameCont.addElement(bankNameValue);
            vContainer.addElement(bankNameCont);
            paymentto.setBankName(VerifCharEncoding.shownText(payment.getValueBankName(), fontN));

            TableRowBox accountNameCont = new TableRowBox(configRow, 0, 0);
            accountNameCont.addElement(accountNameLabel);
            accountNameCont.addElement(accountNameValue);
            vContainer.addElement(accountNameCont);
            paymentto.setAccountName(VerifCharEncoding.shownText(payment.getValueAccountName(), fontN));

            if (proba.get("payment_account_number")) {
                TableRowBox accountNumberCont = new TableRowBox(configRow, 0, 0);
                accountNumberCont.addElement(accountNumberLabel);
                accountNumberCont.addElement(accountNumberValue);
                vContainer.addElement(accountNumberCont);
                paymentto.setAccountNumber(payment.getValueAccountNumber());
            }
            if (proba.get("payment_branch_name")) {
                TableRowBox branchNameCont = new TableRowBox(configRow, 0, 0);
                branchNameCont.addElement(branchNameLabel);
                branchNameCont.addElement(branchNameValue);
                vContainer.addElement(branchNameCont);
                paymentto.setBranchAddress(VerifCharEncoding.shownText(payment.getValueBranchName(), fontN));
            }

            TableRowBox ibanNumberCont = new TableRowBox(configRow, 0, 0);
            ibanNumberCont.addElement(ibanNumberLabel);
            ibanNumberCont.addElement(ibanNumberValue);
            vContainer.addElement(ibanNumberCont);
            paymentto.setIbanNumber(payment.getValueIBANNumber());

            if (proba.get("payment_routing_number")) {
                TableRowBox routingNumberCont = new TableRowBox(configRow, 0, 0);
                routingNumberCont.addElement(routingNumberLabel);
                routingNumberCont.addElement(routingNumberValue);
                vContainer.addElement(routingNumberCont);
                paymentto.setRoutingNumber(payment.getValueRoutingNumber());
            }
            if (proba.get("payment_swift_number")) {
                TableRowBox swiftCodeCont = new TableRowBox(configRow, 0, 0);
                swiftCodeCont.addElement(swiftCodeLabel);
                swiftCodeCont.addElement(swiftCodeValue);
                vContainer.addElement(swiftCodeCont);
                paymentto.setSwiftCode(payment.getValueSwiftCode());
            }
            if (proba.get("payment_vendor_tax_number") && !proba.get("vendor_tax_number_top")) {
                TableRowBox vatNumberCont = new TableRowBox(configRow, 0, 0);
                vatNumberCont.addElement(vatNumberLabel);
                vatNumberCont.addElement(vatNumberValue);
                vContainer.addElement(vatNumberCont);
                vendorTrn = company.getIdNumbers().getVatValue();
            }
            if (proba.get("addresses_bordered")) {
                vContainer.setBorderColor(lineStrokeColor);
                vContainer.setBorderThickness(0.5f);
            }
        } else {
            vContainer = new VerticalContainer(0, 0, width);
            vContainer.addElement(paymentHeader);

            HorizontalContainer bankNameCont = new HorizontalContainer(0, 0);
            bankNameCont.addElement(bankNameLabel);
            bankNameCont.addElement(bankNameValue);
            vContainer.addElement(bankNameCont);
            paymentto.setBankName(VerifCharEncoding.shownText(payment.getValueBankName(), fontN));

            HorizontalContainer accountNameCont = new HorizontalContainer(0, 0);
            accountNameCont.addElement(accountNameLabel);
            accountNameCont.addElement(accountNameValue);
            vContainer.addElement(accountNameCont);
            paymentto.setAccountName(VerifCharEncoding.shownText(payment.getValueAccountName(), fontN));

            if (proba.get("payment_account_number")) {
                HorizontalContainer accountNumberCont = new HorizontalContainer(0, 0);
                accountNumberCont.addElement(accountNumberLabel);
                accountNumberCont.addElement(accountNumberValue);
                vContainer.addElement(accountNumberCont);
                paymentto.setAccountNumber(payment.getValueAccountNumber());
            }
            if (proba.get("payment_branch_name")) {
                HorizontalContainer branchNameCont = new HorizontalContainer(0, 0);
                branchNameCont.addElement(branchNameLabel);
                branchNameCont.addElement(branchNameValue);
                vContainer.addElement(branchNameCont);
                paymentto.setBranchAddress(VerifCharEncoding.shownText(payment.getValueBranchName(), fontN));
            }

            HorizontalContainer ibanNumberCont = new HorizontalContainer(0, 0);
            ibanNumberCont.addElement(ibanNumberLabel);
            ibanNumberCont.addElement(ibanNumberValue);
            vContainer.addElement(ibanNumberCont);
            paymentto.setIbanNumber(payment.getValueIBANNumber());

            if (proba.get("payment_routing_number")) {
                HorizontalContainer routingNumberCont = new HorizontalContainer(0, 0);
                routingNumberCont.addElement(routingNumberLabel);
                routingNumberCont.addElement(routingNumberValue);
                vContainer.addElement(routingNumberCont);
                paymentto.setRoutingNumber(payment.getValueRoutingNumber());
            }
            if (proba.get("payment_swift_number")) {
                HorizontalContainer swiftCodeCont = new HorizontalContainer(0, 0);
                swiftCodeCont.addElement(swiftCodeLabel);
                swiftCodeCont.addElement(swiftCodeValue);
                vContainer.addElement(swiftCodeCont);
                paymentto.setSwiftCode(payment.getValueSwiftCode());
            }
            if (proba.get("payment_vendor_tax_number") && !proba.get("vendor_tax_number_top")) {
                HorizontalContainer vatNumberCont = new HorizontalContainer(0, 0);
                vatNumberCont.addElement(vatNumberLabel);
                vatNumberCont.addElement(vatNumberValue);
                vContainer.addElement(vatNumberCont);
                vendorTrn = company.getIdNumbers().getVatValue();
            }
            if (proba.get("addresses_bordered")) {
                vContainer.setBorderColor(lineStrokeColor);
                vContainer.setBorderThickness(0.5f);
            }
        }
    }

    private static float widest(SimpleTextBox... boxes) {
        float widest = 0;
        for (SimpleTextBox box : boxes) {
            widest = Math.max(widest, box.getBBox().getWidth());
        }
        return widest;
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
        annot.setPaymentto(paymentto);
        if (vendorTrn != null) {
            annot.getVendor().setVendorTrn(vendorTrn);
        }
        vContainer.build(stream, writer);
    }
}
