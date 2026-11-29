package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.common.StandardFonts;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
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
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;

/**
 * Regression tests for values that the model makes: the number of products (VAL-6), the SWIFT codes (VAL-9), the date
 * formats (VAL-3) and the client names (ANN-2). The tests that use the resource bundle are skipped without it.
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

    // The DateTimeFormatter objects in the static fields of the document classes, also in maps and lists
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
}
