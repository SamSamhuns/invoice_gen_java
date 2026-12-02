package com.ssdgen.generator.documents.data.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.model.ProductContainer.Generator.NameStyle;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.ssdgen.generator.documents.data.model.ProductContainer.Generator.styledName;
import static com.ssdgen.generator.documents.data.model.ProductReceiptContainer.Generator.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;

/**
 * Regression tests for values that the model makes: the number of products, the SWIFT codes, the date formats, the
 * client names, the amounts of invoices and receipts, the payslip salary and its overtime rate, the language of the
 * receipt labels and products, the labels that two languages share, and the labels of each receipt list. The tests
 * that use the resource bundle are skipped without it.
 */
public class ModelValuesTest {

    private static final ZonedDateTime NOW = ZonedDateTime.of(2026, 11, 29, 12, 0, 0, 0, ZoneOffset.UTC);

    // In the last days of December, the week-based year is the next year
    private static final LocalDateTime SAMPLE = LocalDateTime.of(2019, 12, 30, 15, 4, 5);

    @Test
    public void productCountIsUniformFromOneToTheMaximum() {
        requireBundle();
        int draws = 6000;
        int[] invoiceCounts = new int[8];
        int[] receiptCounts = new int[8];
        for (int seed = 0; seed < draws; seed++) {
            ProductContainer invoice = new ProductContainer.Generator().generate(GenerationContext.generate(seed, NOW));
            invoiceCounts[invoice.getProducts().size() - (invoice.getShippingCostAvailable() ? 1 : 0)]++;
            ProductReceiptContainer receipt = new ProductReceiptContainer.Generator()
                    .generate(GenerationContext.generate(seed, NOW));
            receiptCounts[receipt.getProducts().size()]++;
        }
        // Before the fix, the counts were about 20, 32, 29, 15, 4 and 0 % for 1 to 6 products
        for (int[] counts : List.of(invoiceCounts, receiptCounts)) {
            assertEquals(0, counts[0]);
            assertEquals(0, counts[7]);
            for (int n = 1; n <= 6; n++) {
                assertTrue(n + " products: " + counts[n], Math.abs(counts[n] - draws / 6) < draws / 30);
            }
        }
    }

    @Test
    public void invoiceProductsSometimesShowTheBrandTheCategoryOrTheSku() {
        Gson gson = new Gson();
        Product flosser = gson.fromJson("{\"name\": \"Flosser HX8210\", \"brand\": \"Philips\","
                + " \"categories\": [\"Beauty - health\", \"Oral hygiene\"]}", Product.class);
        Product amplifier = gson.fromJson("{\"name\": \"Cambridge Audio SR20 Hifi amp\","
                + " \"brand\": \"CambridgeAudio\", \"categories\": [\"TV - audio\", \"Hifi amp\"]}", Product.class);
        Product shelf = gson.fromJson("{\"name\": \"Shelf 01\"}", Product.class);
        assertEquals("Flosser HX8210", styledName(flosser, NameStyle.NAME));
        assertEquals("Philips Flosser HX8210", styledName(flosser, NameStyle.BRAND));
        assertEquals("Oral hygiene - Flosser HX8210", styledName(flosser, NameStyle.CATEGORY));
        // The name has the brand and the category already
        assertEquals("Cambridge Audio SR20 Hifi amp", styledName(amplifier, NameStyle.BRAND));
        assertEquals("Cambridge Audio SR20 Hifi amp", styledName(amplifier, NameStyle.CATEGORY));
        assertEquals("Shelf 01", styledName(shelf, NameStyle.BRAND));
        assertEquals("Shelf 01", styledName(shelf, NameStyle.CATEGORY));

        requireBundle();
        Map<String, String> skus = new TreeMap<>();
        for (Product product : ProductContainer.Generator.productsOf("en")) {
            if (product.getSku() != null) {
                skus.put(product.getName(), product.getSku().replaceFirst("^0+", ""));
            }
        }
        int skuCodes = 0;
        int invoices = 200;
        for (int seed = 0; seed < invoices; seed++) {
            ProductContainer invoice = new ProductContainer.Generator().generate(GenerationContext.generate(seed, NOW));
            Product first = invoice.getProducts().getFirst();
            if (first.getCode().equals(skus.get(first.getName()))) {
                skuCodes++;
            }
        }
        // Half of the invoices use the SKUs. A changed name is not in the map, thus the count is lower.
        assertTrue(skuCodes + " invoices with SKU codes", skuCodes > invoices / 5 && skuCodes < invoices * 3 / 5);
    }

