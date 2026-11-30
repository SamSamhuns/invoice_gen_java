package com.ssdgen.generator.documents.element.head;

import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.model.IDNumbers;
import com.ssdgen.generator.documents.data.model.Model;
import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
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

public class CompanyInfoBox extends ElementBox {

    private PDFont font;
    private PDFont fontB;
    private float fontSize;
    private Model model;
    private VerticalContainer container;
    private HorizontalContainer hcontainer;
    private PDImageXObject logo;
    private IDNumbers idnumObj;
    private String[] idNames;
    private List<String> contactOptClasses;
    private static final List<String[]> idNumbersOrder = new ArrayList<>();
    static {
        // idNumbersOrder.add(new String[] {"Siret", "Toa", "Vat"} );

        idNumbersOrder.add(new String[] { "Cid", "Vat" });
        idNumbersOrder.add(new String[] { "Vat" });
        idNumbersOrder.add(new String[] { "Rcs", "Vat" });
        idNumbersOrder.add(new String[] { "Rcs", "Siret", "Vat" });
        idNumbersOrder.add(new String[] { "Toa", "Siret", "Vat" });
        idNumbersOrder.add(new String[] { "Toa", "Cid", "Vat" });
        idNumbersOrder.add(new String[] { "Toa", "Rcs", "Siret", "Vat" });
    }

    public CompanyInfoBox(HorizontalContainer hcontainer) {
        this.hcontainer = hcontainer;
    }

    public CompanyInfoBox(VerticalContainer container) {
        this.container = container;
    }

    public CompanyInfoBox(PDFont font, PDFont fontB, float fontSize, Model model, PDDocument document)
            throws Exception {
        this.font = font;
        this.fontB = fontB;
        this.fontSize = fontSize;
        this.model = model;
        this.container = new VerticalContainer(0, 0, 0);
        this.hcontainer = new HorizontalContainer(0, 0);
        this.idnumObj = model.getCompany().getIdNumbers();
        this.logo = HelperCommon.loadImage(document, "common/logo/" + model.getCompany().getLogo().getFullPath());
        this.init();
    }

    private void init() throws Exception {
        container.addElement(concatContainersVertically(new ElementBox[] { getLogoBox(40, Color.GRAY),
                getCompanyAddressBlock(), getCompanyContactBlock(), getCompanyIdBlock() }));
    }

    public ImageBox getLogoBox(float height, Color color) {
        ImageBox logoBox = new ImageBox(logo, 0, 0, "logo");
        logoBox.setHeight(height);
        logoBox.setBackgroundColor(color);
        return logoBox;
    }

    public VerticalContainer getCompanyAddressBlock() throws Exception {
        VerticalContainer addContainer = new VerticalContainer(0, 0, 0);
        SimpleTextBox name = new SimpleTextBox(fontB, fontSize, 0, 0, model.getCompany().getName(), EntityTag.SN);
        addContainer.addElement(name);
        SimpleTextBox adresse1 = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getLine1(),
                EntityTag.SA);
        addContainer.addElement(adresse1);

