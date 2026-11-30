package com.ssdgen.generator.documents.data.generator;

import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.google.gson.reflect.TypeToken;
import org.apache.pdfbox.pdmodel.common.PDRectangle;

import java.time.ZonedDateTime;
import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * The state of the generation of one document. Each document gets a new context, thus the documents that the job
 * threads make at the same time share no state that changes. The same seed and the same time give the same document.
 */
public class GenerationContext {

    private static final List<String> countries = new ArrayList<>();
    private static final List<String> languages = new ArrayList<>();
    private static final List<String> locales = new ArrayList<>();
    private static final List<String> currencies = new ArrayList<>();
    // The generation probabilities of each layout. No code changes them.
    private static final Supplier<List<Map<String, Object>>> configMaps = HelperCommon.loadJsonRows(
            "config/generation_probabilities.json", new TypeToken<List<Map<String, Object>>>() {
            }.getType());
    // The context of the document whose layout the current thread builds. See runLayout.
    private static final ThreadLocal<GenerationContext> LAYOUT = new ThreadLocal<>();

    static {
        // countries.add("FR");
        // countries.add("LU");
        // countries.add("BE");
        // countries.add("UK");
        // countries.add("US_west");
        countries.add("AE_en");
    }
    static {
        // languages.add("fr");
        languages.add("en");
    }
    static {
        // locales.add("fr");
        locales.add("en");
        locales.add("en-MS");
        locales.add("en-CA");
        locales.add("en-AU");
        locales.add("en-NZ");
        locales.add("en-SG");
        locales.add("en-GB");
    }
    static {
        currencies.add("EUR");
        // currencies.add("€");
        currencies.add("USD");
        currencies.add("$");
        // currencies.add("Rs.");
        // currencies.add("₹");
        currencies.add("Yuan");
        currencies.add("¥");
        currencies.add("AED");
        currencies.add("Aed");
        currencies.add("Dhs");
        currencies.add("DH");
        currencies.add("Dh");
        // currencies.add("د.إ");
    }

    // All the random values of the document come from this generator.
    private final Random random;
    // The time of the generation. The random dates of the document are before this time.
    private final ZonedDateTime now;
    // The last id of a zone in the XML file of the document
    private int zoneId;
    // The top left corner of the page area that the image shows, in PDF points. The XML zones are in pixels from this
    // corner. The invoice and payslip images show the A4 page. A receipt image shows a crop of the page (RCPT-2).
    private float imageLeft = 0;
    private float imageTop = PDRectangle.A4.getHeight();
    private String country;
    private String language;
    private String locale;
    private String languagePayslip;
    private String brandName;
    private String currency;
    private long date;
    private int maxProductNum = 6;

    private GenerationContext(Random random, ZonedDateTime now) {
        this.random = random;
        this.now = now;
        brandName = ".*";
    }

    public String getBrandName() {
        return brandName;
    }

    public void setBrandName(String brandName) {
        this.brandName = brandName;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public Random getRandom() {
        return random;
    }

    /** Gives a random item of the list. */
    public <T> T pick(List<T> items) {
        return items.get(random.nextInt(items.size()));
    }

    public ZonedDateTime getNow() {
        return now;
    }

    /** Gives the id of the next zone in the XML file. The ids of each document start at 1. */
    public int nextZoneId() {
        return ++zoneId;
    }

    public float getImageLeft() {
        return imageLeft;
    }

    public float getImageTop() {
        return imageTop;
    }

    /** Sets the top left corner of the page area that the image shows, in PDF points. */
    public void setImageOrigin(float left, float top) {
        this.imageLeft = left;
        this.imageTop = top;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }

    public String getLanguagePayslip() {
        return languagePayslip;
    }

    public void setLanguagePayslip(String languagePayslip) {
        this.languagePayslip = languagePayslip;
    }

    public List<Map<String, Object>> getConfigMaps() {
        return configMaps.get();
    }

    public int getMaxProductNum() {
        return maxProductNum;
    }

    public void setMaxProductNum(int maxProductNum) {
        this.maxProductNum = maxProductNum;
    }

    /** A step of the generation that can throw an exception. */
    @FunctionalInterface
    public interface Step {
        void run() throws Exception;
    }

    /**
     * Runs the layout of the document on the current thread. The elements of the layout write the zones of the XML
     * file, and they do not get the context as an argument. Thus they get the zone ids from {@link #current()}.
     */
    public void runLayout(Step layout) throws Exception {
        LAYOUT.set(this);
        try {
            layout.run();
        } finally {
            LAYOUT.remove();
        }
    }

    /** The context of the document whose layout the current thread builds (see runLayout). */
    public static GenerationContext current() {
        return LAYOUT.get();
    }

    @Override
    public String toString() {
        return "GenerationContext{" +
                "country='" + country + '\'' +
                ", language='" + language + '\'' +
                ", locale='" + locale + '\'' +
                ", brandName='" + brandName + '\'' +
                ", currency='" + currency + '\'' +
                ", date=" + date +
                ", now=" + now +
                '}';
    }

    /** Makes the context of a new document, with a new random seed and the current time. */
    public static GenerationContext generate() {
        return generate(ThreadLocalRandom.current().nextLong(), ZonedDateTime.now());
    }

    /** Makes the context of a new document. The same seed and the same time give the same document. */
    public static GenerationContext generate(long seed, ZonedDateTime now) {
        GenerationContext ctx = new GenerationContext(new Random(seed), now);
        Random rnd = ctx.getRandom();
        String lang = languages.get(rnd.nextInt(languages.size()));
        String locale = locales.get(rnd.nextInt(locales.size()));
        String country = countries.get(rnd.nextInt(countries.size()));
        String currency = currencies.get(rnd.nextInt(currencies.size()));

        ctx.setCountry(country);
        ctx.setLanguage(lang);
        ctx.setLocale(locale);
        ctx.setLanguagePayslip(lang);
        ctx.setCurrency(currency);
        return ctx;
    }
}
