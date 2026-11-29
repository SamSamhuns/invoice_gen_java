package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class Logo {

    private static final Logger LOGGER = Logger.getLogger(Logo.class.getName());

    // The metadata file of logos for each country
    private static final Map<String, String> metadataFiles = Map.of(
            "AE_en", "common/logo/ae_en/metadata.json",
            "FR", "common/logo/fr/metadata.json");
    private static final Supplier<Logos> logoIndex = HelperCommon.loadOnce(Logo::loadLogos);

    /** All the logos, and the logos of each country by company key. No code changes these logos. */
    private record Logos(List<Logo> all, Map<String, Map<String, List<Logo>>> byCountry) {
    }

    private String fullPath;
    private String name;
    private List<Integer> themeRGB;

    public String getFullPath() {
        return fullPath;
    }

    public void setFullPath(String fullPath) {
        this.fullPath = fullPath;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Integer> getThemeRGB() {
        return themeRGB;
    }

    public void setThemeRGB(List<Integer> themeRGB) {
        this.themeRGB = themeRGB;
    }

    @Override
    public String toString() {
        return "Logo{" +
                "fullPath='" + fullPath + '\'' +
                ", name='" + name + '\'' +
                ", themeRGB='" + themeRGB + '\'' +
                '}';
    }

    private static Logos loadLogos() throws IOException {
        List<Logo> all = new ArrayList<>();
        Map<String, Map<String, List<Logo>>> byCountry = new HashMap<>();
        for (Map.Entry<String, String> file : metadataFiles.entrySet()) {
            List<Logo> countryLogos = HelperCommon.readAssetMetadata("common/logo/", file.getValue(),
                    new TypeToken<List<Logo>>() {
                    }.getType(), Logo::getFullPath);
            all.addAll(countryLogos);
            byCountry.put(file.getKey(), Map.copyOf(countryLogos.stream().collect(
                    Collectors.groupingBy(logo -> companyKey(logo.getName()), Collectors.toUnmodifiableList()))));
        }
        return new Logos(List.copyOf(all), Map.copyOf(byCountry));
    }

    /**
     * Gives the key that finds the logo and the stamp of a company: the NFC form of the name, with "_" for each space
     * and without dots and commas. A stamp name has "_" for each space, and some stamp names do not have the dots
     * and commas of the company name. The lookup is exact. Thus a name with regular expression characters, such as
     * "Lulu Hypermarket (L.L.C.)", finds its own logo and stamp (VAL-4).
     */
    static String companyKey(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFC).replace(' ', '_').replace(".", "").replace(",", "");
    }

    public static List<Logo> getLogoList() {
        return logoIndex.get().all();
    }

    public static class Generator implements ModelGenerator<Logo> {

        private static final List<Logo> logos = getLogoList();

        @Override
        public Logo generate(GenerationContext ctx) {
            Logo electibleLogo;
            // filter by brandname, default is .* so use all logos and then filter by
            // country
            List<Logo> electibleLogos = logos.stream().filter(logo -> logo.name.matches(ctx.getBrandName()) &&
                    logo.fullPath.matches(ctx.getCountry().toLowerCase() + "(.*)")).collect(Collectors.toList());
            if (electibleLogos.size() > 0) {
                electibleLogo = electibleLogos.get(ctx.getRandom().nextInt(electibleLogos.size()));
            } else {
                electibleLogo = logos.get(ctx.getRandom().nextInt(logos.size()));
            }
            return electibleLogo;
        }
    }

    public Logo(String fullPath, String name, List<Integer> themeRGB) {
        this.fullPath = fullPath;
        this.name = name;
        this.themeRGB = themeRGB;
    }

    public Logo(GenerationContext ctx, String companyName) {
        Logos index = logoIndex.get();
        List<Logo> electibleLogos = index.byCountry().getOrDefault(ctx.getCountry(), Map.of())
                .get(companyKey(companyName));
        if (electibleLogos == null) {
            LOGGER.info("There is no logo for the company \"" + companyName + "\" of " + ctx.getCountry()
                    + ". A random logo is used.");
            electibleLogos = index.all();
        }
        Logo electibleLogo = electibleLogos.get(ctx.getRandom().nextInt(electibleLogos.size()));
        this.fullPath = electibleLogo.fullPath;
        this.name = electibleLogo.name;
        this.themeRGB = electibleLogo.themeRGB;
    }

}
