package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReceiptDate {

    private String label;
    private String value;
    private String time;
    private final String timeLabel;
    private final String printedDateLabel;

    public ReceiptDate(String label, String timeLabel, String printedDateLabel, String value, String time) {
        this.label = label;
        this.value = value;
        this.time = time;
        this.timeLabel = timeLabel;
        this.printedDateLabel = printedDateLabel;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getTimeLabel() {
        return timeLabel;
    }

    public String getprintedDateLabel() {
        return printedDateLabel;
    }

    @Override
    public String toString() {
        return "ReceiptDate{" +
                "label='" + label + '\'' +
                ", value='" + value + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<ReceiptDate> {

        private static final long from = 252493200;
        // No pattern ends with a space, because the JSON has the date text (DATA-1)
        private static final Map<String, List<DateTimeFormatter>> formatsDate = Map.of(
                "fr", List.of(DateTimeFormatter.ofPattern("dd/MM/yy", Locale.FRENCH),
                        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH)),
                "en", List.of(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH),
                        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH),
                        DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.ENGLISH)));
        private static final Map<String, List<DateTimeFormatter>> formatsTime = Map.of(
                "fr", List.of(DateTimeFormatter.ofPattern("HH:mm:ss", Locale.FRENCH),
                        DateTimeFormatter.ofPattern("HH:mm", Locale.FRENCH)),
                "en", List.of(DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH),
                        DateTimeFormatter.ofPattern("HH:mm:ss ", Locale.ENGLISH)));
        private static final Map<String, List<String>> labels = Map.of(
                "fr", List.of("Date de la facture", "Du"),
                "en", List.of("Receipt Date", "Date", "Dated"));
        private static final Map<String, List<String>> labelsOrder = Map.of(
                "fr", List.of("Commandé le", "Date de commande"),
                "en", List.of("Order date"));
        private static final Map<String, List<String>> labelsShipping = Map.of(
                "fr", List.of("Expédié le", "Date d'expédition"),
                "en", List.of("Expedition date"));
        private static final Map<String, List<String>> labelsPayment = Map.of(
                "fr", List.of("Payé le", "Date de paiement"),
                "en", List.of("Purchase date"));
        private static final Map<String, List<String>> labelsTime = Map.of(
                "fr", List.of("Heure"),
                "en", List.of("Time"));
        private static final Map<String, List<String>> labelsPrintedDate = Map.of(
                "fr", List.of("Imprimé le"),
                "en", List.of("Printed Date", "PRN ON", "Printed on"));

        @Override
        public ReceiptDate generate(GenerationContext ctx) {
            long seconds = ctx.getRandom().nextInt((int) (ctx.getNow().toEpochSecond() - from)) + from;
            ctx.setDate(seconds * 1000);
            String language = ctx.getLanguage();
            DateTimeFormatter format = ctx.pick(formatsDate.get(language));
            DateTimeFormatter formatTime = ctx.pick(formatsTime.get(language));
            String label = ctx.pick(labels.get(language));
            int idxLC = ctx.getRandom().nextInt(labelsOrder.get(language).size());
            int idxLE = ctx.getRandom().nextInt(labelsShipping.get(language).size());
            int idxLP = ctx.getRandom().nextInt(labelsPayment.get(language).size());
            String labelTime = ctx.pick(labelsTime.get(language));
            String labelPrintedDate = ctx.pick(labelsPrintedDate.get(language));
            ZonedDateTime invoiceDate = Instant.ofEpochSecond(seconds).atZone(ctx.getNow().getZone());
            return new ReceiptDate(label, labelTime, labelPrintedDate, format.format(invoiceDate),
                    formatTime.format(invoiceDate));
        }

    }

}
