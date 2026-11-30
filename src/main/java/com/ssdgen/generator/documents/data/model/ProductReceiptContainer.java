package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
        return String.format("%.2f", this.getTotalWithTax()) + " " + currency;
    }

    // The amount to pay before the rounding: the total with tax minus the discount
    public BigDecimal getTotalWithTaxAndDiscount() {
        return this.getTotalWithTax().subtract(totalDiscount);
    }

    public String getFmtTotalWithTaxAndDiscount() {
        return String.format("%.2f", this.getTotalWithTaxAndDiscount()) + " " + currency;
    }

    public BigDecimal getTotal() {
        return ProductContainer.sum(products, Product::getTotalPrice);
    }

    public String getFmtTotal() {
        return String.format("%.2f", this.getTotal()) + " " + currency;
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
        return String.format("%.2f", this.getTotalTax()) + " " + currency;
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

        private static final Map<String, String> nameHeads = new LinkedHashMap<>();
        private static final Map<String, String> qtyHeads = new LinkedHashMap<>();
        private static final Map<String, String> unitPriceHeads = new LinkedHashMap<>();
        private static final Map<String, String> taxRateHeads = new LinkedHashMap<>();
        private static final Map<String, String> taxHeads = new LinkedHashMap<>();
        private static final Map<String, String> lineTotalHeads = new LinkedHashMap<>();
        private static final Map<String, String> snHeads = new LinkedHashMap<>();
        private static final Map<String, String> totalHeads = new LinkedHashMap<>();
        private static final Map<String, String> taxTotalHeads = new LinkedHashMap<>();
        private static final Map<String, String> withTaxTotalHeads = new LinkedHashMap<>();
        ////
        private static final Map<String, String> discountHeads = new LinkedHashMap<>();
        private static final Map<String, String> roundingHeads = new LinkedHashMap<>();
        private static final Map<String, String> roundedHeads = new LinkedHashMap<>();
        private static final Map<String, String> cashHeads = new LinkedHashMap<>();
        private static final Map<String, String> changeHeads = new LinkedHashMap<>();
        private static final Map<String, String> qtyTotalHeads = new LinkedHashMap<>();
        private static final Map<String, String> itemsTotalHeads = new LinkedHashMap<>();
        private static final Map<String, String> withoutGSTtotalHeads = new LinkedHashMap<>();
        private static final Map<String, String> withGSTtotalHeads = new LinkedHashMap<>();
        private static final Map<String, String> GSTHeads = new LinkedHashMap<>();

        static {
            nameHeads.put("Désignation", "fr");
            nameHeads.put("Description", "fr");
            nameHeads.put("Désignation du Produit", "fr");

            nameHeads.put("Descriptions", "en");
            nameHeads.put("Product Description", "en");
        }

        static {
            snHeads.put("Non.", "fr");
            snHeads.put("S.Non.", "fr");
            snHeads.put("Numéro de série", "fr");

            snHeads.put("No.", "en");
            snHeads.put("S.No.", "en");
            snHeads.put("Serial Number", "en");
        }

        static {
            qtyHeads.put("Qté", "fr");
            qtyHeads.put("Quantité", "fr");

            qtyHeads.put("Qty", "en");
            qtyHeads.put("Quantity", "en");
        }

        static {
            unitPriceHeads.put("UP", "fr");
            unitPriceHeads.put("Prix Unitaire", "fr");
            unitPriceHeads.put("P.U. HT", "fr");
            unitPriceHeads.put("P.U.", "fr");

            unitPriceHeads.put("U.P.", "en");
            unitPriceHeads.put("Unit Price", "en");
            unitPriceHeads.put("Price per unit", "en");
        }

        static {
            taxRateHeads.put("Taux", "fr");
            taxRateHeads.put("%", "fr");
            taxRateHeads.put("Taux de TVA", "fr");

            taxRateHeads.put("VAT", "en");
            taxRateHeads.put("%", "en");
            taxRateHeads.put("vAT Rate", "en");
        }

        static {
            taxHeads.put("TVA", "fr");
            taxHeads.put("Montant TVA", "fr");

            taxHeads.put("VAT", "en");
            taxHeads.put("VAT Amount", "en");
        }

        static {
            lineTotalHeads.put("Montant H.T.", "fr");
            lineTotalHeads.put("Montant HT", "fr");

            lineTotalHeads.put("Amount", "en");
            lineTotalHeads.put("Total", "en");
        }

        static {
            totalHeads.put("Montant H.T.", "fr");
            totalHeads.put("Montant HT", "fr");

            totalHeads.put("Amount", "en");
            totalHeads.put("Total", "en");
            totalHeads.put("Total without tax", "en");
        }

        static {
            taxTotalHeads.put("Montant TVA", "fr");
            taxTotalHeads.put("TVA", "fr");

            taxTotalHeads.put("VAT Amount", "en");
            taxTotalHeads.put("Tax Amount", "en");
            taxTotalHeads.put("Total Tax", "en");
        }

        static {
            withTaxTotalHeads.put("Montant TTC", "fr");
            withTaxTotalHeads.put("Total TTC", "fr");
            withTaxTotalHeads.put("Net à payer", "fr");

            withTaxTotalHeads.put("Total Amount", "en");
            withTaxTotalHeads.put("Amount to pay", "en");
            withTaxTotalHeads.put("Total Net", "en");
            withTaxTotalHeads.put("Total Sales", "en");
            withTaxTotalHeads.put("Total", "en");
            withTaxTotalHeads.put("TOTAL AMT", "en");
            withTaxTotalHeads.put("GRAND TOTAL", "en");

        }

        static {
            discountHeads.put("TOTAL REMISE IMMEDIATE", "fr");

            discountHeads.put("@DISC", "en");
            discountHeads.put("Discount", "en");
            discountHeads.put("DISC", "en");
        }

        static {
            roundingHeads.put("Arrondi", "fr");

            roundingHeads.put("Rounding adj", "en");
            roundingHeads.put("Rounding Adjustment", "en");
            roundingHeads.put("Rounding", "en");
        }

        static {
            roundedHeads.put("Total", "fr");

            roundedHeads.put("Rounded total", "en");
            roundedHeads.put("Total Rounded", "en");
            roundedHeads.put("Total", "en");
            roundedHeads.put("Total Sales", "en");
        }

        static {
            cashHeads.put("ESPECES", "fr");
            cashHeads.put("Reçu", "fr");

            cashHeads.put("Cash", "en");
            cashHeads.put("Cash Received", "en");
            cashHeads.put("Cash Tendered", "en");
        }

        static {
            changeHeads.put("Votre monnaie", "fr");
            changeHeads.put("Rendu", "fr");

            changeHeads.put("CHANGE", "en");
            changeHeads.put("Change", "en");
        }

        static {
            qtyTotalHeads.put("Qty(s)", "fr");

            qtyTotalHeads.put("Total Qty", "en");
            qtyTotalHeads.put("Qty(s)", "en");
        }

        static {
            itemsTotalHeads.put("Article(s)", "fr");

            itemsTotalHeads.put("Total Items", "en");
            itemsTotalHeads.put("Item(s)", "en");
        }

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

        static {
            GSTHeads.put("Code TVA", "fr");
            GSTHeads.put("TVA", "fr");

            GSTHeads.put("Total GST", "en");
            GSTHeads.put("GST Summary", "en");
            GSTHeads.put("GST", "en");
        }

        @Override
        public ProductReceiptContainer generate(GenerationContext ctx) {

            List<String> localNameHeads = nameHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localQtyHeads = qtyHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localUPHeads = unitPriceHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localTaxRateHeads = taxRateHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localTaxHeads = taxHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localLineTotalHeads = lineTotalHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localTotalHeads = totalHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localTaxTotalHeads = taxTotalHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localWithTaxTotalHeads = withTaxTotalHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localSNHeads = snHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localDiscountHeads = discountHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localroundedHeads = roundedHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localroundingHeads = roundingHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localCashHeads = cashHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localChangeHeads = changeHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            List<String> localqtyTotalHeads = qtyTotalHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localitemsTotalHeads = itemsTotalHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            List<String> localGSTHeads = GSTHeads.entrySet().stream()
                    .filter(entry -> entry.getValue().equals(ctx.getLanguage())).map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            int idxL = ctx.getRandom().nextInt(localQtyHeads.size());
            int idxD = ctx.getRandom().nextInt(localDiscountHeads.size());
            int idxRed = ctx.getRandom().nextInt(localroundedHeads.size());
            int idxRing = ctx.getRandom().nextInt(localroundingHeads.size());
            int idxCsh = ctx.getRandom().nextInt(localCashHeads.size());
            int idxCh = ctx.getRandom().nextInt(localChangeHeads.size());

            int idxTQty = ctx.getRandom().nextInt(localqtyTotalHeads.size());
            int idxTItm = ctx.getRandom().nextInt(localitemsTotalHeads.size());
            int idxGST = ctx.getRandom().nextInt(localGSTHeads.size());

            int maxProduct = 6;
            List<Product> products = ProductContainer.Generator.productsOf("en");
            ProductReceiptContainer productContainer = new ProductReceiptContainer(ctx.getCurrency(),
                    localNameHeads.get(idxL), localQtyHeads.get(idxL),
                    localUPHeads.get(idxL), localTaxRateHeads.get(idxL), localTaxHeads.get(idxL),
                    localLineTotalHeads.get(idxL),
                    localTotalHeads.get(idxL), localTaxTotalHeads.get(idxL), localWithTaxTotalHeads.get(idxL),
                    localSNHeads.get(idxL), localDiscountHeads.get(idxD),
                    localroundedHeads.get(idxRed), localroundingHeads.get(idxRing), localCashHeads.get(idxCsh),
                    localChangeHeads.get(idxCh),
                    localqtyTotalHeads.get(idxTQty), localitemsTotalHeads.get(idxTItm), localGSTHeads.get(idxGST));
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
