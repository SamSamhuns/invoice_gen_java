package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class Address {

    private String line1;
    private String line2;
    private String line3;
    private String zip;
    private String city;
    private String country;

    public Address() {
    }

    public Address(String line1, String line2, String line3, String zip, String city, String country) {
        this.line1 = line1;
        this.line2 = line2;
        this.line3 = line3;
        this.zip = zip;
        this.city = city;
        this.country = country;
    }

    public String getLine1() {
        return line1;
    }

    public void setLine1(String line1) {
        this.line1 = line1;
    }

    public String getLine2() {
        return line2;
    }

    public void setLine2(String line2) {
        this.line2 = line2;
    }

    public String getLine3() {
        return line3;
    }

    public void setLine3(String line3) {
        this.line3 = line3;
    }

    public String getZip() {
        return zip;
    }

    public void setZip(String zip) {
        this.zip = zip;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    @Override
    public String toString() {
        return "Address{" +
                "line1='" + line1 + '\'' +
                ", line2='" + line2 + '\'' +
                ", line3='" + line3 + '\'' +
                ", zip='" + zip + '\'' +
                ", city='" + city + '\'' +
                ", country='" + country + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<Address> {

        // The file of addresses for each country
        private static final Map<String, String> addressFiles = Map.of(
                "FR", "common/address/france.csv",
                "LU", "common/address/luxembourg.csv",
                "BE", "common/address/belgium.csv",
                "DE", "common/address/germany.csv",
                "AE_en", "common/address/ae_dubai_en.csv",
                "US_west", "common/address/us_west.csv");
        // The addresses of each country. No code changes these addresses.
        private static final Supplier<Map<String, List<Address>>> addresses = HelperCommon.loadOnce(
                Generator::loadAddresses);

        private static Map<String, List<Address>> loadAddresses() throws IOException {
            Map<String, List<Address>> byCountry = new HashMap<>();
            for (Map.Entry<String, String> file : addressFiles.entrySet()) {
                List<Address> countryAddresses = new ArrayList<>();
                List<CSVRecord> records = HelperCommon.readCsv(file.getValue(), CSVFormat.newFormat(',').builder()
                        .setHeader().setSkipHeaderRecord(true).get());
                for (CSVRecord record : records) {
                    String street = record.get("STREET");
                    if (street != null && !street.isEmpty()) {
                        countryAddresses.add(new Address(record.get("NUMBER") + ", " + street, "", "",
                                record.get("POSTCODE"), record.get("CITY"), record.get("COUNTRY")));
                    }
                }
                byCountry.put(file.getKey(), HelperCommon.requireRows(countryAddresses, file.getValue()));
            }
            return Map.copyOf(byCountry);
        }

        @Override
        public Address generate(GenerationContext ctx) {
            List<Address> goodAddresses = addresses.get().getOrDefault(ctx.getCountry(), List.of());
            Address address = goodAddresses.get(ctx.getRandom().nextInt(goodAddresses.size()));
            // TODO include a random line 3 with app No 2, Stage 3...
            return address;
        }
    }
}
