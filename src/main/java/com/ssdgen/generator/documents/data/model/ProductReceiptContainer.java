package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The product lines of a receipt. Each total is the sum of the rounded line amounts. All products of a receipt have
 * the same tax rate, because the GST summary of the receipt has one row (RCPT-1).
 */
public class ProductReceiptContainer {

    private List<Product> products = new ArrayList<Product>();
    private BigDecimal totalTaxRate;
    private int totalItems;
    private int totalQty;
    private String currency;
    private final String nameHead;
    private final String qtyHead;
    private final String unitPriceHead;
    private final String taxRateHead;
    private final String taxHead;
    private final String lineTotalHead;
    private final String totalHead;
    private final String taxTotalHead;
    private final String withTaxTotalHead;
    private final String snHead;
    private String discountHead;
    private String roundedHead;
    private String roundingHead;
    private String cashHead;
    private String changeHead;
    private final String qtyTotalHead;
    private final String itemsTotalHead;
    private final String GSTHead;
    private Boolean roundAvailable;
    private Boolean discountAvailable;
    private Boolean totaltaxAvailable;
    // Added
    private float totalEcoParticipation;
    private BigDecimal totalDiscount = BigDecimal.ZERO;
    private String totalRounded;
    private String totalRounding;
    private String cash;
    private String change;
    private float totalShippingCost;

    public ProductReceiptContainer(String currency, String nameHead, String qtyHead, String unitPriceHead,
            String taxRateHead,
            String taxHead, String lineTotalHead, String totalHead, String taxTotalHead, String withTaxTotalHead,
            String snHead,
            String discountHead, String roundedHead, String roundingHead, String cashHead, String changeHead,
            String qtyTotalHead, String itemsTotalHead, String GSTHead) {
        this.setCurrency(currency);
        this.nameHead = nameHead;
        this.qtyHead = qtyHead;
        this.unitPriceHead = unitPriceHead;
        this.taxRateHead = taxRateHead;
        this.taxHead = taxHead;
        this.lineTotalHead = lineTotalHead;
        this.totalHead = totalHead;
        this.taxTotalHead = taxTotalHead;
        this.withTaxTotalHead = withTaxTotalHead;
        this.snHead = snHead;
        this.discountHead = discountHead;
        this.roundedHead = roundedHead;
        this.roundingHead = roundingHead;
        this.cashHead = cashHead;
        this.changeHead = changeHead;
        this.qtyTotalHead = qtyTotalHead;
        this.itemsTotalHead = itemsTotalHead;
        this.GSTHead = GSTHead;
    }

    public void addProduct(Product product) {
        products.add(product);
        totalItems += 1;
        totalQty += product.getQuantity();
    }

    public List<Product> getProducts() {
        return products;
    }

    public void setProducts(List<Product> products) {
        this.products = products;
    }

    public BigDecimal getTotalWithTax() {
        return ProductContainer.sum(products, Product::getTotalPriceWithTax);
    }

    public String getFmtTotalWithTax() {
        return String.format("%.2f", this.getTotalWithTax());
    }

    // The amount to pay before the rounding: the total with tax minus the discount
    public BigDecimal getTotalWithTaxAndDiscount() {
        return this.getTotalWithTax().subtract(totalDiscount);
    }

    public String getFmtTotalWithTaxAndDiscount() {
        return String.format("%.2f", this.getTotalWithTaxAndDiscount());
    }

    public BigDecimal getTotal() {
        return ProductContainer.sum(products, Product::getTotalPrice);
    }