    @Test
    public void swiftCodesHaveTheBicFormat() {
        requireBundle();
        Set<Integer> lengths = new TreeSet<>();
        for (String country : List.of("AE_en", "FR")) {
            Pattern bic = Pattern.compile("[A-Z]{4}" + country.substring(0, 2) + "[A-Z0-9]{2}([A-Z0-9]{3})?");
            for (int seed = 0; seed < 500; seed++) {
                GenerationContext ctx = GenerationContext.generate(seed, NOW);
                ctx.setCountry(country);
                String swift = new PaymentInfo.Generator().generate(ctx).getValueSwiftCode();
                assertTrue(swift, bic.matcher(swift).matches());
                lengths.add(swift.length());
            }
        }
        assertEquals(Set.of(8, 11), lengths);
    }

    @Test
    public void everyDateFormatGivesTheDateAndTheTime() throws Exception {
        List<DateTimeFormatter> formatters = staticDateFormatters();
        assertTrue("formatters: " + formatters.size(), formatters.size() > 20);
        for (DateTimeFormatter formatter : formatters) {
            String text = formatter.format(SAMPLE);
            String message = formatter + " gives " + text;
            TemporalAccessor parsed = formatter.parse(text);
            // A format gives a date with a year, a month and a day, or a time with a 24-hour value
            if (parsed.isSupported(ChronoField.HOUR_OF_DAY)) {
                assertEquals(message, 15, parsed.get(ChronoField.HOUR_OF_DAY));
                assertEquals(message, 4, parsed.get(ChronoField.MINUTE_OF_HOUR));
            } else {
                // a week-based year ("YYYY") is not a year, and "mm" is the minutes, not the month
                assertTrue(message, parsed.isSupported(ChronoField.YEAR));
                assertTrue(message, parsed.isSupported(ChronoField.MONTH_OF_YEAR));
            }
            if (parsed.isSupported(ChronoField.YEAR)) {
                assertEquals(message, 2019, parsed.get(ChronoField.YEAR));
                assertEquals(message, 12, parsed.get(ChronoField.MONTH_OF_YEAR));
            }
            if (parsed.isSupported(ChronoField.DAY_OF_MONTH)) {
                assertEquals(message, 30, parsed.get(ChronoField.DAY_OF_MONTH));
            }
        }
    }

    @Test
    public void clientNamesHaveOnlyCharactersThatThePageShows() throws Exception {
        requireBundle();
        // Before the fix, the locale "uk" (Ukrainian) gave Cyrillic names to about 1 client in 7
        for (int seed = 0; seed < 1000; seed++) {
            String name = new Client.Generator().generate(GenerationContext.generate(seed, NOW)).getBillingName();
            assertEquals(name, VerifCharEncoding.shownText(name, StandardFonts.HELVETICA));
        }
    }

    @Test
    public void invoiceAmountsAddUpToTheCent() {
        requireBundle();
        // Before the fix, the prices had 3 decimals, and the totals were float sums of values that had no rounding or
        // a rounding for each unit. The amounts of about 9 of 10 invoices did not add up.
        for (int seed = 0; seed < 200; seed++) {
            ProductContainer invoice = new ProductContainer.Generator().generate(GenerationContext.generate(seed, NOW));
            String message = "seed " + seed;
            BigDecimal amounts = BigDecimal.ZERO;
            BigDecimal taxes = BigDecimal.ZERO;
            BigDecimal discounts = BigDecimal.ZERO;
            BigDecimal totals = BigDecimal.ZERO;
            for (Product line : invoice.getProducts()) {
                BigDecimal amount = amount(line.getFmtTotalPrice());
                BigDecimal tax = amount(line.getFmtTotalTax());
                BigDecimal discount = amount(line.getFmtTotalDiscount());
                BigDecimal total = amount(line.getFmtTotalPriceWithTaxAndDiscount());
                assertEquals(message, amount(line.getFmtPrice()).multiply(BigDecimal.valueOf(line.getQuantity())),
                        amount);
                assertEquals(message, amount.subtract(discount), amount(line.getFmtTotalPriceWithDiscount()));
                assertEquals(message, amount.subtract(discount).add(tax), total);
                amounts = amounts.add(amount);
                taxes = taxes.add(tax);
                discounts = discounts.add(discount);
                totals = totals.add(total);
            }
            assertEquals(message, amounts, amount(invoice.getFmtTotal()));
            assertEquals(message, taxes, amount(invoice.getFmtTotalTax()));
            assertEquals(message, discounts, amount(invoice.getFmtTotalDiscount()));
            assertEquals(message, totals, amount(invoice.getFmtTotalWithTaxAndDiscount()));
            assertEquals(message, amounts.subtract(discounts), amount(invoice.getFmtTotalWithDiscount()));
            assertEquals(message, amounts.add(taxes), amount(invoice.getFmtTotalWithTax()));
        }
    }

