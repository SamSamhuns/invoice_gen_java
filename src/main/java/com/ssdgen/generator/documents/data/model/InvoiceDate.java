package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class InvoiceDate {

    private String labelInvoice;
    private String valueInvoice;
    private String labelOrder;
    private String valueOrder;
    private String labelShipping;
    private String valueShipping;
    private String labelPaymentDue;
    private String valuePaymentDue;

    public InvoiceDate(String labelInvoice, String valueInvoice,
            String labelOrder, String valueOrder,
            String labelShipping, String valueShipping,
            String labelPaymentDue, String valuePaymentDue) {
        this.labelInvoice = labelInvoice;
        this.valueInvoice = valueInvoice;
        this.labelOrder = labelOrder;
        this.valueOrder = valueOrder;
        this.labelShipping = labelShipping;
        this.valueShipping = valueShipping;
        this.labelPaymentDue = labelPaymentDue;
        this.valuePaymentDue = valuePaymentDue;
    }

    public String getValueInvoice() {
        return valueInvoice;
    }

    public void setValueInvoice(String valueInvoice) {
        this.valueInvoice = valueInvoice;
    }

    public String getLabelInvoice() {
        return labelInvoice;
    }

    public void setLabelInvoice(String labelInvoice) {
        this.labelInvoice = labelInvoice;
    }

    public String getLabelOrder() {
        return labelOrder;
    }

    public String getValueOrder() {
        return valueOrder;
    }

    public String getLabelShipping() {
        return labelShipping;
    }

    public String getValueShipping() {
        return valueShipping;
    }

    public String getLabelPaymentDue() {
        return labelPaymentDue;
    }

    public String getValuePaymentDue() {
        return valuePaymentDue;
    }

    @Override
    public String toString() {
        return "InvoiceDate{" +
                "labelInvoice='" + labelInvoice + '\'' +
                ", valueInvoice='" + valueInvoice + '\'' +
                ", labelOrder='" + labelOrder + '\'' +
                ", valueOrder='" + valueOrder + '\'' +
                ", labelShipping='" + labelShipping + '\'' +
                ", valueShipping='" + valueShipping + '\'' +
                ", labelPaymentDue='" + labelPaymentDue + '\'' +
                ", valuePaymentDue='" + valuePaymentDue + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<InvoiceDate> {

        private static final long from = 942493200; // from Nov 13, 1999
        private static final Map<String, List<DateTimeFormatter>> dataFormats = Map.of(
                "en", List.of(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH),
                        DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.ENGLISH),
                        DateTimeFormatter.ofPattern("dd/MM/yy", Locale.ENGLISH),
                        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH),
                        DateTimeFormatter.ofPattern("yyyy, MMM d", Locale.ENGLISH),
                        DateTimeFormatter.ofPattern("yyyy, d MMM", Locale.ENGLISH)),
                "fr", List.of(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH)));
        private static final Map<String, List<String>> labelsInvoice = Map.of(
                "fr", List.of("Du", "Date de la facture"),
                "en", List.of("Invoice Date", "Date", "Dated"));
        private static final Map<String, List<String>> labelsOrder = Map.of(
                "fr", List.of("Commandé le", "Date de commande"),
                "en", List.of("Order date", "Purchase date", "Date of Order", "Date of Purchase", "Purchased On"));
        private static final Map<String, List<String>> labelsShipping = Map.of(
                "fr", List.of("Expédié le", "Date d'expédition"),
                "en", List.of("Shipping date", "Shipment date", "Date of Shipment", "Shipped On"));
        private static final Map<String, List<String>> labelsPaymentDue = Map.of(
                "fr", List.of("Payé le", "Date de paiement"),
                "en", List.of("Payment Due Date", "Payment Deadline", "Payment Due On", "Payment Due", "Pay By",
                        "Due Date"));

        @Override
        public InvoiceDate generate(GenerationContext ctx) {
            long seconds = ctx.getRandom().nextInt((int) (ctx.getNow().toEpochSecond() - from)) + from;
            String language = ctx.getLanguage();
            List<DateTimeFormatter> formats = dataFormats.get(language);

            LocalDate invoiceDate = Instant.ofEpochSecond(seconds).atZone(ctx.getNow().getZone()).toLocalDate();
            LocalDate shippingDate = invoiceDate;

            int addedDays = 2 + ctx.getRandom().nextInt(30);
            LocalDate paymentDueDate = invoiceDate.plusDays(addedDays);

            LocalDate orderDate = paymentDueDate.minusDays(addedDays + 2 + ctx.getRandom().nextInt(30));
            return new InvoiceDate(
                    ctx.pick(labelsInvoice.get(language)),
                    ctx.pick(formats).format(invoiceDate),
                    ctx.pick(labelsOrder.get(language)),
                    ctx.pick(formats).format(orderDate),
                    ctx.pick(labelsShipping.get(language)),
                    ctx.pick(formats).format(shippingDate),
                    ctx.pick(labelsPaymentDue.get(language)),
                    ctx.pick(formats).format(paymentDueDate));
        }

    }

}
