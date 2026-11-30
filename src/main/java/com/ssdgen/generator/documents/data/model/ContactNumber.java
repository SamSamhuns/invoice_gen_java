package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperRegex;

import java.util.List;
import java.util.Map;

public class ContactNumber {

    private String phoneLabel;
    private String phoneValue;
    private String faxLabel;
    private String faxValue;

    public ContactNumber(String phoneLabel, String phoneValue, String faxLabel, String faxValue) {
        this.phoneLabel = phoneLabel;
        this.phoneValue = phoneValue;
        this.faxLabel = faxLabel;
        this.faxValue = faxValue;
    }

    public String getPhoneLabel() {
        return phoneLabel;
    }

    public void setPhoneLabel(String phoneLabel) {
        this.phoneLabel = phoneLabel;
    }

    public String getPhoneValue() {
        return phoneValue;
    }

    public void setPhoneValue(String phoneValue) {
        this.phoneValue = phoneValue;
    }

    public String getFaxLabel() {
        return faxLabel;
    }

    public void setFaxLabel(String faxLabel) {
        this.faxLabel = faxLabel;
    }

    public String getFaxValue() {
        return faxValue;
    }

    public void setFaxValue(String faxValue) {
        this.faxValue = faxValue;
    }

    @Override
    public String toString() {
        return "ContactNumber{" +
                "phoneLabel='" + phoneLabel + '\'' +
                ", phoneValue='" + phoneValue + '\'' +
                "faxLabel='" + faxLabel + '\'' +
                ", faxValue='" + faxValue + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<ContactNumber> {

        private static final Map<String, List<String>> phoneFormats = Map.of(
                "FR", List.of("0[0-9]{1}[.][0-9]{2}[.][0-9]{2}[.]", "0[0-9]{1}[-][0-9]{2}[-][0-9]{2}[-]",
                        "[+]33 [(]0[)] [0-9]{3} [0-9]{3} ", "[+]33 [(]0[)] [0-9]{1} [0-9]{2} [0-9]{2} "),
                "US_west", List.of("[+]1 [(]0[)] [0-9]{1} [0-9]{2} [0-9]{2} "),
                "AE_en", List.of("[+]971 [(]0[)] [0-9]{2} [0-9]{3} [0-9]{4} ",
                        "[+]971 0[0-9]{2} [0-9]{3} [0-9]{4} "));
        private static final Map<String, List<String>> faxFormats = Map.of(
                "FR", List.of("[0-9]{2}[.][0-9]{2}", "[0-9]{2}[-][0-9]{2}", "[0-9]{3}", "[0-9]{2} [0-9]{2}"),
                "US_west", List.of("[0-9]{2} [0-9]{2}"),
                "AE_en", List.of("[0-9]{5} [0-9]{4}"));
        private static final Map<String, List<String>> phoneLabels = Map.of(
                "fr", List.of("Tel", "Téléphone", "Numéro de Tel"),
                "en", List.of("Tel", "Phone", "Telephone", "Phone No", "Phone Number"));
        private static final Map<String, List<String>> faxLabels = Map.of(
                "fr", List.of("Fax", "Télécopie", "Numéro de Fax"),
                "en", List.of("Fax", "Fax No", "Fax Number"));

        @Override
        public ContactNumber generate(GenerationContext ctx) {
            String phoneFormat = ctx.pick(phoneFormats.get(ctx.getCountry()));
            String faxFormat = ctx.pick(faxFormats.get(ctx.getCountry()));
            String phoneNumber = HelperRegex.generate(phoneFormat, ctx.getRandom());
            String faxNumber = HelperRegex.generate(faxFormat, ctx.getRandom());
            String phoneLabel = ctx.pick(phoneLabels.get(ctx.getLanguage()));
            String faxLabel = ctx.pick(faxLabels.get(ctx.getLanguage()));
            return new ContactNumber(phoneLabel, phoneNumber, faxLabel, faxNumber);
        }
    }

}