    @Test
    public void receiptAmountToPayIsTheSubtotalPlusTheTaxMinusTheDiscount() {
        requireBundle();
        // Before the fix, the receipt products had no tax rate and no price with tax. Thus the amount to pay was 0.00,
        // and the tax was minus the subtotal.
        for (int seed = 0; seed < 200; seed++) {
            ProductReceiptContainer receipt = new ProductReceiptContainer.Generator()
                    .generate(GenerationContext.generate(seed, NOW));
            String message = "seed " + seed;
            BigDecimal subtotal = amount(receipt.getFmtTotal());
            BigDecimal tax = amount(receipt.getFmtTotalTax());
            BigDecimal lineTaxes = BigDecimal.ZERO;
            for (Product line : receipt.getProducts()) {
                assertEquals(message, receipt.getTotalTaxRate(), line.getTaxRate());
                lineTaxes = lineTaxes.add(amount(line.getFmtTotalTax()));
            }
            assertEquals(message, lineTaxes, tax);
            assertEquals(message, subtotal.add(tax), amount(receipt.getFmtTotalWithTax()));
            BigDecimal toPay = amount(receipt.getFmtTotalWithTaxAndDiscount());
            assertEquals(message, subtotal.add(tax).subtract(amount(receipt.getFmtTotalDiscount())), toPay);
            BigDecimal paid = toPay;
            if (receipt.getRoundAvailable()) {
                paid = amount(receipt.getTotalRounded());
                assertEquals(message, toPay.subtract(amount(receipt.getTotalRounding())), paid);
            }
            assertTrue(message + ": " + paid, paid.signum() > 0);
            assertEquals(message, paid, amount(receipt.getCash()).subtract(amount(receipt.getChange())));
        }
    }

    @Test
    public void frenchReceiptsHaveFrenchLabelsAndFrenchProducts() {
        requireBundle();
        // Before the fix, these English labels had the language fr. French receipts failed with "bound must be
        // positive", because no rounded-total label and no quantity-total label was French. All receipts had
        // English products.
        Set<String> english = new TreeSet<>(Set.of("Receipt", "Invoice", "CASH RECEIPT", "UP", "Qty(s)"));
        for (int seed = 0; seed < 200; seed++) {
            english.addAll(receiptLabels(receipt(seed, "en")));
        }
        english.remove("%"); // a French label too
        for (int seed = 0; seed < 200; seed++) {
            ReceiptModel receipt = receipt(seed, "fr");
            for (String label : receiptLabels(receipt)) {
                assertFalse("seed " + seed + ": " + label, english.contains(label));
            }
            for (Product product : receipt.getProductReceiptContainer().getProducts()) {
                assertEquals("seed " + seed + ": " + product.getName(), "fr", product.getLanguage());
            }
        }
    }

    private static ReceiptModel receipt(long seed, String language) {
        GenerationContext ctx = GenerationContext.generate(seed, NOW);
        ctx.setLanguage(language);
        return new ReceiptModel.Generator().generate(ctx);
    }

    // The labels of a receipt model that the receipt layout draws
    private static List<String> receiptLabels(ReceiptModel receipt) {
        ProductReceiptContainer products = receipt.getProductReceiptContainer();
        List<String> labels = new ArrayList<>(List.of(receipt.getHeadTitle(), receipt.getCashierLabel(),
                receipt.getDate().getLabel(), receipt.getDate().getTimeLabel(),
                receipt.getDate().getprintedDateLabel(), products.getNameHead(), products.getQtyHead(),
                products.getUPHead(), products.getTaxRateHead(), products.getLineTotalHead(), products.getTotalHead(),
                products.getTaxTotalHead(), products.getWithTaxTotalHead(), products.getDiscountHead(),
                products.getRoundedHead(), products.getRoundingHead(), products.getCashHead(),
                products.getChangeHead(), products.getQtyTotalHead(), products.getItemsTotalHead(),
                products.getGSTHead()));
        labels.addAll(receipt.getFootnotes());
        return labels;
    }

