package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperRegex;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class PaymentInfo {

    private String addressHeader;
    private String labelPaymentTerm;
    private String valuePaymentTerm;
    private String labelPaymentType;
    private String valuePaymentType;
    private String labelBankName;
    private String valueBankName;
    private String labelAccountName;
    private String valueAccountName;
    private String labelAccountNumber;
    private String valueAccountNumber;
    private String labelBranchName;
    private String valueBranchName;
    private String labelIBANNumber;
    private String valueIBANNumber;
    private String labelRoutingNumber;
    private String valueRoutingNumber;
    private String labelSwiftCode;
    private String valueSwiftCode;
    private String labelAccountCurrency;
    private String valueAccountCurrency;

    public PaymentInfo(String addressHeader,
            String labelPaymentTerm,
            String valuePaymentTerm,
            String labelPaymentType,
            String valuePaymentType,
            String labelBankName,
            String valueBankName,
            String labelAccountName,
            String valueAccountName,
            String labelAccountNumber,
            String valueAccountNumber,
            String labelBranchName,
            String valueBranchName,
            String labelIBANNumber,
            String valueIBANNumber,
            String labelRoutingNumber,
            String valueRoutingNumber,
            String labelSwiftCode,
            String valueSwiftCode,
            String labelAccountCurrency,
            String valueAccountCurrency) {
        this.addressHeader = addressHeader;
        this.labelPaymentTerm = labelPaymentTerm;
        this.valuePaymentTerm = valuePaymentTerm;
        this.labelPaymentType = labelPaymentType;
        this.valuePaymentType = valuePaymentType;
        this.labelBankName = labelBankName;
        this.valueBankName = valueBankName;
        this.labelAccountName = labelAccountName;
        this.valueAccountName = valueAccountName;
        this.labelAccountNumber = labelAccountNumber;
        this.valueAccountNumber = valueAccountNumber;
        this.labelBranchName = labelBranchName;
        this.valueBranchName = valueBranchName;
        this.labelIBANNumber = labelIBANNumber;
        this.valueIBANNumber = valueIBANNumber;
        this.labelRoutingNumber = labelRoutingNumber;
        this.valueRoutingNumber = valueRoutingNumber;
        this.labelSwiftCode = labelSwiftCode;
        this.valueSwiftCode = valueSwiftCode;
        this.labelAccountCurrency = labelAccountCurrency;
        this.valueAccountCurrency = valueAccountCurrency;
    }

    public String getAddressHeader() {
        return addressHeader;
    }

    public String getLabelPaymentTerm() {
        return labelPaymentTerm;
    }

    public String getValuePaymentTerm() {
        return valuePaymentTerm;
    }

    public String getLabelPaymentType() {
        return labelPaymentType;
    }

    public String getValuePaymentType() {
        return valuePaymentType;
    }

    public String getLabelBankName() {
        return labelBankName;
    }

    public String getValueBankName() {
        return valueBankName;
    }

    public String getLabelAccountName() {
        return labelAccountName;
    }

    public String getValueAccountName() {
        return valueAccountName;
    }

    public String getLabelAccountNumber() {
        return labelAccountNumber;
    }

    public String getValueAccountNumber() {
        return valueAccountNumber;
    }

    public String getLabelBranchName() {
        return labelBranchName;
    }

    public String getValueBranchName() {
        return valueBranchName;
    }

    public String getLabelIBANNumber() {
        return labelIBANNumber;
    }

    public String getValueIBANNumber() {
        return valueIBANNumber;
    }

    public String getLabelRoutingNumber() {
        return labelRoutingNumber;
    }

    public String getValueRoutingNumber() {
        return valueRoutingNumber;
    }

    public String getLabelSwiftCode() {
        return labelSwiftCode;
    }

    public String getValueSwiftCode() {
        return valueSwiftCode;
    }

    public String getLabelAccountCurrency() {
        return labelAccountCurrency;
    }

    public String getValueAccountCurrency() {
        return valueAccountCurrency;
    }

    public void setAddressHeader(String addressHeader) {
        this.addressHeader = addressHeader;
    }

    public void setLabelPaymentTerm(String labelPaymentTerm) {
        this.labelPaymentTerm = labelPaymentTerm;
    }

    public void setValuePaymentTerm(String valuePaymentTerm) {
        this.valuePaymentTerm = valuePaymentTerm;
    }

    public void setLabelPaymentType(String labelPaymentType) {
        this.labelPaymentType = labelPaymentType;
    }

    public void setValuePaymentType(String valuePaymentType) {
        this.valuePaymentType = valuePaymentType;
    }

    public void setLabelBankName(String labelBankName) {
        this.labelBankName = labelBankName;
    }

    public void setValueBankName(String valueBankName) {
        this.valueBankName = valueBankName;
    }

    public void setLabelAccountName(String labelAccountName) {
        this.labelAccountName = labelAccountName;
    }

    public void setValueAccountName(String valueAccountName) {
        this.valueAccountName = valueAccountName;
    }

    public void setLabelAccountNumber(String labelAccountNumber) {
        this.labelAccountNumber = labelAccountNumber;
    }

    public void setValueAccountNumber(String valueAccountNumber) {
        this.valueAccountNumber = valueAccountNumber;
    }

    public void setLabelBranchName(String labelBranchName) {
        this.labelBranchName = labelBranchName;
    }

    public void setValueBranchName(String valueBranchName) {
        this.valueBranchName = valueBranchName;
    }

    public void setLabelIBANNumber(String labelIBANNumber) {
        this.labelIBANNumber = labelIBANNumber;
    }

    public void setValueIBANNumber(String valueIBANNumber) {
        this.valueIBANNumber = valueIBANNumber;
    }

    public void setLabelRoutingNumber(String labelRoutingNumber) {
        this.labelRoutingNumber = labelRoutingNumber;
    }

    public void setValueRoutingNumber(String valueRoutingNumber) {
        this.valueRoutingNumber = valueRoutingNumber;
    }

    public void setLabelSwiftCode(String labelSwiftCode) {
        this.labelSwiftCode = labelSwiftCode;
    }

    public void setValueSwiftCode(String valueSwiftCode) {
        this.valueSwiftCode = valueSwiftCode;
    }

    public void setLabelAccountCurrency(String labelAccountCurrency) {
        this.labelAccountCurrency = labelAccountCurrency;
    }

    public void setValueAccountCurrency(String valueAccountCurrency) {
        this.valueAccountCurrency = valueAccountCurrency;
    }

    @Override
    public String toString() {
        return "PaymentInfo{" +
                "addressHeader='" + addressHeader + '\'' +
                ", labelPaymentTerm='" + labelPaymentTerm + '\'' +
                ", valuePaymentTerm='" + valuePaymentTerm + '\'' +
                ", labelPaymentType='" + labelPaymentType + '\'' +
                ", valuePaymentType='" + valuePaymentType + '\'' +
                ", labelBankName='" + labelBankName + '\'' +
                ", valueBankName='" + valueBankName + '\'' +
                ", labelAccountName='" + labelAccountName + '\'' +
                ", valueAccountName='" + valueAccountName + '\'' +
                ", labelAccountNumber='" + labelAccountNumber + '\'' +
                ", valueAccountNumber='" + valueAccountNumber + '\'' +
                ", labelBranchName='" + labelBranchName + '\'' +
                ", valueBranchName='" + valueBranchName + '\'' +
                ", labelIBANNumber='" + labelIBANNumber + '\'' +
                ", valueIBANNumber='" + valueIBANNumber + '\'' +
                ", labelRoutingNumber='" + labelRoutingNumber + '\'' +
                ", valueRoutingNumber='" + valueRoutingNumber + '\'' +
                ", labelSwiftCode='" + labelSwiftCode + '\'' +
                ", valueSwiftCode='" + valueSwiftCode + '\'' +
                ", labelAccountCurrency='" + labelAccountCurrency + '\'' +
                ", valueAccountCurrency='" + valueAccountCurrency + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<PaymentInfo> {

        private static final Map<String, List<String>> addressHeaders = Map.of(
                "fr", List.of("Adresse de Facturation"),
                "en", List.of("Pay To", "Wire To", "ACH Payment Instruction", "Wire Instruction", "Payment",
                        "Payment Address", "Payment Instruction", "Please Wire Funds To"));
        private static final Map<String, List<String>> labelsPaymentTerm = Map.of(
                "fr", List.of("Modalités de Paiement"),
                "en", List.of("Terms", "Payment Terms"));
        private static final Map<String, List<String>> valuesPaymentTerm = Map.of(
                "fr", List.of("Fin du Mois"),
                "en", List.of("[1-5] MD", "Net (7|10|15|30|60|90)( days| )",
                        "([1-9]|[1-2][0-9]|30) (MFI|of Month Following Inv Date)", "(EOM|End of month)",
                        "(Cash|Pay) (on delivery|next delivery|before shipment|in advance|with order)"));
        private static final Map<String, List<String>> labelsPaymentType = Map.of(
                "fr", List.of("Payment de paiement", "Moyen de paiement", "Mode de règlement"),
                "en", List.of("Payment type", "Payment means", "Pay through", "Pay with", "Pay by"));
        private static final Map<String, List<String>> valuesPaymentType = Map.of(
                "fr", List.of("Paypal", "CB", "Virement", "Chèque"),
                "en", List.of("Paypal", "Credit Card", "ACH Transfer", "Wire Transfer", "Bank Transfer", "Cheque"));
        private static final Map<String, List<String>> labelsBankName = Map.of(
                "fr", List.of("Nom de banque"),
                "en", List.of("Bank", "Bank Name"));
        // valueBankName is loaded from bank csv dataset
        private static final Map<String, String> valuesBankName = new HashMap<>();
        private static final Map<String, List<String>> labelsAccountName = Map.of(
                "fr", List.of("Nom du compte"),
                "en", List.of("Account Name", "A/C Name"));
        // valueAccountName is same as Vendor/Company Name
        private static final Map<String, String> valuesAccountName = new HashMap<>();
        private static final Map<String, List<String>> labelsAccountNumber = Map.of(
                "fr", List.of("Numéro de compte"),
                "en", List.of("Account Num", "Account #", "A/C Num", "A/C No"));
        private static final Map<String, List<String>> valuesAccountNumber = Map.of(
                "FR", List.of("[0-9]{12} "),
                "US", List.of("[0-9]{13}"),
                "AE_en", List.of("[0-9]{13}", "[0]{4}[0-9]{9}"));
        private static final Map<String, List<String>> labelsBranchName = Map.of(
                "fr", List.of("Nom de la filiale"),
                "en", List.of("Branch", "Branch Name", "Branch Address"));
        // valueBranchName is loaded from bank csv dataset
        private static final Map<String, String> valuesBranchName = new HashMap<>();
        private static final Map<String, List<String>> labelsIBANNumber = Map.of(
                "fr", List.of("IBAN", "IBAN No", "IBAN Num"),
                "en", List.of("IBAN", "IBAN #", "IBAN No", "IBAN Num"));
        private static final Map<String, List<String>> valuesIBANNumber = Map.of(
                "FR", List.of("FR[0-9]{8}"),
                "US", List.of("US[0-9]{8}"),
                "AE_en", List.of("AE[0-9]{8}", "AE[0]{3}[0-9]{5}"));
        private static final Map<String, List<String>> labelsRoutingNumber = Map.of(
                "fr", List.of("Numéro de routage"),
                "en", List.of("Routing #", "Routing No", "Routing Num", "Routing Code"));
        private static final Map<String, List<String>> valuesRoutingNumber = Map.of(
                "FR", List.of("[0-9]{9}"),
                "AE_en", List.of("[0-9]{9}"));
        private static final Map<String, List<String>> labelsSwiftCode = Map.of(
                "fr", List.of("Code Rapide"),
                "en", List.of("Swift", "Swift #", "Swift Code", "Swift Number"));
        // A SWIFT code (BIC) has 8 or 11 characters: bank, country, location and an optional branch
        private static final Map<String, List<String>> valuesSwiftCode = Map.of(
                "FR", List.of("[A-Z]{4}FR[A-Z0-9]{2}([A-Z0-9]{3})?"),
                "AE_en", List.of("[A-Z]{4}AE[A-Z0-9]{2}([A-Z0-9]{3})?"));
        private static final Map<String, List<String>> labelsAccountCurrency = Map.of(
                "fr", List.of("Devise"),
                "en", List.of("Cur", "CUR", "Currency"));
        // Currency value is used from ctx.getCurrency()

        // Notes: fmt is "csv file, country, language"
        private static final List<List<String>> banksCsvCountryLangList = Arrays.asList(
                Arrays.asList("common/bank/ae_en.csv", "AE_en", "en"),
                Arrays.asList("common/bank/fr.csv", "FR", "fr"));
        // The banks of each language. No code changes these banks.
        private static final Supplier<Map<String, List<Company>>> banksInfo = HelperCommon.loadOnce(
                Generator::loadBanks);

        private static Map<String, List<Company>> loadBanks() throws IOException {
            Map<String, List<Company>> byLanguage = new HashMap<>();
            for (List<String> bankFile : banksCsvCountryLangList) {
                String banksFile = bankFile.get(0);
                String bankCountry = bankFile.get(1);
                List<Company> banks = new ArrayList<>();
                List<CSVRecord> records = HelperCommon.readCsv(banksFile, CSVFormat.newFormat(';').builder()
                        .setQuote('"').setHeader().setSkipHeaderRecord(true).get());
                for (CSVRecord record : records) {
                    String address = record.get("address");
                    Company bankCompany = new Company();
                    bankCompany.setName(record.get("name"));
                    bankCompany.setIndustry("banking");
                    // The generator uses only the name and the first address line of a bank
                    bankCompany.setAddress(new Address(address, "", "", "", address, bankCountry));
                    banks.add(bankCompany);
                }
                byLanguage.put(bankFile.get(2), HelperCommon.requireRows(banks, banksFile));
            }
            return Map.copyOf(byLanguage);
        }

        @Override
        public PaymentInfo generate(GenerationContext ctx) {
            String language = ctx.getLanguage();
            String country = ctx.getCountry();

            // select a random bank
            List<Company> filteredBanksCompanies = banksInfo.get().getOrDefault(language, List.of());
            Company filteredBankCompany = filteredBanksCompanies
                    .get(ctx.getRandom().nextInt(filteredBanksCompanies.size()));

            // select or generate the fields
            String filteredAddressHeader = ctx.pick(addressHeaders.get(language));

            String filteredLabelPaymentTerm = HelperRegex.generate(ctx.pick(labelsPaymentTerm.get(language)),
                    ctx.getRandom());
            String filteredValuePaymentTerm = HelperRegex.generate(ctx.pick(valuesPaymentTerm.get(language)),
                    ctx.getRandom());

            String filteredLabelPaymentType = ctx.pick(labelsPaymentType.get(language));
            String filteredValuePaymentType = ctx.pick(valuesPaymentType.get(language));

            String filteredLabelBankName = ctx.pick(labelsBankName.get(language));
            String filteredValueBankName = filteredBankCompany.getName();

            String filteredLabelAccountName = ctx.pick(labelsAccountName.get(language));
            String filteredValueAccountName = ""; // valueAccountName is same as Vendor/Company Name and assigned later

            String filteredLabelAccountNumber = ctx.pick(labelsAccountNumber.get(language));
            String filteredValueAccountNumber = HelperRegex.generate(ctx.pick(valuesAccountNumber.get(country)),
                    ctx.getRandom());

            String filteredLabelBranchName = ctx.pick(labelsBranchName.get(language));
            String filteredvalueBranchName = filteredBankCompany.getAddress().getLine1();

            String filteredLabelIBANNumber = ctx.pick(labelsIBANNumber.get(language));
            String filteredValueIBANNumber = HelperRegex.generate(ctx.pick(valuesIBANNumber.get(country)),
                    ctx.getRandom())
                    + filteredValueAccountNumber; // IBAN number uses the Account Number as a suffix

            String filteredLabelRoutingNumber = ctx.pick(labelsRoutingNumber.get(language));
            String filteredValueRoutingNumber = HelperRegex.generate(ctx.pick(valuesRoutingNumber.get(country)),
                    ctx.getRandom());

            String filteredLabelSwiftCode = ctx.pick(labelsSwiftCode.get(language));
            String filteredValueSwiftCode = HelperRegex.generate(ctx.pick(valuesSwiftCode.get(country)),
                    ctx.getRandom());

            String filteredLabelAccountCurrency = ctx.pick(labelsAccountCurrency.get(language));
            String filteredValueAccountCurrency = ctx.getCurrency();

            return new PaymentInfo(filteredAddressHeader,
                    filteredLabelPaymentTerm,
                    filteredValuePaymentTerm,
                    filteredLabelPaymentType,
                    filteredValuePaymentType,
                    filteredLabelBankName,
                    filteredValueBankName,
                    filteredLabelAccountName,
                    filteredValueAccountName,
                    filteredLabelAccountNumber,
                    filteredValueAccountNumber,
                    filteredLabelBranchName,
                    filteredvalueBranchName,
                    filteredLabelIBANNumber,
                    filteredValueIBANNumber,
                    filteredLabelRoutingNumber,
                    filteredValueRoutingNumber,
                    filteredLabelSwiftCode,
                    filteredValueSwiftCode,
                    filteredLabelAccountCurrency,
                    filteredValueAccountCurrency);
        }

    }
}
