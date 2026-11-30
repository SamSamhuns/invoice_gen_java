package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import net.datafaker.Faker;

import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class Client {

    private static final Logger LOGGER = Logger.getLogger(Client.class.getName());

    private IDNumbers idNumbers;

    private String billingHead;
    private String billingName;
    private Address billingAddress;
    private ContactNumber billingContactNumber;

    private String shippingHead;
    private String shippingName;
    private Address shippingAddress;
    private ContactNumber shippingContactNumber;

    public Client(String billingHead, String billingName, Address billingAddress, ContactNumber billingContactNumber,
            String shippingHead, String shippingName, Address shippingAddress, ContactNumber shippingContactNumber) {
        this.billingHead = billingHead;
        this.billingName = billingName;
        this.billingAddress = billingAddress;
        this.billingContactNumber = billingContactNumber;
        this.shippingHead = shippingHead;
        this.shippingName = shippingName;
        this.shippingAddress = shippingAddress;
        this.shippingContactNumber = shippingContactNumber;
        // Note idNumbers must be assigned later
    }

    public IDNumbers getIdNumbers() {
        return idNumbers;
    }

    public void setIdNumbers(IDNumbers idNumbers) {
        this.idNumbers = idNumbers;
    }

    public String getBillingHead() {
        return billingHead;
    }

    public void setBillingHead(String billingHead) {
        this.billingHead = billingHead;
    }

    public String getBillingName() {
        return billingName;
    }

    public void setBillingName(String billingName) {
        this.billingName = billingName;
    }

    public Address getBillingAddress() {
        return billingAddress;
    }

    public void setBillingAddress(Address billingAddress) {
        this.billingAddress = billingAddress;
    }

    public ContactNumber getBillingContactNumber() {
        return billingContactNumber;
    }

    public void setBillingContactNumber(ContactNumber billingContactNumber) {
        this.billingContactNumber = billingContactNumber;
    }

    public String getShippingHead() {
        return shippingHead;
    }

    public void setShippingHead(String shippingHead) {
        this.shippingHead = shippingHead;
    }

    public String getShippingName() {
        return shippingName;
    }

    public void setShippingName(String shippingName) {
        this.shippingName = shippingName;
    }

    public Address getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(Address shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public ContactNumber getShippingContactNumber() {
        return shippingContactNumber;
    }

    public void setShippingContactNumber(ContactNumber shippingContactNumber) {
        this.shippingContactNumber = shippingContactNumber;
    }

    @Override
    public String toString() {
        return "Client{" +
                "idNumbers='" + idNumbers + '\'' +
                "billingHead='" + billingHead + '\'' +
                ", billingName=" + billingName +
                ", billingAddress=" + billingAddress +
                ", billingContactNumber=" + billingContactNumber +
                "shippingHead='" + shippingHead + '\'' +
                ", shippingName=" + shippingName +
                ", shippingAddress=" + shippingAddress +
                ", shippingContactNumber=" + shippingContactNumber +
                '}';
    }

    public static class Generator implements ModelGenerator<Client> {

        // billingHeads and shippingHeads must have the same number of corresponding values for each language
        private static final Map<String, List<String>> billingHeads = Map.of(
                "fr", List.of("Destinataire", "Adresse Facturation", "Adresse de Facturation"),
                "en", List.of("Invoice To", "Invoiced To", "Invoice Address", "Bill To", "Billed To", "Billing Address",
                        "Sold To", "Buyer", "Purchaser", "Customer"));
        private static final Map<String, List<String>> shippingHeads = Map.of(
                "fr", List.of("Livraison à", "Adresse Livraison", "Adresse de Livraison"),
                "en", List.of("Delivery To", "Deliver To", "Delivery Address", "Ship To", "Shipped To",
                        "Shipping Address", "Send To", "Shipping Receiver", "Delivery Receiver", "Shipping Location"));

        @Override
        public Client generate(GenerationContext ctx) {
            Faker faker = new Faker(Locale.forLanguageTag(ctx.getLocale()), ctx.getRandom());
            String billingName = faker.name().fullName();
            String shippingName = billingName;
            Address billingAddress = new Address.Generator().generate(ctx);
            Address shippingAddress = billingAddress;
            ContactNumber billingContactNumber = new ContactNumber.Generator().generate(ctx);
            ContactNumber shippingContactNumber = billingContactNumber;

            // shippingAddress & shippingContactNumber is different
            if (ctx.getRandom().nextInt(100) < 20) {
                shippingAddress = new Address.Generator().generate(ctx);
                shippingContactNumber = new ContactNumber.Generator().generate(ctx);
            }
            // shippingName is different
            if (ctx.getRandom().nextInt(100) < 10) {
                shippingName = faker.name().fullName();
            }
            // shippingName is set to same as billing and Address is empty
            if (ctx.getRandom().nextInt(100) < 10) {
                shippingName = "Same as Billing Address";
                shippingAddress = new Address("", "", "", "", "", "");
                shippingContactNumber = new ContactNumber("", "", "", "");
            }

            // For Address Heads
            List<String> localizedBillHeads = billingHeads.get(ctx.getLanguage());
            List<String> localizedShipHeads = shippingHeads.get(ctx.getLanguage());
            assert localizedBillHeads.size() == localizedShipHeads.size();
            int idxA = ctx.getRandom().nextInt(localizedBillHeads.size()); // Note: Only one index for both shipping &
                                                                           // billing, to retrieve similar format heads!
            Client genClient = new Client(
                    localizedBillHeads.get(idxA), billingName, billingAddress, billingContactNumber,
                    localizedShipHeads.get(idxA), shippingName, shippingAddress, shippingContactNumber);

            // shippingAddress is not present
            if (ctx.getRandom().nextInt(100) < 5) {
                genClient.setShippingHead("");
                genClient.setShippingName("");
                genClient.setShippingAddress(new Address("", "", "", "", "", ""));
                genClient.setShippingContactNumber(new ContactNumber("", "", "", ""));
            }
            // assign idNumbers, ie. vatLabel and vatValue
            genClient.setIdNumbers(new IDNumbers.Generator().generate(ctx));

            return genClient;
        }
    }
}