    // The amount in a formatted value, for example 12.50 in "12.50" or in "12.50 EUR"
    private static BigDecimal amount(String text) {
        return new BigDecimal(text.split(" ")[0]);
    }

    @Test
    public void eachLanguageKeepsTheLabelsAndPatternsThatAnotherLanguageHasToo() {
        requireBundle();
        // Before the fix, each map had the label or the pattern as the key and the language or the country as the
        // value. Thus the second language of a label replaced the first, and the first never got the label.
        assertDrawn("Tel", "fr", "FR", ctx -> new ContactNumber.Generator().generate(ctx).getPhoneLabel());
        assertDrawn("Fax", "fr", "FR", ctx -> new ContactNumber.Generator().generate(ctx).getFaxLabel());
        assertDrawn("[0-9]{2} [0-9]{2}", "fr", "FR", ctx -> new ContactNumber.Generator().generate(ctx).getFaxValue());
        assertDrawn("[0-9]{10}", "en", "AE_en", ctx -> new IDNumbers.Generator().generate(ctx).getVatValue());
        assertDrawn("Siren", "fr", "FR", ctx -> new IDNumbers.Generator().generate(ctx).getCidLabel());
        assertDrawn("Siret", "fr", "FR", ctx -> new IDNumbers.Generator().generate(ctx).getSiretLabel());
        assertDrawn("NAF", "fr", "FR", ctx -> new IDNumbers.Generator().generate(ctx).getToaLabel());
        assertDrawn("Description", "fr", "FR", ctx -> new ProductContainer.Generator().generate(ctx).getNameHead());
        assertDrawn("%", "fr", "FR", ctx -> new ProductReceiptContainer.Generator().generate(ctx).getTaxRateHead());
        assertDrawn("Base", "fr", "FR", ctx -> new SalaryCotisationTable.Generator()
                .generate(ctx, new EmployeeInformation.Generator().generate(ctx)).getBaseHead());
    }

    // Fails if no value of 300 documents in the language and the country matches the regular expression
    private static void assertDrawn(String regex, String language, String country,
            Function<GenerationContext, String> value) {
        Set<String> values = new TreeSet<>();
        for (int seed = 0; seed < 300; seed++) {
            GenerationContext ctx = GenerationContext.generate(seed, NOW);
            ctx.setLanguage(language);
            ctx.setLanguagePayslip(language);
            ctx.setCountry(country);
            values.add(value.apply(ctx));
        }
        assertTrue(language + " " + country + ": no " + regex + " in " + values,
                values.stream().anyMatch(v -> v.matches(regex)));
    }

    @Test
    public void receiptsUseEachLabelOfEachList() {
        requireBundle();
        // Before the fix, one random index from the 2 quantity labels selected the labels of 10 lists. Thus only the
        // first 2 labels of each list occurred, for example never "Total Net", "TOTAL AMT" or "GRAND TOTAL".
        for (String language : List.of("en", "fr")) {
            List<ProductReceiptContainer> receipts = new ArrayList<>();
            for (int seed = 0; seed < 300; seed++) {
                GenerationContext ctx = GenerationContext.generate(seed, NOW);
                ctx.setLanguage(language);
                receipts.add(new ProductReceiptContainer.Generator().generate(ctx));
            }
            assertEachLabel(receipts, nameHeads.get(language), ProductReceiptContainer::getNameHead);
            assertEachLabel(receipts, qtyHeads.get(language), ProductReceiptContainer::getQtyHead);
            assertEachLabel(receipts, unitPriceHeads.get(language), ProductReceiptContainer::getUPHead);
            assertEachLabel(receipts, taxRateHeads.get(language), ProductReceiptContainer::getTaxRateHead);
            assertEachLabel(receipts, lineTotalHeads.get(language), ProductReceiptContainer::getLineTotalHead);
            assertEachLabel(receipts, totalHeads.get(language), ProductReceiptContainer::getTotalHead);
            assertEachLabel(receipts, taxTotalHeads.get(language), ProductReceiptContainer::getTaxTotalHead);
            assertEachLabel(receipts, withTaxTotalHeads.get(language), ProductReceiptContainer::getWithTaxTotalHead);
            assertEachLabel(receipts, discountHeads.get(language), ProductReceiptContainer::getDiscountHead);
            assertEachLabel(receipts, roundedHeads.get(language), ProductReceiptContainer::getRoundedHead);
            assertEachLabel(receipts, roundingHeads.get(language), ProductReceiptContainer::getRoundingHead);
            assertEachLabel(receipts, cashHeads.get(language), ProductReceiptContainer::getCashHead);
            assertEachLabel(receipts, changeHeads.get(language), ProductReceiptContainer::getChangeHead);
            assertEachLabel(receipts, qtyTotalHeads.get(language), ProductReceiptContainer::getQtyTotalHead);
            assertEachLabel(receipts, itemsTotalHeads.get(language), ProductReceiptContainer::getItemsTotalHead);
            assertEachLabel(receipts, GSTHeads.get(language), ProductReceiptContainer::getGSTHead);
        }
    }

