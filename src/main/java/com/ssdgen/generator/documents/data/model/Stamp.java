package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class Stamp {

    private static final Logger LOGGER = Logger.getLogger(Stamp.class.getName());

    // The metadata file of stamps for each country
    private static final Map<String, String> metadataFiles = Map.of(
            "AE_en", "common/stamp/ae_en/metadata.json");
    private static final Supplier<Stamps> stampIndex = HelperCommon.loadOnce(Stamp::loadStamps);

    /** All the stamps, and the stamps of each country by company key. No code changes these stamps. */
    private record Stamps(List<Stamp> all, Map<String, Map<String, List<Stamp>>> byCountry) {
    }

    private String fullPath;
    private String name;

    public Stamp(String fullPath, String name) {
        this.fullPath = fullPath;
        this.name = name;
    }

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

    @Override
    public String toString() {
        return "Stamp{" +
                "fullPath='" + fullPath + '\'' +
                ", name='" + name + '\'' +
                '}';
    }

    private static Stamps loadStamps() throws IOException {
        List<Stamp> all = new ArrayList<>();
        Map<String, Map<String, List<Stamp>>> byCountry = new HashMap<>();
        for (Map.Entry<String, String> file : metadataFiles.entrySet()) {
            List<Stamp> countryStamps = HelperCommon.readAssetMetadata("common/stamp/", file.getValue(),
                    new TypeToken<List<Stamp>>() {
                    }.getType(), Stamp::getFullPath);
            all.addAll(countryStamps);
            byCountry.put(file.getKey(), Map.copyOf(countryStamps.stream().collect(
                    Collectors.groupingBy(Stamp::companyKey, Collectors.toUnmodifiableList()))));
        }
        return new Stamps(List.copyOf(all), Map.copyOf(byCountry));
    }

    // A company can have a round stamp "Name" and a rectangular stamp "Name_rect". Both have the key of the company.
    private static String companyKey(Stamp stamp) {
        String name = stamp.getName();
        return Logo.companyKey(name.endsWith("_rect") ? name.substring(0, name.length() - "_rect".length()) : name);
    }

    public static List<Stamp> getStampList() {
        return stampIndex.get().all();
    }

    public static class Generator implements ModelGenerator<Stamp> {

        private static final List<Stamp> stamps = getStampList();

        @Override
        public Stamp generate(GenerationContext ctx) {
            Stamp electibleStamp;
            // filter by brandname, default is .* so use all stamps and then filter by
            // country
            List<Stamp> electibleStamps = stamps.stream().filter(stamp -> stamp.name.matches(ctx.getBrandName()) &&
                    stamp.fullPath.matches(ctx.getCountry().toLowerCase() + "(.*)")).collect(Collectors.toList());
            if (electibleStamps.size() > 0) {
                electibleStamp = electibleStamps.get(ctx.getRandom().nextInt(electibleStamps.size()));
            } else {
                electibleStamp = stamps.get(ctx.getRandom().nextInt(stamps.size()));
            }
            return electibleStamp;
        }
    }

    public Stamp(GenerationContext ctx, String companyName) {
        Stamps index = stampIndex.get();
        List<Stamp> electibleStamps = index.byCountry().getOrDefault(ctx.getCountry(), Map.of())
                .get(Logo.companyKey(companyName));
        if (electibleStamps == null) {
            LOGGER.info("There is no stamp for the company \"" + companyName + "\" of " + ctx.getCountry()
                    + ". A random stamp is used.");
            electibleStamps = index.all();
        }
        Stamp electibleStamp = electibleStamps.get(ctx.getRandom().nextInt(electibleStamps.size()));
        this.fullPath = electibleStamp.fullPath;
        this.name = electibleStamp.name;
    }

}
