package com.ssdgen.generator.documents.element.head;

import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.model.IDNumbers;
import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import com.ssdgen.generator.documents.data.model.Model;
import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.container.HorizontalContainer;
import com.ssdgen.generator.documents.element.container.VerticalContainer;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.element.textbox.SimpleTextBox;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class CompanyInfoBoxPayslip extends ElementBox {

    private PDFont font;
    private PDFont fontB;
    private float fontSize;
    private Model model;
    private VerticalContainer container;
    private HorizontalContainer hcontainer;
    private PDDocument document;
    private String logoFile;
    private PDImageXObject logo;
    private IDNumbers idnumObj;
    private String[] idNames;
    private static final List<String[]> idNumbersOrder = new ArrayList<>();
    static {
        // idNumbersOrder.add(new String[] {"Siret", "Toa", "Vat"} );
        idNumbersOrder.add(new String[] { "Siret", "Toa" });
        idNumbersOrder.add(new String[] { "Toa", "Cid", "Siret", "Vat" });
        idNumbersOrder.add(new String[] { "Siret", "Toa", "Vat" });
        idNumbersOrder.add(new String[] { "Toa", "Rcs", "Siret", "Vat" });
        idNumbersOrder.add(new String[] { "Toa", "Rcs", "Siret", "Vat" });
        idNumbersOrder.add(new String[] { "Toa", "Siret", "Vat" });
        idNumbersOrder.add(new String[] { "Siret", "Toa", "Cid", "Vat" });
        idNumbersOrder.add(new String[] { "Toa", "Rcs", "Siret", "Vat" });
    }

    public CompanyInfoBoxPayslip(HorizontalContainer hcontainer) {
        this.hcontainer = hcontainer;
    }

    public CompanyInfoBoxPayslip(VerticalContainer container) {
        this.container = container;
    }

    public CompanyInfoBoxPayslip(PDFont font, PDFont fontB, float fontSize, Model model, PDDocument document)
            throws Exception {
        this.font = font;
        this.fontB = fontB;
        this.fontSize = fontSize;
        this.model = model;
        this.document = document;
        this.container = new VerticalContainer(0, 0, 0);
        this.hcontainer = new HorizontalContainer(0, 0);
        this.idnumObj = model.getCompany().getIdNumbers();
        this.logo = HelperCommon.loadImage(document, "common/logo/" + model.getCompany().getLogo().getFullPath());
        this.idNames = idNumbersOrder.get(model.getRandom().nextInt(idNumbersOrder.size()));
    }

    public ImageBox getLogoBox(float height, Color color) {
        ImageBox logoBox = new ImageBox(logo, 0, 0, "common/logo");
        logoBox.setHeight(height);
        logoBox.setBackgroundColor(color);
        return logoBox;
    }

    /** The name and the address of the company. The block puts the text that the page shows into the annotation. */
    public VerticalContainer getCompanyAddressBlock(InvoiceAnnotModel.Vendor annot) throws Exception {
        VerticalContainer addContainer = new VerticalContainer(0, 0, 0);
        SimpleTextBox name = new SimpleTextBox(fontB, fontSize, 0, 0, model.getCompany().getName(), "SN");
        // name.setEntityName("SN");
        addContainer.addElement(name);
        annot.setVendorName(VerifCharEncoding.shownText(model.getCompany().getName(), fontB));
        // the parts of the address that the page shows, in the order of the page
        List<String> address = new ArrayList<>();
        SimpleTextBox adresse1 = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getLine1(),
                "SA");
        // adresse1.setEntityName("SA");
        addContainer.addElement(adresse1);
        address.add(model.getCompany().getAddress().getLine1());

        if (model.getCompany().getAddress().getLine2() != null
                && model.getCompany().getAddress().getLine2().length() > 0) {
            SimpleTextBox adresse2 = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getLine2(),
                    "SA");
            // adresse2.setEntityName("SA");
            addContainer.addElement(adresse2);
            address.add(model.getCompany().getAddress().getLine2());
        }

        if (model.getCompany().getAddress().getLine3() != null
                && model.getCompany().getAddress().getLine3().length() > 0) {
            SimpleTextBox adresse3 = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getLine3(),
                    "SA");
            // adresse3.setEntityName("SA");
            addContainer.addElement(adresse3);
            address.add(model.getCompany().getAddress().getLine3());
        }

        HorizontalContainer cityContainer = new HorizontalContainer(0, 0);
        SimpleTextBox zip = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getZip(), "SA");
        zip.setPadding(0, 0, 5, 0);
        // zip.setEntityName("SA");
        cityContainer.addElement(zip);
        SimpleTextBox city = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getCity(), "SA");
        // city.setEntityName("SA");
        cityContainer.addElement(city);
        addContainer.addElement(cityContainer);
        address.add(model.getCompany().getAddress().getZip());
        address.add(model.getCompany().getAddress().getCity());
        annot.setVendorPOBox(VerifCharEncoding.shownText(model.getCompany().getAddress().getZip(), font));

        if (model.getCompany().getAddress().getCountry() != null
                && model.getCompany().getAddress().getCountry().length() > 0) {
            SimpleTextBox country = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getAddress().getCountry(), "SA");
            // country.setEntityName("SA");
            addContainer.addElement(country);
            address.add(model.getCompany().getAddress().getCountry());
        }
        annot.setVendorAddr(VerifCharEncoding.shownText(String.join(" ", address), font));
        return addContainer;
    }

    public HorizontalContainer getCompanyNameLine() throws Exception {
        HorizontalContainer companyNameContainer = new HorizontalContainer(0, 0);
        SimpleTextBox name = new SimpleTextBox(fontB, fontSize, 0, 0, model.getCompany().getName(), "SN");
        // name.setEntityName("SN");
        companyNameContainer.addElement(name);
        return companyNameContainer;
    }

    public HorizontalContainer getCompanyAddLine() throws Exception {
        String[] separators = { ", ", "", " - " };
        String separator = separators[model.getRandom().nextInt(separators.length)];
        HorizontalContainer address = new HorizontalContainer(0, 0);
        SimpleTextBox adresse1 = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getLine1(),
                "SA");
        // adresse1.setEntityName("SA");
        adresse1.setPadding(0, 0, 1, 0);
        address.addElement(adresse1);

        if (model.getCompany().getAddress().getLine2() != null
                && model.getCompany().getAddress().getLine2().length() > 0) {
            SimpleTextBox adresse2 = new SimpleTextBox(font, fontSize, 0, 0,
                    separator + model.getCompany().getAddress().getLine2(), "SA");
            // adresse2.setEntityName("SA");
            adresse2.setPadding(0, 0, 2, 0);
            address.addElement(adresse2);
        }

        if (model.getCompany().getAddress().getLine3() != null
                && model.getCompany().getAddress().getLine3().length() > 0) {
            SimpleTextBox adresse3 = new SimpleTextBox(font, fontSize, 0, 0,
                    separator + model.getCompany().getAddress().getLine3(), "SA");
            // adresse3.setEntityName("SA");
            adresse3.setPadding(0, 0, 2, 0);
            address.addElement(adresse3);
        }

        SimpleTextBox zip = new SimpleTextBox(font, fontSize, 0, 0,
                separator + model.getCompany().getAddress().getZip(), "SA");
        zip.setPadding(0, 0, 1, 0);
        // zip.setEntityName("SA");
        address.addElement(zip);

        SimpleTextBox city = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getCity(), "SA");
        // city.setEntityName("SA");
        city.setPadding(0, 0, 1, 0);
        address.addElement(city);

        if (model.getCompany().getAddress().getCountry() != null
                && model.getCompany().getAddress().getCountry().length() > 0) {
            SimpleTextBox country = new SimpleTextBox(font, fontSize, 0, 0,
                    separator + model.getCompany().getAddress().getCountry(), "SA");
            // country.setEntityName("SA");
            country.setPadding(0, 0, 1, 0);
            address.addElement(country);
        }
        return address;
    }

    public VerticalContainer getCompanyAddressLine() throws Exception {
        VerticalContainer addContainer = new VerticalContainer(0, 0, 0);
        addContainer.addElement(getCompanyNameLine());
        addContainer.addElement(getCompanyAddLine());
        return addContainer;
    }

    public HorizontalContainer getCompanyContactLine() throws Exception {
        HorizontalContainer contactContainer = new HorizontalContainer(0, 0);

        if (model.getCompany().getContact().getPhoneValue() != null
                && model.getCompany().getContact().getPhoneValue().length() > 0) {
            SimpleTextBox phoneLabel = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getPhoneLabel());
            phoneLabel.setPadding(0, 0, 2, 0);
            contactContainer.addElement(phoneLabel);
            SimpleTextBox phoneValue = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getPhoneValue(), "SCN");
            phoneValue.setPadding(2, 0, 4, 0);
            // phoneValue.setEntityName("SCN");
            contactContainer.addElement(phoneValue);
        }

        if (model.getCompany().getContact().getFaxValue() != null
                && model.getCompany().getContact().getFaxValue().length() > 0) {
            SimpleTextBox faxLabel = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getFaxLabel());
            faxLabel.setPadding(0, 0, 2, 0);
            contactContainer.addElement(faxLabel);
            SimpleTextBox faxValue = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getFaxValue(), "SFAX");
            faxValue.setPadding(2, 0, 0, 0);
            // faxValue.setEntityName("SFAX");
            contactContainer.addElement(faxValue);
        }

        if (model.getCompany().getEmail() != null && model.getCompany().getEmail().length() > 0) {
            SimpleTextBox emailLabel = new SimpleTextBox(font, fontSize, 0, 0, "Email");
            emailLabel.setPadding(0, 0, 10, 0);
            contactContainer.addElement(emailLabel);
            SimpleTextBox emailValue = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getEmail(), "SEMAIL");
            emailValue.setPadding(5, 0, 0, 0);
            // emailValue.setEntityName("SEMAIL");
            contactContainer.addElement(emailValue);
        }

        if (model.getCompany().getWebsite() != null && model.getCompany().getWebsite().length() > 0) {
            SimpleTextBox websiteLabel = new SimpleTextBox(font, fontSize, 0, 0, "Website");
            websiteLabel.setPadding(0, 0, 10, 0);
            contactContainer.addElement(websiteLabel);
            SimpleTextBox websiteValue = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getWebsite(),
                    "SWEB");
            websiteValue.setPadding(5, 0, 0, 0);
            // websiteValue.setEntityName("SWEB");
            contactContainer.addElement(websiteValue);
        }

        return contactContainer;
    }

    /**
     * The ID numbers of the company. The block shows only the numbers that the company has. The Siret, NAF (Toa), Siren
     * (Cid) and RCS numbers are only for French companies. After this call, getIdNames() gives the names of the numbers
     * that the block shows. The block puts the VAT number that the page shows (the TRN in the UAE) into the annotation.
     */
    public VerticalContainer getCompanyIdBlock(InvoiceAnnotModel.Vendor annot) throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        List<String> shownIdNames = new ArrayList<>();

        for (String idName : idNumbersOrder.get(model.getRandom().nextInt(idNumbersOrder.size()))) {
            // The RCS line shows the Siren number (Cid)
            String value = model.callviaName(idnumObj, "get" + (idName.equals("Rcs") ? "Cid" : idName) + "Value")
                    .toString();
            if (value.isEmpty()) {
                continue;
            }
            shownIdNames.add(idName);
            HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);
            if (idName.equals("Rcs")) // Special because not available in IDNumbers
            {
                SimpleTextBox RCSLabel = new SimpleTextBox(font, fontSize, 0, 0, "RCS ");
                // RCSLabel.setEntityName("RCSH");
                RCSLabel.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSLabel);
                SimpleTextBox RCSValue1 = new SimpleTextBox(font, fontSize, 0, 0,
                        model.getCompany().getAddress().getCity(), "SA");
                RCSValue1.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSValue1);
                SimpleTextBox RCSValue2 = new SimpleTextBox(font, fontSize, 0, 0, value, "SCID");
                RCSValue2.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSValue2);
            } else {
                String labelName = "get" + idName + "Label";
                SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                        model.callviaName(idnumObj, labelName).toString());
                Label.setPadding(0, 0, 2, 0);
                // Label.setEntityName("S" + idName.toUpperCase()+"H");
                companyIDContainer.addElement(Label);
                SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, value, "S" + idName.toUpperCase());
                // Value.setEntityName("S" + idName.toUpperCase());
                Value.setPadding(0, 0, 3, 0);
                companyIDContainer.addElement(Value);
                if (idName.equals("Vat")) {
                    annot.setVendorTrn(VerifCharEncoding.shownText(value, font));
                }
            }

            idContainer.addElement(companyIDContainer);
        }
        this.idNames = shownIdNames.toArray(new String[0]);

        return idContainer;
    }

    public String[] getIdNames() {
        return idNames;
    }

    public HorizontalContainer getCompanyIdLine(int size) throws Exception {
        if (size == 0)
            this.idNames = idNumbersOrder.get(model.getRandom().nextInt(6 - 3 + 1) + 3);
        else
            this.idNames = idNumbersOrder.get(model.getRandom().nextInt(size)); // not more than 3 fields
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);
        for (int i = 0; i < idNames.length; i++) {
            if (idNames[i].equals("Rcs")) // Special because not available in IDNumbers
            {
                SimpleTextBox RCSLabel = new SimpleTextBox(font, fontSize, 0, 0, "RCS ");
                RCSLabel.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSLabel);
                SimpleTextBox RCSValue1 = new SimpleTextBox(font, fontSize, 0, 0,
                        model.getCompany().getAddress().getCity(), "SA");
                RCSValue1.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSValue1);
                SimpleTextBox RCSValue = new SimpleTextBox(font, fontSize, 0, 0, idnumObj.getCidValue(), "SCID");
                RCSValue.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSValue);
            } else {
                String labelName = "get" + idNames[i] + "Label";
                String valueName = "get" + idNames[i] + "Value";
                SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                        model.callviaName(idnumObj, labelName).toString());
                Label.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(Label);
                SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0,
                        model.callviaName(idnumObj, valueName).toString(), "S" + idNames[i].toUpperCase());
                // Value.setEntityName("S" + idNames[i].toUpperCase());
                Value.setPadding(0, 0, 3, 0);
                companyIDContainer.addElement(Value);
            }
        }

        return companyIDContainer;
    }

    public VerticalContainer concatContainersVertically(ElementBox[] parts) throws Exception {
        int x = 1;
        VerticalContainer result = new VerticalContainer(0, 0, 0);
        for (ElementBox part : parts) {
            result.addElement(part);
        }
        return result;
    }

    @Override
    public BoundingBox getBBox() {
        if (container != null)
            return container.getBBox();
        return hcontainer.getBBox();
    }

    @Override
    public void setWidth(float width) throws Exception {
        if (container == null)
            hcontainer.getBBox().setWidth(width);
        else
            container.getBBox().setWidth(width);
    }

    @Override
    public void setHeight(float height) throws Exception {
        throw new Exception("Not allowed");
    }

    @Override
    public void translate(float offsetX, float offsetY) {
        if (container == null)
            hcontainer.translate(offsetX, offsetY);
        else
            container.translate(offsetX, offsetY);
    }

    @Override
    public void build(PDPageContentStream stream, XMLStreamWriter writer) throws Exception {
        if (container == null)
            hcontainer.build(stream, writer);
        else
            container.build(stream, writer);
    }
}
