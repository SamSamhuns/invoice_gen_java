package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class PayslipDate {
    private String label;
    private String value;
    private String labelStart;
    private String valueStart;
    private String labelEnd;
    private String valueEnd;
    private String labelPayment;
    private String valuePayment;

    public PayslipDate(String label, String value, String labelStart, String valueStart, String labelEnd,
            String valueEnd, String labelPayment, String valuePayment) {
        this.label = label;
        this.value = value;
        this.labelStart = labelStart;
        this.valueStart = valueStart;
        this.labelEnd = labelEnd;
        this.valueEnd = valueEnd;
        this.labelPayment = labelPayment;
        this.valuePayment = valuePayment;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getLabelStart() {
        return labelStart;
    }

    public void setLabelStart(String labelStart) {
        this.labelStart = labelStart;
    }

    public String getValueStart() {
        return valueStart;
    }

    public void setValueStart(String valueStart) {
        this.valueStart = valueStart;
    }

    public String getLabelEnd() {
        return labelEnd;
    }

    public void setLabelEnd(String labelEnd) {
        this.labelEnd = labelEnd;
    }

    public String getValueEnd() {
        return valueEnd;
    }

    public void setValueEnd(String valueEnd) {
        this.valueEnd = valueEnd;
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

    @Override
    public String toString() {
        return "PayslipDate{" +
                "label='" + label + '\'' +
                ", value='" + value + '\'' +
                ", labelStart='" + labelStart + '\'' +
                ", valueStart='" + valueStart + '\'' +
                ", labelEnd='" + labelEnd + '\'' +
                ", valueEnd='" + valueEnd + '\'' +
                ", labelPayment='" + labelPayment + '\'' +
                ", valuePayment='" + valuePayment + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<PayslipDate> {

        private static final long from = 1483228800; // 252493200

        private static final DateTimeFormatter formatsPeriod = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
        private static final Map<DateTimeFormatter, String> formatsDate = new LinkedHashMap<>();
        private static final Map<String, String> labels = new LinkedHashMap<>();
        private static final Map<String, String> labelsStart = new LinkedHashMap<>();
        private static final Map<String, String> labelsEnd = new LinkedHashMap<>();
        private static final Map<String, String> labelsPayment = new LinkedHashMap<>();
        static {
            formatsDate.put(DateTimeFormatter.ofPattern("dd/MM/yy", Locale.FRENCH), "fr");
            formatsDate.put(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH), "fr");

            formatsDate.put(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH), "en");
            formatsDate.put(DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.ENGLISH), "en");
        }
        static {
            labels.put("Période", "fr");

            labels.put("Period", "en");
        }
        static {
            labelsStart.put("Du", "fr");
            labelsStart.put("Début de période", "fr");

            labelsStart.put("Start date", "en");
        }
        static {
            labelsEnd.put("Au", "fr");
            labelsEnd.put("Fin de période", "fr");

            labelsEnd.put("End date", "en");
        }
        static {
            labelsPayment.put("Date de paiement", "fr");
            labelsPayment.put("Paiement le", "fr");

            labelsPayment.put("Payment date", "en");
        }

        @Override
        public PayslipDate generate(GenerationContext ctx) {
            long seconds = ctx.getRandom().nextInt((int) (ctx.getNow().toEpochSecond() - from)) + from;
            ctx.setDate(seconds * 1000);
            List<DateTimeFormatter> localizedFormats = formatsDate.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            int idxF = ctx.getRandom().nextInt(localizedFormats.size());

            List<String> localizedLabels = labels.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localizedLabelsStart = labelsStart.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localizedLabelsEnd = labelsEnd.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localizedLabelsPayment = labelsPayment.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            int idxL = ctx.getRandom().nextInt(localizedLabels.size());
            int idxLS = ctx.getRandom().nextInt(localizedLabelsStart.size());
            int idxLP = ctx.getRandom().nextInt(localizedLabelsPayment.size());

            LocalDate payslipDate = Instant.ofEpochSecond(seconds).atZone(ctx.getNow().getZone()).toLocalDate();
            LocalDate startDate = payslipDate.withDayOfMonth(1);
            LocalDate endDate = payslipDate.with(TemporalAdjusters.lastDayOfMonth());

            return new PayslipDate(localizedLabels.get(idxL), formatsPeriod.format(payslipDate),
                    localizedLabelsStart.get(idxLS), localizedFormats.get(idxF).format(startDate),
                    localizedLabelsEnd.get(idxLS), localizedFormats.get(idxF).format(endDate),
                    localizedLabelsPayment.get(idxLP), localizedFormats.get(idxF).format(endDate));
        }

    }
}
