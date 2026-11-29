package com.ssdgen.generator.documents.data.generator;

import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.google.gson.reflect.TypeToken;

import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.ArrayList;
import java.util.function.Supplier;

public class GenerationContext {

    private static final List<String> countries = new ArrayList<>();
    private static final List<String> languages = new ArrayList<>();
    private static final List<String> locales = new ArrayList<>();
    private static final List<String> currencies = new ArrayList<>();
    private static final Random rnd = new Random();
    // The generation probabilities of each layout. No code changes them.
    private static final Supplier<List<Map<String, Object>>> configMaps = HelperCommon.loadJsonRows(
            "config/generation_probabilities.json", new TypeToken<List<Map<String, Object>>>() {
            }.getType());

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
        locales.add("uk");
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

    private String country;
    private String language;
    private String locale;
    private String languagePayslip;
    private String brandName;
    private String currency;
    private long date;
    private int maxProductNum = 6;

    public GenerationContext() {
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
        return rnd;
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

    @Override
    public String toString() {
        return "GenerationContext{" +
                "country='" + country + '\'' +
                ", language='" + language + '\'' +
                ", locale='" + locale + '\'' +
                ", brandName='" + brandName + '\'' +
                ", currency='" + currency + '\'' +
                ", date=" + date +
                '}';
    }

    public static GenerationContext generate() {
        GenerationContext ctx = new GenerationContext();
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
