package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.data.helper.HelperRegex;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;

import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/** The product lines of an invoice. Each total is the sum of the rounded line amounts (VAL-1). */
public class ProductContainer {

    private List<Product> products = new ArrayList<Product>();
    private float totalShippingCost;

    private String currency;
    private Boolean discountAvailable;
    private Boolean taxAvailable;
    private Boolean shippingCostAvailable;
    // display field heads, must be set in constructor //
    private final String nameHead;
    private final String codeHead;
    private final String qtyHead;
    private final String qtySuffix;
    private final String unitPriceHead;
    private final String lineTotalHead;
    private final String snHead;
    // tax & discount rate & total heads
    private final String taxHead;
    private final String taxRateHead;
    private final String taxRateTotalHead;
    private final String taxTotalHead;
    private final String discountHead;
    private final String discountRateTotalHead;
    private final String discountRateHead;
    private final String discountTotalHead;
    // totals with tax, discount and both
    private final String totalHead;
    private final String withTaxTotalHead;
    private final String withDiscountTotalHead;
    private final String withTaxAndDiscountTotalHead;

    public ProductContainer(String currency, String nameHead, String codeHead, String qtyHead, String qtySuffix,
            String unitPriceHead, String lineTotalHead, String snHead,
            String taxHead, String taxRateHead, String taxRateTotalHead, String taxTotalHead,
            String discountHead, String discountRateHead, String discountRateTotalHead, String discountTotalHead,
            String totalHead, String withTaxTotalHead, String withDiscountTotalHead,
            String withTaxAndDiscountTotalHead) {
        this.setCurrency(currency);
        this.nameHead = nameHead;
        this.codeHead = codeHead;
        this.qtyHead = qtyHead;
        this.qtySuffix = qtySuffix;
        this.unitPriceHead = unitPriceHead;
        this.lineTotalHead = lineTotalHead;
        this.snHead = snHead;

        this.taxHead = taxHead;
        this.taxRateHead = taxRateHead;
        this.taxRateTotalHead = taxRateTotalHead;
        this.taxTotalHead = taxTotalHead;

        this.discountHead = discountHead;
        this.discountRateHead = discountRateHead;
        this.discountRateTotalHead = discountRateTotalHead;
        this.discountTotalHead = discountTotalHead;

        this.totalHead = totalHead;
        this.withTaxTotalHead = withTaxTotalHead;
        this.withDiscountTotalHead = withDiscountTotalHead;
        this.withTaxAndDiscountTotalHead = withTaxAndDiscountTotalHead;
    }

    public void addProduct(Product product) {
        products.add(product);
    }