    // Fails if a label of the list is not the head of a receipt, or if a head of a receipt is not in the list
    private static void assertEachLabel(List<ProductReceiptContainer> receipts, List<String> labels,
            Function<ProductReceiptContainer, String> head) {
        Set<String> heads = new TreeSet<>();
        receipts.forEach(receipt -> heads.add(head.apply(receipt)));
        assertEquals(new TreeSet<>(labels), heads);
    }

    @Test
    public void payslipOvertimeHasRandomHoursAndIsHoursTimes125PercentOfTheHourlyRate() {
        requireBundle();
        // The hours of each overtime line
        Map<String, Set<BigDecimal>> hours = new TreeMap<>();
        for (int seed = 0; seed < 200; seed++) {
            GenerationContext ctx = GenerationContext.generate(seed, NOW);
            EmployeeInformation info = new EmployeeInformation.Generator().generate(ctx);
            BigDecimal rate = new BigDecimal(info.getHourlyRate()).multiply(new BigDecimal("1.25"))
                    .setScale(2, RoundingMode.HALF_UP);
            for (SalaryLine line : new SalaryCotisationTable.Generator().generate(ctx, info).getSalaryTableLines()) {
                if (line.getHeading().startsWith("Overtime")) {
                    // Before the fix, the rate was the hourly rate + U(0, 10), or 19.23 from the data
                    assertEquals("seed " + seed + ": " + line.getHeading(), rate, line.getSalaryRate());
                    // Before the fix, the amount was hours x rate / 100
                    assertEquals(line.getBase().multiply(rate).setScale(2, RoundingMode.HALF_UP),
                            line.getEmployeeContributions());
                    // The 25 % rate is for 8 x 52 / 12 = 34.67 overtime hours of a month at most
                    assertEquals(2, line.getBase().scale());
                    assertTrue("seed " + seed + ": " + line.getBase() + " hours",
                            line.getBase().compareTo(BigDecimal.ONE) >= 0
                                    && line.getBase().compareTo(new BigDecimal("34.67")) <= 0);
                    hours.computeIfAbsent(line.getHeading(), heading -> new TreeSet<>()).add(line.getBase());
                }
            }
        }
        assertFalse(hours.isEmpty());
        // Before the fix, each overtime line had the hours of the data file: always 17.33 or always 8.77
        hours.forEach((heading, values) -> assertTrue(heading + ": " + values, values.size() > 1));
    }

    @Test
    public void payslipSubtotalIsTheSumAboveItAndTheGrossSalaryDoesNotIncludeIt() {
        requireBundle();
        int subtotals = 0;
        for (int seed = 0; seed < 200; seed++) {
            List<SalaryLine> pay = payLines(seed);
            BigDecimal sum = BigDecimal.ZERO; // the amounts of the lines that are not subtotals
            for (SalaryLine line : pay.subList(0, pay.size() - 1)) {
                if (line.getHeading().endsWith("SUBTOTAL")) {
                    // Before the fix, the subtotal was 196.00, and the gross salary included it
                    assertEquals(0, sum.compareTo(line.getEmployeeContributions()));
                    subtotals++;
                } else {
                    sum = sum.add(line.getEmployeeContributions());
                }
            }
            if (pay.size() > 1) {
                assertEquals(0, sum.compareTo(pay.getLast().getEmployeeContributions()));
            }
        }
        assertTrue(subtotals > 0);
    }

