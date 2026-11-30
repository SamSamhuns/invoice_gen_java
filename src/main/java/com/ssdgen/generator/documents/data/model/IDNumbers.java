package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.helper.HelperRegex;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class IDNumbers {

    // specific to french invoices
    private final String cidLabel; // Company ID (like Siren Number)
    private final String cidValue;
    private final String siretLabel; // Particular to french invoice
    private final String siretValue; // 14 digits unique company center id Siren + Nic(5 digits)
    private final String toaLabel; // Type of activity eg: APE code / NAF Code for an enterprise
    private final String toaValue;
    // for all invoices
    private String vatLabel;
    private String vatValue;

    public IDNumbers(String vatValue, String vatLabel,
            String cidValue, String cidLabel,
            String siretValue, String siretLabel,
            String toaValue, String toaLabel) {
        this.vatValue = vatValue;
        this.vatLabel = vatLabel;
        this.cidLabel = cidLabel;
        this.cidValue = cidValue;
        this.siretLabel = siretLabel;
        this.siretValue = siretValue;
        this.toaLabel = toaLabel;
        this.toaValue = toaValue;
    }

    public String getVatLabel() {
        return vatLabel;
    }

    public void setLabel(String vatLabel) {
        this.vatLabel = vatLabel;
    }

    public String getVatValue() {
        return vatValue;
    }

    public void setVatValue(String vatValue) {
        this.vatValue = vatValue;
    }

    public String getCidValue() {
        return cidValue;
    }

    public String getCidLabel() {
        return cidLabel;
    }

    public String getSiretValue() {
        return siretValue;
    }

    public String getSiretLabel() {
        return siretLabel;
    }

    public String getToaValue() {
        return toaValue;
    }

    public String getToaLabel() {
        return toaLabel;
    }

    @Override
    public String toString() {
        return "IDNumbers{" +
                "vatValue='" + vatValue + '\'' +
                ", vatLabel='" + vatLabel + '\'' +
                ", cidValue='" + cidValue + '\'' +
                ", cidLabel='" + cidLabel + '\'' +
                ", siretValue='" + siretValue + '\'' +
                ", siretLabel='" + siretLabel + '\'' +
                ", toaValue='" + toaValue + '\'' +
                ", toaLabel='" + toaLabel + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<IDNumbers> {

        // One APE code (type of activity) on each line
        private static final String apeCodesFile = "common/apecodes.txt";
        private static final Supplier<List<String>> apeCodes = HelperCommon.loadOnce(() -> HelperCommon.requireRows(
                new String(HelperCommon.readResource(apeCodesFile), StandardCharsets.UTF_8).lines().toList(),
                apeCodesFile));

        // specific to french invoices
        private static final Map<String, List<String>> siretLabels = Map.of(
                "fr", List.of("Siret", "N° Siret"),
                "en", List.of("Siret"));
        // specific to french invoices
        private static final Map<String, List<String>> toaLabels = Map.of(
                "fr", List.of("Code APE", "NAF", "N\\.A\\.F\\."),
                "en", List.of("APE", "NAF"));
        // specific to french invoices
        private static final Map<String, List<String>> cidLabels = Map.of(
                "fr", List.of("Siren", "N° Siren"),
                "en", List.of("Siren"));
        private static final Map<String, List<String>> vatLabels = Map.of(
                "fr", List.of("Numéro de TVA", "N° TVA Intracommunautaire", "TVA intracommunautaire",
                        "N° intracommunautaire", "TVA Intracomm\\.", "No identif\\. Intracomm\\.",
                        "N° Identification TVA", "TVA numéro ", "N° TVA Intracom", "N° TVA"),
                "en", List.of("(Tax|TAX|Vat|VAT|TRN|TIN) (No\\.|No|Number)"));
        private static final Map<String, List<String>> vatValues = Map.of(
                "AE_en", List.of("[0-9]{15}", "[0-9]{10}", "100[0-9]{13}", "UAE[0-9]{14}"),
                "US", List.of("[0-9]{10}"),
                "FR", List.of("FR[0-9]{8}"),
                "LU", List.of("LU[0-9]{8}"),
                "UK", List.of("GB[0-9]{9}", "GB[0-9]{9} [0-9]{3}", "GB[0-9]{3} [0-9]{4} [0-9]{2}"),
                "BE", List.of("BE[0-9]{10}"));

        @Override
        public IDNumbers generate(GenerationContext ctx) {

            String cidValue = "", siretValue = "", vatValue = "", toaValue = "";
            if ("FR" != ctx.getCountry().intern()) {
                vatValue = HelperRegex.generate(ctx.pick(vatValues.get(ctx.getCountry())), ctx.getRandom());
            } else {
                // French Specific System
                String space = "";
                int random_space = ctx.getRandom().nextInt(2);
                if (random_space == 1) {
                    space = " ";
                }

                cidValue = HelperRegex.generate("[0-9]{9}", ctx.getRandom()); // For Siren Number
                int siren = Integer.parseInt(cidValue);
                String[] cidVal = cidValue.split("(?<=\\G...)"); // For breaking string at every 3rd position
                cidValue = cidVal[0] + space + cidVal[1] + space + cidVal[2];

                siretValue = cidValue + space + HelperRegex.generate("[0-9]{5}", ctx.getRandom());

                int key = (12 + 3 * (siren % 97)) % 97; // To calculate key for VAT from SIREN
                vatValue = "FR" + space + key + space + cidValue; // VAT number

                List<String> codes = apeCodes.get();
                toaValue = codes.get(ctx.getRandom().nextInt(codes.size()));
            }

            String vatLabel = HelperRegex.generate(ctx.pick(vatLabels.get(ctx.getLanguage())), ctx.getRandom());
            String cidLabel = HelperRegex.generate(ctx.pick(cidLabels.get(ctx.getLanguage())), ctx.getRandom());
            String siretLabel = HelperRegex.generate(ctx.pick(siretLabels.get(ctx.getLanguage())), ctx.getRandom());
            String toaLabel = HelperRegex.generate(ctx.pick(toaLabels.get(ctx.getLanguage())), ctx.getRandom());

            return new IDNumbers(vatValue, vatLabel, cidValue, cidLabel, siretValue, siretLabel, toaValue, toaLabel);
        }
    }
}