    /** The sum of one line amount over the products. The receipt totals use it too. */
    static BigDecimal sum(List<Product> products, Function<Product, BigDecimal> lineAmount) {
        return products.stream().map(lineAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<Product> getProducts() {
        return products;
    }

    public void setProducts(List<Product> products) {
        this.products = products;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    // getter only field heads

    public String getNameHead() {
        return nameHead;
    }

    public String getCodeHead() {
        return codeHead;
    }

    public String getQtyHead() {
        return qtyHead;
    }

    public String getQtySuffix() {
        return qtySuffix;
    }

    public String getUPHead() {
        return unitPriceHead;
    }

    public String getLineTotalHead() {
        return lineTotalHead;
    }

    public String getsnHead() {
        return snHead;
    }

    // Total base

    public BigDecimal getTotal() {
        return sum(products, Product::getTotalPrice);
    }

    public String getFmtTotal() {
        return String.format("%.2f", this.getTotal());
    }

    // Total with tax

    public BigDecimal getTotalWithTax() {
        return sum(products, Product::getTotalPriceWithTax);
    }

    public String getFmtTotalWithTax() {
        return String.format("%.2f", this.getTotalWithTax());
    }

    // Total with discount

    public BigDecimal getTotalWithDiscount() {
        return sum(products, Product::getTotalPriceWithDiscount);
    }

    public String getFmtTotalWithDiscount() {
        return String.format("%.2f", this.getTotalWithDiscount());
    }

    // Total with tax and discount

    public BigDecimal getTotalWithTaxAndDiscount() {
        return sum(products, Product::getTotalPriceWithTaxAndDiscount);
    }

    public String getFmtTotalWithTaxAndDiscount() {
        return String.format("%.2f", this.getTotalWithTaxAndDiscount());
    }

    // shipping cost

    public float gettotalShippingCost() {
        return totalShippingCost;
    }

    public String getFmttotalShippingCost() {
        return String.format("%.2f", this.gettotalShippingCost());
    }

    public void settotalShippingCost(float totalShippingCost) {
        this.totalShippingCost = totalShippingCost;
    }

    // tax calc from existing values

    public BigDecimal getTotalTax() {
        return sum(products, Product::getTotalTax);
    }

    public String getFmtTotalTax() {
        return String.format("%.2f", this.getTotalTax());
    }

    public BigDecimal getTotalTaxRate() {
        return this.getTotalTax().divide(this.getTotal(), MathContext.DECIMAL64);
    }

    public String getFmtTotalTaxRate() {
        return String.format("%.2f", this.getTotalTaxRate().movePointRight(2)) + "%";
    }

    // discount calc from existing values

    public BigDecimal getTotalDiscount() {
        return sum(products, Product::getTotalDiscount);
    }

    public String getFmtTotalDiscount() {
        return String.format("%.2f", this.getTotalDiscount());
    }

    public BigDecimal getTotalDiscountRate() {
        return this.getTotalDiscount().divide(this.getTotal(), MathContext.DECIMAL64);
    }

    public String getFmtTotalDiscountRate() {
        return String.format("%.2f", this.getTotalDiscountRate().movePointRight(2)) + "%";
    }

    // tax getter heads //

    public String getTaxHead() {
        return taxHead;
    }

    public String getTaxRateHead() {
        return taxRateHead;
    }

    public String getTaxRateTotalHead() {
        return taxRateTotalHead;
    }

    public String getTaxTotalHead() {
        return taxTotalHead;
    }

    // discount getter heads //

    public String getDiscountHead() {
        return discountHead;
    }

    public String getDiscountRateHead() {
        return discountRateHead;
    }

    public String getDiscountRateTotalHead() {
        return discountRateTotalHead;
    }

    public String getDiscountTotalHead() {
        return discountTotalHead;
    }

    // total, total+tax, total+discount, total+tax+discount getter heads //

    public String getTotalHead() {
        return totalHead;
    }

    public String getWithTaxTotalHead() {
        return withTaxTotalHead;
    }

    public String getWithDiscountTotalHead() {
        return withDiscountTotalHead;
    }

    public String getWithTaxAndDiscountTotalHead() {
        return withTaxAndDiscountTotalHead;
    }

    // discount available boolean

    public Boolean getDiscountAvailable() {
        return discountAvailable;
    }

    public void setDiscountAvailable(Boolean discountAvailable) {
        this.discountAvailable = discountAvailable;
    }

    // tax available boolean

    public Boolean getTaxAvailable() {
        return taxAvailable;
    }

    public void setTaxAvailable(Boolean taxAvailable) {
        this.taxAvailable = taxAvailable;
    }

    // shipping available boolean

    public Boolean getShippingCostAvailable() {
        return shippingCostAvailable;
    }

    public void setShippingCostAvailable(Boolean shippingCostAvailable) {
        this.shippingCostAvailable = shippingCostAvailable;
    }

    @Override
    public String toString() {
        return "ProductContainer{" +
                "products=" + products +
                ", total=" + getTotal() +
                ", totalWithTax=" + getTotalWithTax() +
                ", totalWithDiscount=" + getTotalWithDiscount() +
                ", totalWithTaxAndDiscount=" + getTotalWithTaxAndDiscount() +
                '}';
    }

    public static class Generator implements ModelGenerator<ProductContainer> {

        // Primary heads //
        private static final Map<String, List<String>> nameHeads = Map.of(
                "fr", List.of("Désignation", "Description", "Désignation du Produit"),
                "en", List.of("Item", "Name", "Goods", "Activity", "Services", "Service Type", "Description",
                        "Particulars", "Product Desc", "Product Details", "Item Description", "Item & Description",
                        "Product Description", "Description of Goods"));
        private static final Map<String, List<String>> codeHeads = Map.of(
                "fr", List.of("Code Produit"),
                "en", List.of("ID", "Item ID", "Item Ref", "Product\n Ref", "Product\n ID", "Product\n Code"));
        private static final Map<String, List<String>> qtyHeads = Map.of(
                "fr", List.of("Qté", "Quantité"),
                "en", List.of("Qty", "Quantity"));
        private static final Map<String, List<String>> qtySuffixes = Map.of(
                "fr", List.of("Pc"),
                "en", List.of("PC", "PCs", "Unit", "units"));
        private static final Map<String, List<String>> unitPriceHeads = Map.of(
                "fr", List.of("UP", "Prix Unitaire", "P.U. HT", "P.U."),
                "en", List.of("Rate", "Unit Price", "Price\n per unit"));
        private static final Map<String, List<String>> lineTotalHeads = Map.of(
                "fr", List.of("Montant H.T.", "Montant HT"),
                "en", List.of("Amount", "Total", "Gross", "Net Amount"));
        private static final Map<String, List<String>> snHeads = Map.of(
                "fr", List.of("Non.", "S.Non.", "Numéro de série"),
                "en", List.of("#", "No.", "SN.", "S.No.", "SI No.", "Serial\n No."));
        // tax heads //
        private static final Map<String, List<String>> taxHeads = Map.of(
                "fr", List.of("TVA", "Montant TVA"),
                "en", List.of("VAT Tax", "(Tax|TAX|Vat|VAT)", "(Tax|TAX|Vat|VAT) (Amt|Amount)"));
        private static final Map<String, List<String>> taxRateHeads = Map.of(
                "fr", List.of("TVA", "Taux de TVA"),
                "en", List.of("(Tax|TAX|Vat|VAT)\\%", "\\@(Tax|TAX|Vat|VAT)", "(Tax|TAX|Vat|VAT) Rate"));
        private static final Map<String, List<String>> taxRateTotalHeads = Map.of(
                "fr", List.of("Taux d'imposition Total"),
                "en", List.of("(Total|Final) \\@(Tax|TAX|Vat|VAT)", "(Total|Final) (Tax|TAX|Vat|VAT)\\%",
                        "(Total|Final) (Tax|TAX|Vat|VAT) Rate"));
        private static final Map<String, List<String>> taxTotalHeads = Map.of(
                "fr", List.of("Montant TVA", "TVA"),
                "en", List.of("(Tax|TAX|Vat|VAT) (Amt|Amount)", "Total (Tax|TAX|Vat|VAT)", "Sales (Tax|TAX)"));
        // discount heads //
        private static final Map<String, List<String>> discountHeads = Map.of(
                "fr", List.of("TOTAL REMISE IMMEDIATE"),
                "en", List.of("(Disc|Discount)"));
        private static final Map<String, List<String>> discountRateHeads = Map.of(
                "fr", List.of("Remise"),
                "en", List.of("\\@DISC", "Disc \\%", "(Disc\\.|Disc|Discount) Rate"));
        private static final Map<String, List<String>> discountRateTotalHeads = Map.of(
                "fr", List.of("Taux d'actualisation Total"),
                "en", List.of("(Total|Final) Disc\\%", "(Total|Final) \\@(Disc|Discount)",
                        "(Total|Final) (Disc\\.|Disc|Discount) Rate"));
        private static final Map<String, List<String>> discountTotalHeads = Map.of(
                "fr", List.of("Montant de la remise"),
                "en", List.of("Discount (Amt|Amount)", "(Total|Final|Gross) (Disc|Discount)"));
        // total, total+tax, total+discount, total+tax+discount heads //
        private static final Map<String, List<String>> totalHeads = Map.of(
                "fr", List.of("Montant H\\.T\\.", "Montant HT"),
                "en", List.of("(Total|Amt|Amount|Gross)", "Total Net (Amt|Amount)",
                        "Total (w\\.o\\.|w/o|without|Excl\\.) (Tax|TAX|Vat|VAT)"));
        private static final Map<String, List<String>> withTaxTotalHeads = Map.of(
                "fr", List.of("Montant TTC"),
                "en", List.of("Total (Amt|Amount) (with|w/) (Tax|TAX|Vat|VAT)",
                        "(Total|Amt|Amount) (with|w/) (Tax|TAX|Vat|VAT)"));
        private static final Map<String, List<String>> withDiscountTotalHeads = Map.of(
                "fr", List.of("Montant avec remise"),
                "en", List.of("Net (Amt|Amount)", "(Total|Final) Amount w/ (Disc|Discount)",
                        "(Total|Final) (w/|with) (Disc|Discount)"));
        private static final Map<String, List<String>> withTaxAndDiscountTotalHeads = Map.of(
                "fr", List.of("Montant TTC", "Total TTC", "Net à payer"),
                "en", List.of("(Amt|Amount|Balance) to pay", "(Total|Final) (Amt|Amount|Payable|Due)",
                        "Gross (Amt|Amount)", "Balance Due", "Total Net", "Total"));

        // The file of products for each language
        private static final Map<String, String> productsFiles = Map.of(
                "fr", "common/product/fr/householdandmedia_fr.json",
                "en", "common/product/en/householdandmedia_en.json");
        // The products of each language. A document gets copies, thus these products do not change.
        private static final Supplier<Map<String, List<Product>>> products = HelperCommon.loadOnce(
                Generator::loadProducts);

        private static Map<String, List<Product>> loadProducts() throws IOException {
            Map<String, List<Product>> byLanguage = new HashMap<>();
            for (Map.Entry<String, String> file : productsFiles.entrySet()) {
                List<Product> languageProducts = HelperCommon.requireRows(HelperCommon.readJson(file.getValue(),
                        new TypeToken<List<Product>>() {
                        }.getType()), file.getValue());
                for (Product product : languageProducts) {
                    product.setLanguage(file.getKey());
                    // The file has prices with up to 3 decimals. A document shows prices with cents only (VAL-1).
                    product.setPrice(product.getPrice().setScale(2, RoundingMode.HALF_UP));
                }
                byLanguage.put(file.getKey(), languageProducts);
            }
            return Map.copyOf(byLanguage);
        }

        /** Gives the products of a language. Copy a product before you change it. */
        static List<Product> productsOf(String language) {
            return products.get().getOrDefault(language, List.of());
        }

        @Override
        public ProductContainer generate(GenerationContext ctx) {
            String language = ctx.getLanguage();
            List<Product> productsLangFiltered = productsOf(language);

            ProductContainer productContainer = new ProductContainer(
                    ctx.getCurrency(),
                    ctx.pick(nameHeads.get(language)),
                    ctx.pick(codeHeads.get(language)),
                    ctx.pick(qtyHeads.get(language)),
                    ctx.pick(qtySuffixes.get(language)),
                    ctx.pick(unitPriceHeads.get(language)),
                    ctx.pick(lineTotalHeads.get(language)),
                    ctx.pick(snHeads.get(language)),
                    randomHead(taxHeads.get(language), ctx),
                    randomHead(taxRateHeads.get(language), ctx),
                    randomHead(taxRateTotalHeads.get(language), ctx),
                    randomHead(taxTotalHeads.get(language), ctx),
                    randomHead(discountHeads.get(language), ctx),
                    randomHead(discountRateHeads.get(language), ctx),
                    randomHead(discountRateTotalHeads.get(language), ctx),
                    randomHead(discountTotalHeads.get(language), ctx),
                    randomHead(totalHeads.get(language), ctx),
                    randomHead(withTaxTotalHeads.get(language), ctx),
                    randomHead(withDiscountTotalHeads.get(language), ctx),
                    randomHead(withTaxAndDiscountTotalHeads.get(language), ctx));

            Boolean discountAvailable = false; // ctx.getRandom().nextInt(100) < 10; TODO uncomment
            productContainer.setDiscountAvailable(discountAvailable);

            Boolean taxAvailable = true; // ctx.getRandom().nextInt(100) < 90; TODO uncomment
            productContainer.setTaxAvailable(taxAvailable);

            final int maxProductNum = ctx.getMaxProductNum();
            final int MAXQTYPERPRODUCT = 5;
            // All the product codes in a document have the same length
            String codePattern = "[A-Z0-9]{" + HelperRegex.generate("[4-9]", ctx.getRandom()) + "}";

            int productCount = ctx.getRandom().nextInt(maxProductNum) + 1;
            for (int i = 0; i < productCount; i++) {
                Product product = productsLangFiltered.get(ctx.getRandom().nextInt(productsLangFiltered.size())).copy();
                int quantity = ctx.getRandom().nextInt(MAXQTYPERPRODUCT - 1) + 1;
                // 8x qty if price < 250
                quantity = (product.getPrice().compareTo(BigDecimal.valueOf(250)) < 0) ? quantity * 8 : quantity;
                product.setQuantity(quantity);
                product.setCurrency(ctx.getCurrency());

                // add tax for each item if taxAvailable
                if (taxAvailable) {
                    product.setTaxRate(BigDecimal.valueOf(ctx.getRandom().nextInt(21), 2)); // taxRate from 0% to 20%
                }
                // add discounts for each item if discountAvailable
                if (discountAvailable) {
                    // discountRate from 5% to 15%
                    product.setDiscountRate(BigDecimal.valueOf(ctx.getRandom().nextInt(11) + 5, 2));
                }
                product.setCode(HelperRegex.generate(codePattern, ctx.getRandom()));

                productContainer.addProduct(product);
            }

            Boolean shippingCostAvailable = ctx.getRandom().nextInt(100) < 15;
            productContainer.setShippingCostAvailable(shippingCostAvailable);
            // Shipping will always be last item if shippingCostAvailable
            if (shippingCostAvailable) {
                Product shippingProduct = new Product();
                BigDecimal price = BigDecimal.valueOf(10 + ctx.getRandom().nextInt(200));

                shippingProduct.setName((ctx.getRandom().nextBoolean()) ? "Shipping" : "SHIPPING");
                shippingProduct.setCurrency(ctx.getCurrency());
                shippingProduct.setQuantity(1);
                shippingProduct.setPrice(price);
                // vat and discount for shipping are always 0, the default rates of a product

                productContainer.addProduct(shippingProduct);
            }

            return productContainer;
        }

        // Selects one head pattern and makes its text
        private static String randomHead(List<String> heads, GenerationContext ctx) {
            return HelperRegex.generate(ctx.pick(heads), ctx.getRandom());
        }

    }

}