    public String getFmtTotal() {
        return String.format("%.2f", this.getTotal());
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getTotalTax() {
        return ProductContainer.sum(products, Product::getTotalTax);
    }

    public String getFmtTotalTax() {
        return String.format("%.2f", this.getTotalTax());
    }

    public String getNameHead() {
        return nameHead;
    }

    public String getQtyHead() {
        return qtyHead;
    }

    public String getUPHead() {
        return unitPriceHead;
    }

    public String getTaxRateHead() {
        return taxRateHead;
    }

    public String getTaxHead() {
        return taxHead;
    }

    public String getsnHead() {
        return snHead;
    }

    public String getLineTotalHead() {
        return lineTotalHead;
    }

    public String getTotalHead() {
        return totalHead;
    }

    public String getTaxTotalHead() {
        return taxTotalHead;
    }

    public String getWithTaxTotalHead() {
        return withTaxTotalHead;
    }

    public String getDiscountHead() {
        return discountHead;
    }

    public BigDecimal getTotalDiscount() {
        return totalDiscount;
    }

    public String getFmtTotalDiscount() {
        return String.format("%.2f", this.getTotalDiscount());
    }

    public void setDiscountHead(String discountHead) {
        this.discountHead = discountHead;
    }

    public void setTotalDiscount(BigDecimal totalDiscount) {
        this.totalDiscount = totalDiscount;
    }

    public String getRoundedHead() {
        return roundedHead;
    }

    public String getTotalRounded() {
        return totalRounded;
    }

    public void setRoundedHead(String roundedHead) {
        this.roundedHead = roundedHead;
    }

    public void setTotalRounded(String totalRounded) {
        this.totalRounded = totalRounded;
    }

    public String getRoundingHead() {
        return roundingHead;
    }

    public String getTotalRounding() {
        return totalRounding;
    }

    public void setRoundingHead(String roundingHead) {
        this.roundingHead = roundingHead;
    }

    public void setTotalRounding(String totalRounding) {
        this.totalRounding = totalRounding;
    }

    public String getCashHead() {
        return cashHead;
    }

    public String getChangeHead() {
        return changeHead;
    }

    public String getCash() {
        return cash;
    }

    public String getChange() {
        return change;
    }

    public void setCashHead(String cashHead) {
        this.cashHead = cashHead;
    }

    public void setChangeHead(String changeHead) {
        this.changeHead = changeHead;
    }

    public void setCash(String cash) {
        this.cash = cash;
    }

    public void setChange(String change) {
        this.change = change;
    }

    public BigDecimal getTotalTaxRate() {
        return totalTaxRate;
    }

    public int getTotalItems() {
        return totalItems;
    }

    public int getTotalQty() {
        return totalQty;
    }

    public void setTotalTaxRate(BigDecimal totalTaxRate) {
        this.totalTaxRate = totalTaxRate;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }

    public void setTotalQty(int totalQty) {
        this.totalQty = totalQty;
    }

    public String getQtyTotalHead() {
        return qtyTotalHead;
    }

    public String getItemsTotalHead() {
        return itemsTotalHead;
    }

    public String getGSTHead() {
        return GSTHead;
    }

    public void setRoundAvailable(Boolean roundAvailable) {
        this.roundAvailable = roundAvailable;
    }

    public void setDiscountAvailable(Boolean discountAvailable) {
        this.discountAvailable = discountAvailable;
    }

    public void setTotaltaxAvailable(Boolean totaltaxAvailable) {
        this.totaltaxAvailable = totaltaxAvailable;
    }

    public Boolean getRoundAvailable() {
        return roundAvailable;
    }

    public Boolean getDiscountAvailable() {
        return discountAvailable;
    }

    public Boolean getTotaltaxAvailable() {
        return totaltaxAvailable;
    }

    @Override
    public String toString() {
        return "ProductContainer{" +
                "products=" + products +
                ", totalWithTax=" + getTotalWithTax() +
                ", total=" + getTotal() +
                '}';
    }

    public static class Generator implements ModelGenerator<ProductReceiptContainer> {

        static final Map<String, List<String>> nameHeads = Map.of(
                "fr", List.of("Désignation", "Description", "Désignation du Produit"),
                "en", List.of("Descriptions", "Product Description"));
        static final Map<String, List<String>> snHeads = Map.of(
                "fr", List.of("Non.", "S.Non.", "Numéro de série"),
                "en", List.of("No.", "S.No.", "Serial Number"));
        static final Map<String, List<String>> qtyHeads = Map.of(
                "fr", List.of("Qté", "Quantité"),
                "en", List.of("Qty", "Quantity"));
        static final Map<String, List<String>> unitPriceHeads = Map.of(
                "fr", List.of("Prix Unitaire", "P.U. HT", "P.U."),
                "en", List.of("U.P.", "Unit Price", "Price per unit"));
        static final Map<String, List<String>> taxRateHeads = Map.of(
                "fr", List.of("Taux", "%", "Taux de TVA"),
                "en", List.of("VAT", "%", "VAT Rate"));
        static final Map<String, List<String>> taxHeads = Map.of(
                "fr", List.of("TVA", "Montant TVA"),
                "en", List.of("VAT", "VAT Amount"));
        static final Map<String, List<String>> lineTotalHeads = Map.of(
                "fr", List.of("Montant H.T.", "Montant HT"),
                "en", List.of("Amount", "Total"));
        static final Map<String, List<String>> totalHeads = Map.of(
                "fr", List.of("Montant H.T.", "Montant HT"),
                "en", List.of("Amount", "Total", "Total without tax"));
        static final Map<String, List<String>> taxTotalHeads = Map.of(
                "fr", List.of("Montant TVA", "TVA"),
                "en", List.of("VAT Amount", "Tax Amount", "Total Tax"));
        static final Map<String, List<String>> withTaxTotalHeads = Map.of(
                "fr", List.of("Montant TTC", "Total TTC", "Net à payer"),
                "en", List.of("Total Amount", "Amount to pay", "Total Net", "Total Sales", "Total", "TOTAL AMT",
                        "GRAND TOTAL"));
        ////
        static final Map<String, List<String>> discountHeads = Map.of(
                "fr", List.of("TOTAL REMISE IMMEDIATE"),
                "en", List.of("@DISC", "Discount", "DISC"));
        static final Map<String, List<String>> roundingHeads = Map.of(
                "fr", List.of("Arrondi"),
                "en", List.of("Rounding adj", "Rounding Adjustment", "Rounding"));
        static final Map<String, List<String>> roundedHeads = Map.of(
                "fr", List.of("Total arrondi"),
                "en", List.of("Rounded total", "Total Rounded", "Total", "Total Sales"));
        static final Map<String, List<String>> cashHeads = Map.of(
                "fr", List.of("ESPECES", "Reçu"),
                "en", List.of("Cash", "Cash Received", "Cash Tendered"));
        static final Map<String, List<String>> changeHeads = Map.of(
                "fr", List.of("Votre monnaie", "Rendu"),
                "en", List.of("CHANGE", "Change"));
        static final Map<String, List<String>> qtyTotalHeads = Map.of(
                "fr", List.of("Qté(s)"),
                "en", List.of("Total Qty", "Qty(s)"));
        static final Map<String, List<String>> itemsTotalHeads = Map.of(
                "fr", List.of("Article(s)"),
                "en", List.of("Total Items", "Item(s)"));
        private static final Map<String, String> withoutGSTtotalHeads = new LinkedHashMap<>();
        private static final Map<String, String> withGSTtotalHeads = new LinkedHashMap<>();
        static final Map<String, List<String>> GSTHeads = Map.of(
                "fr", List.of("Code TVA", "TVA"),
                "en", List.of("Total GST", "GST Summary", "GST"));

        static {
            withoutGSTtotalHeads.put("SUB TOTAL", "fr");

            withoutGSTtotalHeads.put("Total Sales", "en");
            withoutGSTtotalHeads.put("SUB TOTAL", "en");
            withoutGSTtotalHeads.put("Total Sales(Excluding GST)", "en");
        }

        static {
            withGSTtotalHeads.put("Total Sales(Including GST)", "fr");

            withGSTtotalHeads.put("Total (incl GST)", "en");
            withGSTtotalHeads.put("Total Sales(Inclusive of GST)", "en");
            withGSTtotalHeads.put("Total Sales(Including GST)", "en");
            withGSTtotalHeads.put("Total", "en");
        }

        @Override
        public ProductReceiptContainer generate(GenerationContext ctx) {
            String language = ctx.getLanguage();
            int maxProduct = 6;
            List<Product> products = ProductContainer.Generator.productsOf(language);
            ProductReceiptContainer productContainer = new ProductReceiptContainer(ctx.getCurrency(),
                    ctx.pick(nameHeads.get(language)), ctx.pick(qtyHeads.get(language)),
                    ctx.pick(unitPriceHeads.get(language)), ctx.pick(taxRateHeads.get(language)),
                    ctx.pick(taxHeads.get(language)), ctx.pick(lineTotalHeads.get(language)),
                    ctx.pick(totalHeads.get(language)), ctx.pick(taxTotalHeads.get(language)),
                    ctx.pick(withTaxTotalHeads.get(language)), ctx.pick(snHeads.get(language)),
                    ctx.pick(discountHeads.get(language)), ctx.pick(roundedHeads.get(language)),
                    ctx.pick(roundingHeads.get(language)), ctx.pick(cashHeads.get(language)),
                    ctx.pick(changeHeads.get(language)), ctx.pick(qtyTotalHeads.get(language)),
                    ctx.pick(itemsTotalHeads.get(language)), ctx.pick(GSTHeads.get(language)));
            // taxRate from 0% to 20%, the same for all products of the receipt
            BigDecimal taxRate = BigDecimal.valueOf(ctx.getRandom().nextInt(21), 2);
            productContainer.setTotalTaxRate(taxRate);
            int productCount = ctx.getRandom().nextInt(maxProduct) + 1;
            for (int i = 0; i < productCount; i++) {
                int maxQuantity = 5;
                Product electibleProduct = products.get(ctx.getRandom().nextInt(products.size())).copy();
                electibleProduct.setQuantity(ctx.getRandom().nextInt(maxQuantity - 1) + 1);
                electibleProduct.setCurrency(ctx.getCurrency());
                electibleProduct.setTaxRate(taxRate);

                productContainer.addProduct(electibleProduct);
            }
            /// Bollans Availables
            Boolean discountAvailable = ctx.getRandom().nextBoolean();
            Boolean roundAvailable = ctx.getRandom().nextBoolean();
            Boolean totalTaxAvailable = ctx.getRandom().nextBoolean();
            productContainer.setDiscountAvailable(discountAvailable);
            productContainer.setRoundAvailable(roundAvailable);
            productContainer.setTotaltaxAvailable(totalTaxAvailable);

            /// discount: 0, or up to 40% of the total with tax
            if (discountAvailable && ctx.getRandom().nextBoolean()) {
                BigDecimal part = BigDecimal.valueOf(ctx.getRandom().nextFloat() * 0.4);
                productContainer.setTotalDiscount(
                        productContainer.getTotalWithTax().multiply(part).setScale(2, RoundingMode.HALF_UP));
            }
            /// the amount to pay
            BigDecimal total = productContainer.getTotalWithTaxAndDiscount();

            /// Rounded: down to 0.10 for some receipts
            if (roundAvailable) {
                BigDecimal rounded = ctx.getRandom().nextBoolean() ? total.setScale(1, RoundingMode.DOWN) : total;
                productContainer.setTotalRounded(String.format("%.2f", rounded));
                // Rounding
                productContainer.setTotalRounding(String.format("%.2f", total.subtract(rounded)));
                total = rounded;
            }
            // Cash: the amount to pay, rounded up to a whole unit
            BigDecimal cash = total.setScale(0, RoundingMode.UP);
            productContainer.setCash(String.format("%.2f", cash));

            // Change
            productContainer.setChange(String.format("%.2f", cash.subtract(total)));

            return productContainer;
        }

    }

}