    @Test
    public void payslipCoefficientIsInTheRangeOfTheJobCategory() throws Exception {
        requireBundle();
        // The ranges of the coefficient categories in categorie_coeff.json
        Map<String, int[]> ranges = Map.of(
                "worker", new int[] {130, 200},
                "supervisor", new int[] {215, 340},
                "executive", new int[] {290, 880},
                "intermediate", new int[] {215, 340},
                "employee", new int[] {130, 200});
        // The coefficient category of the job category of each job code in employeeCode.json, the data of the
        // generator. A job code can occur two times, but only in one job category.
        Map<String, String> categoryOfJob = new TreeMap<>();
        List<CategoryEmployee> rows = HelperCommon.readJson("payslips/employee/employeeCode.json",
                new TypeToken<List<CategoryEmployee>>() {
                }.getType());
        for (CategoryEmployee row : rows) {
            for (Job job : row.getList_job()) {
                String earlier = categoryOfJob.put(job.getCode(), row.getCoeffCategory());
                assertTrue(job.getCode(), earlier == null || earlier.equals(row.getCoeffCategory()));
            }
        }
        Set<String> categories = new TreeSet<>();
        for (int seed = 0; seed < 300; seed++) {
            EmployeeInformation info = new EmployeeInformation.Generator().generate(GenerationContext.generate(seed, NOW));
            String category = categoryOfJob.get(info.getEmployeCode());
            int[] range = ranges.get(category);
            int coefficient = Integer.parseInt(info.getCoef());
            // Before the fix, no category matched, and each payslip got the coefficient 200
            assertTrue(category + ": " + coefficient, coefficient >= range[0] && coefficient < range[1]);
            categories.add(category);
        }
        assertEquals(ranges.keySet(), categories);
    }

    // The pay lines of a salary table: the lines from the first line to the gross salary line
    private static List<SalaryLine> payLines(long seed) {
        GenerationContext ctx = GenerationContext.generate(seed, NOW);
        List<SalaryLine> lines = new SalaryCotisationTable.Generator()
                .generate(ctx, new EmployeeInformation.Generator().generate(ctx)).getSalaryTableLines();
        int gross = 0;
        while (!lines.get(gross).getHeading().equals("GROSS SALARY")) {
            gross++;
        }
        return lines.subList(0, gross + 1);
    }

    // The DateTimeFormatter objects in the static fields of the document classes, also in maps, in the lists of maps,
    // and in lists
    private static List<DateTimeFormatter> staticDateFormatters() throws Exception {
        Path classes = Path.of(GenerationContext.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<DateTimeFormatter> formatters = new ArrayList<>();
        try (Stream<Path> files = Files.walk(classes.resolve("com/ssdgen/generator/documents"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".class")).toList()) {
                String name = classes.relativize(file).toString().replace('/', '.').replaceAll("\\.class$", "");
                for (Field field : Class.forName(name).getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers())) {
                        continue;
                    }
                    field.setAccessible(true);
                    Object value = field.get(null);
                    List<Object> candidates = new ArrayList<>();
                    if (value instanceof Map<?, ?> map) {
                        candidates.addAll(map.keySet());
                        for (Object item : map.values()) {
                            if (item instanceof Collection<?> collection) {
                                candidates.addAll(collection);
                            }
                        }
                    } else if (value instanceof Collection<?> collection) {
                        candidates.addAll(collection);
                    } else {
                        candidates.add(value);
                    }
                    for (Object candidate : candidates) {
                        if (candidate instanceof DateTimeFormatter formatter) {
                            formatters.add(formatter);
                        }
                    }
                }
            }
        }
        return formatters;
    }

    private static void requireBundle() {
        assumeNotNull(ModelValuesTest.class.getClassLoader().getResource("common"));
    }

    @Test
    public void leaveCountsUseEachMaximum() {
        // The acquired leave days are below a maximum of 34, 30 or 20. Before the fix, the generator never took 20.
        // With 20, both counts are below 20 in about 60 % of the documents, before in about 40 %.
        int below = 0;
        for (int seed = 0; seed < 1000; seed++) {
            LeaveInformation leave = new LeaveInformation.Generator().generate(GenerationContext.generate(seed, NOW));
            below += leave.getCpNMinus1()[0] < 20 && leave.getCpN()[0] < 20 ? 1 : 0;
        }
        assertTrue("documents with both counts below 20: " + below, below > 500);
    }
}
