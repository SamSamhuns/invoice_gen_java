package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class InvoiceDate {

    private String labelInvoice;
    private String valueInvoice;
    private String labelOrder;
    private String valueOrder;
    private String labelShipping;
    private String valueShipping;
    private String labelPayment;
    private String valuePayment;
    private String labelPaymentDue;
    private String valuePaymentDue;

    public InvoiceDate(String labelInvoice, String valueInvoice,
            String labelOrder, String valueOrder,
            String labelShipping, String valueShipping,
            String labelPayment, String valuePayment,
            String labelPaymentDue, String valuePaymentDue) {
        this.labelInvoice = labelInvoice;
        this.valueInvoice = valueInvoice;
        this.labelOrder = labelOrder;
        this.valueOrder = valueOrder;
        this.labelShipping = labelShipping;
        this.valueShipping = valueShipping;
        this.labelPayment = labelPayment;
        this.valuePayment = valuePayment;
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

    public void setLabelOrder(String labelOrder) {
        this.labelOrder = labelOrder;
    }

    public String getValueOrder() {
        return valueOrder;
    }

    public void setValueOrder(String valueOrder) {
        this.valueOrder = valueOrder;
    }

    public String getLabelShipping() {
        return labelShipping;
    }

    public void setLabelShipping(String labelShipping) {
        this.labelShipping = labelShipping;
    }

    public String getValueShipping() {
        return valueShipping;
    }

    public void setValueShipping(String valueShipping) {
        this.valueShipping = valueShipping;
    }

    public String getLabelPayment() {
        return labelPayment;
    }

    public void setLabelPayment(String labelPayment) {
        this.labelPayment = labelPayment;
    }

    public String getValuePayment() {
        return valuePayment;
    }

    public void setValuePayment(String valuePayment) {
        this.valuePayment = valuePayment;
    }

    public String getLabelPaymentDue() {
        return labelPaymentDue;
    }

    public void setLabelPaymentDue(String labelPaymentDue) {
        this.labelPaymentDue = labelPaymentDue;
    }

    public String getValuePaymentDue() {
        return valuePaymentDue;
    }

    public void setValuePaymentDue(String valuePaymentDue) {
        this.valuePaymentDue = valuePaymentDue;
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
                ", labelPayment='" + labelPayment + '\'' +
                ", valuePayment='" + valuePayment + '\'' +
                ", labelPaymentDue='" + labelPaymentDue + '\'' +
                ", valuePaymentDue='" + valuePaymentDue + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<InvoiceDate> {

        private static final long from = 942493200; // from Nov 13, 1999
        private static final Map<DateTimeFormatter, String> dataFormats = new LinkedHashMap<>();
        private static final Map<String, String> labelsInvoice = new LinkedHashMap<>();
        private static final Map<String, String> labelsOrder = new LinkedHashMap<>();
        private static final Map<String, String> labelsShipping = new LinkedHashMap<>();
        private static final Map<String, String> labelsPayment = new LinkedHashMap<>();
        private static final Map<String, String> labelsPaymentDue = new LinkedHashMap<>();
        static {
            dataFormats.put(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH), "en");
            dataFormats.put(DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.ENGLISH), "en");
            dataFormats.put(DateTimeFormatter.ofPattern("dd/MM/yy", Locale.ENGLISH), "en");
            dataFormats.put(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH), "en");
            dataFormats.put(DateTimeFormatter.ofPattern("yyyy, MMM d", Locale.ENGLISH), "en");
            dataFormats.put(DateTimeFormatter.ofPattern("yyyy, d MMM", Locale.ENGLISH), "en");

            // dataFormats.put(DateTimeFormatter.ofPattern("dd/MM/yy", Locale.FRENCH), "fr");
            dataFormats.put(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH), "fr");
        }
        static {
            labelsInvoice.put("Du", "fr");
            labelsInvoice.put("Date de la facture", "fr");

            labelsInvoice.put("Invoice Date", "en");
            labelsInvoice.put("Date", "en");
            labelsInvoice.put("Dated", "en");
        }
        static {
            labelsOrder.put("Commandé le", "fr");
            labelsOrder.put("Date de commande", "fr");

            labelsOrder.put("Order date", "en");
            labelsOrder.put("Purchase date", "en");
            labelsOrder.put("Date of Order", "en");
            labelsOrder.put("Date of Purchase", "en");
            labelsOrder.put("Purchased On", "en");
        }
        static {
            labelsShipping.put("Expédié le", "fr");
            labelsShipping.put("Date d'expédition", "fr");

            labelsShipping.put("Shipping date", "en");
            labelsShipping.put("Shipment date", "en");
            labelsShipping.put("Date of Shipment", "en");
            labelsShipping.put("Shipped On", "en");
        }
        static {
            labelsPayment.put("Payé le", "fr");
            labelsPayment.put("Date de paiement", "fr");

            labelsPayment.put("Payment date", "en");
            labelsPayment.put("Date of Payment", "en");
            labelsPayment.put("Paid On", "en");
        }
        static {
            labelsPaymentDue.put("Payé le", "fr");
            labelsPaymentDue.put("Date de paiement", "fr");

            labelsPaymentDue.put("Payment Due Date", "en");
            labelsPaymentDue.put("Payment Deadline", "en");
            labelsPaymentDue.put("Payment Due On", "en");
            labelsPaymentDue.put("Payment Due", "en");
            labelsPaymentDue.put("Pay By", "en");
            labelsPaymentDue.put("Due Date", "en");
        }

        @Override
        public InvoiceDate generate(GenerationContext ctx) {
            long seconds = ctx.getRandom().nextInt((int) (ctx.getNow().toEpochSecond() - from)) + from;
            ctx.setDate(seconds * 1000);
            List<DateTimeFormatter> filteredFormats = dataFormats.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            List<String> filteredLabels = labelsInvoice.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> filteredLabelsOrder = labelsOrder.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> filteredLabelsShipping = labelsShipping.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> filteredLabelsPayment = labelsPayment.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> filteredLabelsPaymentDue = labelsPaymentDue.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            LocalDate invoiceDate = Instant.ofEpochSecond(seconds).atZone(ctx.getNow().getZone()).toLocalDate();
            LocalDate shippingDate = invoiceDate;

            int addedDays = 2 + ctx.getRandom().nextInt(30);
            LocalDate paymentDueDate = invoiceDate.plusDays(addedDays);

            LocalDate orderDate = paymentDueDate.minusDays(addedDays + 2 + ctx.getRandom().nextInt(30));
            LocalDate paymentDate = orderDate;
            return new InvoiceDate(
                    filteredLabels.get(ctx.getRandom().nextInt(filteredLabels.size())),
                    filteredFormats.get(ctx.getRandom().nextInt(filteredFormats.size())).format(invoiceDate),
                    filteredLabelsOrder.get(ctx.getRandom().nextInt(filteredLabelsOrder.size())),
                    filteredFormats.get(ctx.getRandom().nextInt(filteredFormats.size())).format(orderDate),
                    filteredLabelsShipping.get(ctx.getRandom().nextInt(filteredLabelsShipping.size())),
                    filteredFormats.get(ctx.getRandom().nextInt(filteredFormats.size())).format(shippingDate),
                    filteredLabelsPayment.get(ctx.getRandom().nextInt(filteredLabelsPayment.size())),
                    filteredFormats.get(ctx.getRandom().nextInt(filteredFormats.size())).format(paymentDate),
                    filteredLabelsPaymentDue.get(ctx.getRandom().nextInt(filteredLabelsPaymentDue.size())),
                    filteredFormats.get(ctx.getRandom().nextInt(filteredFormats.size())).format(paymentDueDate));
        }

    }

}
