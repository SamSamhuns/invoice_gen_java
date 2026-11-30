package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperRegex;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class InvoiceNumber {

    private String labelInvoice;
    private String valueInvoice;
    private String labelOrder;
    private String valueOrder;
    private String labelClient;
    private String valueClient;
    private String valueBarcode;

    public InvoiceNumber(String labelInvoice, String valueInvoice, String labelOrder, String valueOrder,
            String labelClient, String valueClient, String valueBarcode) {
        this.labelInvoice = labelInvoice;
        this.valueInvoice = valueInvoice;
        this.labelOrder = labelOrder;
        this.valueOrder = valueOrder;
        this.labelClient = labelClient;
        this.valueClient = valueClient;
        this.valueBarcode = valueBarcode;
    }

    public String getLabelInvoice() {
        return labelInvoice;
    }

    public void setLabelInvoice(String labelInvoice) {
        this.labelInvoice = labelInvoice;
    }

    public String getValueInvoice() {
        return valueInvoice;
    }

    public void setValueInvoice(String valueInvoice) {
        this.valueInvoice = valueInvoice;
    }

    public String getLabelOrder() {
        return labelOrder;
    }

    public void setLabelOrder(String labelOrder) {
        this.labelOrder = labelOrder;
    }

    public String getValueOrder() {
        return valueOrder;
    }

    public void setValueOrder(String valueOrder) {
        this.valueOrder = valueOrder;
    }

    public String getLabelClient() {
        return labelClient;
    }

    public void setLabelClient(String labelClient) {
        this.labelClient = labelClient;
    }

    public String getValueClient() {
        return valueClient;
    }

    public void setValueClient(String valueClient) {
        this.valueClient = valueClient;
    }

    public String getValueBarcode() {
        return valueBarcode;
    }

    public void setValueBarcode(String valueBarcode) {
        this.valueBarcode = valueBarcode;
    }

    @Override
    public String toString() {
        return "InvoiceNumber{" +
                "labelInvoice='" + labelInvoice + '\'' +
                ", valueInvoice='" + valueInvoice + '\'' +
                ", labelOrder='" + labelOrder + '\'' +
                ", valueOrder='" + valueOrder + '\'' +
                ", labelClient='" + labelClient + '\'' +
                ", valueClient='" + valueClient + '\'' +
                ", valueBarcode='" + valueBarcode + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<InvoiceNumber> {

        private static final List<String> valuesInvoice = new ArrayList<>();
        private static final List<String> valuesOrder = new ArrayList<>();
        private static final List<String> valuesClient = new ArrayList<>();
        private static final List<String> valuesBarcode = new ArrayList<>();
        static {
            valuesInvoice.add("[A-D][H-N]-[A-Z]{2}-[0-9]{6}-[0-9]{2}");
            valuesInvoice.add("[0-9]{3}-[0-9]{5}-1[0-9]{4}");
            valuesInvoice.add("1[0-9]{6}");
            valuesInvoice.add("[3-7][0-9]{7}");
            valuesInvoice.add("[4-9][0-9]{9}");
            valuesInvoice.add("FV201[0-7]00[0-9]{4}");
            valuesInvoice.add("00[0-9]{5}");
            valuesInvoice.add("FC500[0-9]{3}");
            valuesInvoice.add("INV-[0-9]{4}");
            valuesInvoice.add("[0-9]{4}-7[0-9]{5}");
        }
        static {
            valuesOrder.add("[A-D][H-N]-[A-Z]{2}-[0-9]{2}-[0-9]{2}");
            valuesOrder.add("[0-9]{3}-[0-9]{4}");
            valuesOrder.add("2[0-9]{6}");
            valuesOrder.add("[1-2][0-9]{6}");
            valuesOrder.add("[4-9][0-9]{3}");
            valuesOrder.add("CD201[0-7]00[0-9]{5}");
            valuesOrder.add("99[0-9]{5}");
            valuesOrder.add("CM5[0-9]{3}");
            valuesOrder.add("COM-[0-9]{5}");
            valuesOrder.add("[0-9]{3}-9[0-9]{2}");
        }
        static {
            valuesClient.add("[A-D][H-N]-[A-Z]{2}-[0-9]{3}-[0-9]{2}");
            valuesClient.add("[0-9]{3}-[0-9]{3}-1[0-9]{2}");
            valuesClient.add("7[0-9]{4}");
            valuesClient.add("[1-2][0-9]{4}");
            valuesClient.add("[4-9][0-9]{4}");
            valuesClient.add("CL10[0-7]00[0-9]{2}");
            valuesClient.add("00[0-9]{4}");
            valuesClient.add("CL55[0-9]{3}");
            valuesClient.add("CL-[0-9]{4}");
            valuesClient.add("[0-9]{3}-0[0-9]{3}");
        }
        static {
            valuesBarcode.add("[0-9]{12}");
        }
        private static final Map<String, List<String>> labelsInvoice = Map.of(
                "en", List.of("Invoice Number", "Invoice No.", "Invoice ID", "Invoice Reference", "Tax Invoice Number",
                        "Tax Invoice No.", "Tax Invoice ID", "Tax Invoice Reference", "Tax Inv. No.",
                        "Tax Inv. Reference"),
                "fr", List.of("Numéro de facture", "N° facture", "N° de facture", "FACTURE N°", "Facture n°",
                        "Facture-n°", "FACTURE No", "Référence de la facture"));
        private static final Map<String, List<String>> labelsOrder = Map.of(
                "en", List.of("Order Number", "Order No.", "Order ID", "Order Reference", "Purchase Order No", "PO No",
                        "LPO No", "L.P.O."),
                "fr", List.of("Numéro de commande", "N° commande", "N° de commande", "COMMANDE N°", "Commande n°",
                        "Commande-n°", "COMMANDE No", "Référence de la commande"));
        private static final Map<String, List<String>> labelsClient = Map.of(
                "en", List.of("Client Number", "Client No.", "Client ID", "Client Reference", "Client Ref", "Ref"),
                "fr", List.of("Numéro de client", "N° client", "N° de client", "CLIENT N°", "Client n°", "Client-n°",
                        "CLIENT No", "Référence de client"));

        @Override
        public InvoiceNumber generate(GenerationContext ctx) {

            String generatedInvoiceFmt = HelperRegex.generate(
                    valuesInvoice.get(ctx.getRandom().nextInt(valuesInvoice.size())), ctx.getRandom());
            String generatedOrderFmt = HelperRegex.generate(
                    valuesOrder.get(ctx.getRandom().nextInt(valuesOrder.size())), ctx.getRandom());
            String generatedClientFmt = HelperRegex.generate(
                    valuesClient.get(ctx.getRandom().nextInt(valuesClient.size())), ctx.getRandom());
            String generatedBarcodeFmt = withEan13CheckDigit(HelperRegex.generate(
                    valuesBarcode.get(ctx.getRandom().nextInt(valuesBarcode.size())), ctx.getRandom()));

            return new InvoiceNumber(ctx.pick(labelsInvoice.get(ctx.getLanguage())),
                    generatedInvoiceFmt,
                    ctx.pick(labelsOrder.get(ctx.getLanguage())),
                    generatedOrderFmt,
                    ctx.pick(labelsClient.get(ctx.getLanguage())),
                    generatedClientFmt,
                    generatedBarcodeFmt);
        }
    }

    /**
     * Adds the EAN-13 check digit to 12 digits. The barcode image, the printed digits and the annotations use the
     * 13 digits.
     */
    public static String withEan13CheckDigit(String digits) {
        int sum = 0;
        for (int i = 0; i < digits.length(); i++) {
            int digit = digits.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : 3 * digit;
        }
        return digits + (10 - sum % 10) % 10;
    }
}