        if (model.getCompany().getAddress().getLine2() != null
                && model.getCompany().getAddress().getLine2().length() > 0) {
            SimpleTextBox adresse2 = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getLine2(),
                    EntityTag.SA);
            addContainer.addElement(adresse2);
        }

        if (model.getCompany().getAddress().getLine3() != null
                && model.getCompany().getAddress().getLine3().length() > 0) {
            SimpleTextBox adresse3 = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getLine3(),
                    EntityTag.SA);
            addContainer.addElement(adresse3);
        }

        HorizontalContainer cityContainer = new HorizontalContainer(0, 0);
        SimpleTextBox zip = new SimpleTextBox(font, fontSize, 0, 0,
                model.getCompany().getAddress().getZip(), EntityTag.SA);
        zip.setPadding(0, 0, 5, 0);
        cityContainer.addElement(zip);
        SimpleTextBox city = new SimpleTextBox(font, fontSize, 0, 0,
                model.getCompany().getAddress().getCity(), EntityTag.SA);
        cityContainer.addElement(city);
        addContainer.addElement(cityContainer);

        if (model.getCompany().getAddress().getCountry() != null
                && model.getCompany().getAddress().getCountry().length() > 0) {
            SimpleTextBox country = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getAddress().getCountry(), EntityTag.SA);
            addContainer.addElement(country);
        }
        return addContainer;
    }

    public HorizontalContainer getCompanyNameLine() throws Exception {
        HorizontalContainer companyNameContainer = new HorizontalContainer(0, 0);
        SimpleTextBox name = new SimpleTextBox(fontB, fontSize, 0, 0, model.getCompany().getName(), EntityTag.SN);
        companyNameContainer.addElement(name);
        return companyNameContainer;
    }

    public HorizontalContainer getCompanyAddLine() throws Exception {
        String[] separators = { ", ", "", " - " };
        String separator = separators[model.getRandom().nextInt(separators.length)];
        HorizontalContainer address = new HorizontalContainer(0, 0);
        SimpleTextBox adresse1 = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getAddress().getLine1(),
                EntityTag.SA);
        adresse1.setPadding(0, 0, 1, 0);
        address.addElement(adresse1);

        if (model.getCompany().getAddress().getLine2() != null
                && model.getCompany().getAddress().getLine2().length() > 0) {
            SimpleTextBox adresse2 = new SimpleTextBox(font, fontSize, 0, 0,
                    separator + model.getCompany().getAddress().getLine2(), EntityTag.SA);
            adresse2.setPadding(0, 0, 2, 0);
            address.addElement(adresse2);
        }

        if (model.getCompany().getAddress().getLine3() != null
                && model.getCompany().getAddress().getLine3().length() > 0) {
            SimpleTextBox adresse3 = new SimpleTextBox(font, fontSize, 0, 0,
                    separator + model.getCompany().getAddress().getLine3(), EntityTag.SA);
            adresse3.setPadding(0, 0, 2, 0);
            address.addElement(adresse3);
        }

        SimpleTextBox zip = new SimpleTextBox(font, fontSize, 0, 0,
                separator + model.getCompany().getAddress().getZip(), EntityTag.SA);
        zip.setPadding(0, 0, 1, 0);
        address.addElement(zip);

        SimpleTextBox city = new SimpleTextBox(font, fontSize, 0, 0,
                model.getCompany().getAddress().getCity(), EntityTag.SA);
        city.setPadding(0, 0, 1, 0);
        address.addElement(city);

        if (model.getCompany().getAddress().getCountry() != null
                && model.getCompany().getAddress().getCountry().length() > 0) {
            SimpleTextBox country = new SimpleTextBox(font, fontSize, 0, 0,
                    separator + model.getCompany().getAddress().getCountry(), EntityTag.SA);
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

    public VerticalContainer getCompanyContactBlock() throws Exception {
        VerticalContainer contactContainer = new VerticalContainer(0, 0, 0);
        contactOptClasses = new ArrayList<String>();
        if (model.getCompany().getContact().getPhoneValue() != null
                && model.getCompany().getContact().getPhoneValue().length() > 0) {
            HorizontalContainer phoneContainer = new HorizontalContainer(0, 0);
            SimpleTextBox phoneLabel = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getPhoneLabel());
            phoneLabel.setPadding(0, 0, 5, 0);
            phoneContainer.addElement(phoneLabel);
            SimpleTextBox phoneValue = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getPhoneValue(), EntityTag.SCN);
            phoneValue.setPadding(5, 0, 0, 0);
            phoneContainer.addElement(phoneValue);
            // phoneContainer.setBackgroundColor(Color.PINK);
            contactContainer.addElement(phoneContainer);
            contactOptClasses.add("phone");
        }

        if (model.getCompany().getContact().getFaxValue() != null
                && model.getCompany().getContact().getFaxValue().length() > 0) {
            HorizontalContainer faxContainer = new HorizontalContainer(0, 0);
            SimpleTextBox faxLabel = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getFaxLabel());
            faxLabel.setPadding(0, 0, 5, 0);
            faxContainer.addElement(faxLabel);
            SimpleTextBox faxValue = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getFaxValue(), EntityTag.SFAX);
            faxValue.setPadding(5, 0, 0, 0);
            faxContainer.addElement(faxValue);
            contactContainer.addElement(faxContainer);
            contactOptClasses.add("fax");
        }

        if (model.getCompany().getEmail() != null && model.getCompany().getEmail().length() > 0) {
            HorizontalContainer emailContainer = new HorizontalContainer(0, 0);
            SimpleTextBox emailLabel = new SimpleTextBox(font, fontSize, 0, 0, "Email");
            emailLabel.setPadding(0, 0, 10, 0);
            emailContainer.addElement(emailLabel);
            SimpleTextBox emailValue = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getEmail(), EntityTag.SEMAIL);
            emailValue.setPadding(5, 0, 0, 0);
            emailContainer.addElement(emailValue);
            contactContainer.addElement(emailContainer);
            contactOptClasses.add("Email");
        }

        if (model.getCompany().getWebsite() != null && model.getCompany().getWebsite().length() > 0) {
            HorizontalContainer websiteContainer = new HorizontalContainer(0, 0);
            SimpleTextBox websiteLabel = new SimpleTextBox(font, fontSize, 0, 0, "Website");
            websiteLabel.setPadding(0, 0, 10, 0);
            websiteContainer.addElement(websiteLabel);
            SimpleTextBox websiteValue = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getWebsite(),
                    EntityTag.SWEB);
            websiteValue.setPadding(5, 0, 0, 0);
            websiteContainer.addElement(websiteValue);
            contactContainer.addElement(websiteContainer);
            contactOptClasses.add("Website");
        }

        return contactContainer;
    }

    public List<String> getContactOptClasses() {
        return contactOptClasses;
    }

    public HorizontalContainer getCompanyContactLine() throws Exception {
        HorizontalContainer contactContainer = new HorizontalContainer(0, 0);
        contactOptClasses = new ArrayList<String>();
        if (model.getCompany().getContact().getPhoneValue() != null
                && model.getCompany().getContact().getPhoneValue().length() > 0) {
            SimpleTextBox phoneLabel = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getPhoneLabel());
            phoneLabel.setPadding(0, 0, 2, 0);
            contactContainer.addElement(phoneLabel);
            SimpleTextBox phoneValue = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getPhoneValue(), EntityTag.SCN);
            phoneValue.setPadding(2, 0, 4, 0);
            contactContainer.addElement(phoneValue);
            contactOptClasses.add("phone");
        }

        if (model.getCompany().getContact().getFaxValue() != null
                && model.getCompany().getContact().getFaxValue().length() > 0) {
            SimpleTextBox faxLabel = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getFaxLabel());
            faxLabel.setPadding(0, 0, 2, 0);
            contactContainer.addElement(faxLabel);
            SimpleTextBox faxValue = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getContact().getFaxValue(), EntityTag.SFAX);
            faxValue.setPadding(2, 0, 0, 0);
            contactContainer.addElement(faxValue);
            contactOptClasses.add("fax");
        }

        if (model.getCompany().getEmail() != null && model.getCompany().getEmail().length() > 0) {
            SimpleTextBox emailLabel = new SimpleTextBox(font, fontSize, 0, 0, "Email");
            emailLabel.setPadding(0, 0, 10, 0);
            contactContainer.addElement(emailLabel);
            SimpleTextBox emailValue = new SimpleTextBox(font, fontSize, 0, 0,
                    model.getCompany().getEmail(), EntityTag.SEMAIL);
            emailValue.setPadding(5, 0, 0, 0);
            contactContainer.addElement(emailValue);
            contactOptClasses.add("Email");
        }

        if (model.getCompany().getWebsite() != null && model.getCompany().getWebsite().length() > 0) {
            SimpleTextBox websiteLabel = new SimpleTextBox(font, fontSize, 0, 0, "Website");
            websiteLabel.setPadding(0, 0, 10, 0);
            contactContainer.addElement(websiteLabel);
            SimpleTextBox websiteValue = new SimpleTextBox(font, fontSize, 0, 0, model.getCompany().getWebsite(),
                    EntityTag.SWEB);
            websiteValue.setPadding(5, 0, 0, 0);
            contactContainer.addElement(websiteValue);
            contactOptClasses.add("WebSite");
        }

        return contactContainer;
    }

    /**
     * The ID numbers of the company, one on each line. The block shows only the numbers that the company has: the
     * Siret, NAF (Toa), Siren (Cid) and RCS numbers are only for French companies (VAL-22). After this call,
     * getIdNames() gives the names of the numbers that the block shows.
     */
    public VerticalContainer getCompanyIdBlock() throws Exception {
        VerticalContainer idContainer = new VerticalContainer(0, 0, 0);
        List<String> shownIdNames = new ArrayList<>();

        for (String idName : idNumbersOrder.get(model.getRandom().nextInt(idNumbersOrder.size()))) {
            String value = idValue(idName);
            if (value.isEmpty()) {
                continue;
            }
            shownIdNames.add(idName);
            HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);
            if (idName.equals("Rcs")) // Special because not available in IDNumbers
            {
                SimpleTextBox RCSLabel = new SimpleTextBox(font, fontSize, 0, 0, "RCS ");
                RCSLabel.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSLabel);
                SimpleTextBox RCSValue1 = new SimpleTextBox(font, fontSize, 0, 0,
                        model.getCompany().getAddress().getCity(), EntityTag.SA);
                RCSValue1.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSValue1);
                SimpleTextBox RCSValue2 = new SimpleTextBox(font, fontSize, 0, 0, value, EntityTag.SRCS);
                RCSValue2.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSValue2);
            } else {
                String labelName = "get" + idName + "Label";
                SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                        model.callviaName(idnumObj, labelName).toString());
                Label.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(Label);
                SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, value,
                        CompanyInfoBoxPayslip.idTag(idName));
                Value.setPadding(0, 0, 3, 0);
                companyIDContainer.addElement(Value);
            }

            idContainer.addElement(companyIDContainer);
        }
        this.idNames = shownIdNames.toArray(new String[0]);

        return idContainer;
    }

    /**
     * The ID numbers of the company on one line. As the block, the line shows only the numbers that the company has
     * (VAL-22). After this call, getIdNames() gives the names of the numbers that the line shows.
     */
    public HorizontalContainer getCompanyIdLine(int size) throws Exception {
        String[] order;
        if (size == 0)
            order = idNumbersOrder.get(model.getRandom().nextInt(6 - 3 + 1) + 3);
        else
            order = idNumbersOrder.get(model.getRandom().nextInt(size)); // not more than 3 fields
        List<String> shownIdNames = new ArrayList<>();
        HorizontalContainer companyIDContainer = new HorizontalContainer(0, 0);
        for (String idName : order) {
            String value = idValue(idName);
            if (value.isEmpty()) {
                continue;
            }
            shownIdNames.add(idName);
            if (idName.equals("Rcs")) // Special because not available in IDNumbers
            {
                SimpleTextBox RCSLabel = new SimpleTextBox(font, fontSize, 0, 0, "RCS ");
                RCSLabel.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSLabel);
                SimpleTextBox RCSValue1 = new SimpleTextBox(font, fontSize, 0, 0,
                        model.getCompany().getAddress().getCity(), EntityTag.SA);
                RCSValue1.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSValue1);
                SimpleTextBox RCSValue = new SimpleTextBox(font, fontSize, 0, 0, value, EntityTag.SRCS);
                RCSValue.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(RCSValue);
            } else {
                String labelName = "get" + idName + "Label";
                SimpleTextBox Label = new SimpleTextBox(font, fontSize, 0, 0,
                        model.callviaName(idnumObj, labelName).toString());
                Label.setPadding(0, 0, 2, 0);
                companyIDContainer.addElement(Label);
                SimpleTextBox Value = new SimpleTextBox(font, fontSize, 0, 0, value,
                        CompanyInfoBoxPayslip.idTag(idName));
                Value.setPadding(0, 0, 3, 0);
                companyIDContainer.addElement(Value);
            }
        }
        this.idNames = shownIdNames.toArray(new String[0]);

        return companyIDContainer;
    }

    // The value of an ID number. The RCS line shows the Siren number (Cid).
    private String idValue(String idName) throws Exception {
        return model.callviaName(idnumObj, "get" + (idName.equals("Rcs") ? "Cid" : idName) + "Value").toString();
    }

    public VerticalContainer concatContainersVertically(ElementBox[] parts) throws Exception {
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

    public String[] getIdNames() {
        return idNames;
    }
}
