package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class Company {

    private Logo logo;
    private Stamp stamp;
    private IDNumbers idNumbers;
    private String name;
    private String industry;
    private Address address;
    private ContactNumber contact;
    private String email;
    private String website;
    private Signature signature;
    private String addressHeader;

    public Company() {
    }

    public Logo getLogo() {
        return logo;
    }

    public void setLogo(Logo logo) {
        this.logo = logo;
    }

    public Stamp getStamp() {
        return stamp;
    }

    public void setStamp(Stamp stamp) {
        this.stamp = stamp;
    }

    public IDNumbers getIdNumbers() {
        return idNumbers;
    }

    public void setIdNumbers(IDNumbers idNumbers) {
        this.idNumbers = idNumbers;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public Address getAddress() {
        return address;
    }

    public void setAddress(Address address) {
        this.address = address;
    }

    public String getAddressHeader() {
        return addressHeader;
    }

    public void setAddressHeader(String addressHeader) {
        this.addressHeader = addressHeader;
    }

    public ContactNumber getContact() {
        return contact;
    }

    public void setContact(ContactNumber contact) {
        this.contact = contact;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public Signature getSignature() {
        return signature;
    }

    public void setSignature(Signature signature) {
        this.signature = signature;
    }

    @Override
    public String toString() {
        return "Company{" +
                "logo=" + logo +
                ", idNumbers=" + idNumbers +
                ", name='" + name + '\'' +
                ", industry='" + industry + '\'' +
                ", address=" + address +
                ", contact=" + contact +
                ", email='" + email + '\'' +
                ", website='" + website + '\'' +
                ", signature='" + signature + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<Company> {

        private static final Map<String, String> addressHeaders = new LinkedHashMap<>();

        static {
            addressHeaders.put("Le Fournisseur", "fr");

            addressHeaders.put("TAX INVOICE", "en");
            addressHeaders.put("Sold by", "en");
            addressHeaders.put("Supplier", "en");
            addressHeaders.put("Seller", "en");
            addressHeaders.put("Vendor", "en");
            addressHeaders.put("From", "en");
        }

        // The file of companies for each country
        private static final Map<String, String> companiesFiles = Map.of(
                "AE_en", "common/company/companies_ae_en.csv",
                "FR", "common/company/companies_fr.csv");
        // The companies of each country. A document gets a copy, thus these companies do not change.
        private static final Supplier<Map<String, List<Company>>> companies = HelperCommon.loadOnce(
                Generator::loadCompanies);

        private static Map<String, List<Company>> loadCompanies() throws IOException {
            Map<String, List<Company>> byCountry = new HashMap<>();
            for (Map.Entry<String, String> file : companiesFiles.entrySet()) {
                List<Company> countryCompanies = new ArrayList<>();
                List<CSVRecord> records = HelperCommon.readCsv(file.getValue(), CSVFormat.newFormat(';').builder()
                        .setQuote('"').setHeader().setSkipHeaderRecord(true).get());
                for (CSVRecord record : records) {
                    String name = record.get("name");
                    if (name.length() > 3) {
                        Company comp = new Company();
                        comp.setName(name);
                        comp.setWebsite(record.get("domain"));
                        comp.setIndustry(record.get("industry"));
                        comp.setAddress(new Address(record.get("address1"), record.get("address2"), "",
                                record.get("postcode"), record.get("city"), record.get("country")));
                        countryCompanies.add(comp);
                    }
                }
                byCountry.put(file.getKey(), HelperCommon.requireRows(countryCompanies, file.getValue()));
            }
            return Map.copyOf(byCountry);
        }

        @Override
        public Company generate(GenerationContext ctx) {
            List<String> filteredAddressHeaders = addressHeaders.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<Company> goodCompanies = companies.get().getOrDefault(ctx.getCountry(), List.of());
            Company source = goodCompanies.get(ctx.getRandom().nextInt(goodCompanies.size()));
            Company company = new Company();
            company.setName(source.getName());
            company.setWebsite(source.getWebsite());
            company.setIndustry(source.getIndustry());
            company.setAddress(source.getAddress());
            company.setLogo(new Logo(ctx, company.getName()));
            company.setAddressHeader(
                    filteredAddressHeaders.get(ctx.getRandom().nextInt(filteredAddressHeaders.size())));
            company.setStamp(new Stamp(ctx, company.getName()));
            company.setIdNumbers(new IDNumbers.Generator().generate(ctx));
            company.setContact(new ContactNumber.Generator().generate(ctx));
            company.setSignature(new Signature.Generator().generate(ctx));
            return company;
        }
    }

}
