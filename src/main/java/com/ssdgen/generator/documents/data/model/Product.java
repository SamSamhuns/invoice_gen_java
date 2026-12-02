package com.ssdgen.generator.documents.data.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * A product line of a document. All money values are BigDecimal values, and the unit price has cents only. The
 * getters round the tax and the discount of a line to cents one time. The other line amounts are sums and differences
 * of these values. Thus the line amounts add up to the totals of the document to the cent (VAL-1).
 */
public class Product {

    private String name;
    private String description;
    private String ean;
    private String sku;
    private String brand;
    private String language;
    private String currency;

    private BigDecimal price;
    // assigned during generation
    private int quantity;
    private String code;
    private BigDecimal taxRate = BigDecimal.ZERO;
    private BigDecimal discountRate = BigDecimal.ZERO;

    // Added later
    private String taxType;
    private int taxReference;
    private String deliveryType;

    public Product() {
    }

    /** Gives a new product with the catalogue values of this product. A document changes the copy. */
    public Product copy() {
        Product copy = new Product();
        copy.name = name;
        copy.description = description;
        copy.ean = ean;
        copy.sku = sku;
        copy.brand = brand;
        copy.language = language;
        copy.price = price;
        return copy;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEan() {
        return ean;
    }

    public void setEan(String ean) {
        this.ean = ean;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getFmtPrice() {
        return String.format(Locale.ROOT, "%.2f", this.getPrice());
    }

    // Assigned during generation

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getTaxType() {
        return taxType;
    }

    public void setTaxType(String taxType) {
        this.taxType = taxType;
    }

    public int getTaxReference() {
        return taxReference;
    }

    public void setTaxReference(int taxReference) {
        this.taxReference = taxReference;
    }

    public String getDeliveryType() {
        return deliveryType;
    }

    public void setDeliveryType(String deliveryType) {
        this.deliveryType = deliveryType;
    }

    public BigDecimal getTaxRate() {
        return taxRate;
    }

    public String getFmtTaxRate() {
        return String.format(Locale.ROOT, "%.2f", this.getTaxRate().movePointRight(2)) + "%";
    }

    public void setTaxRate(BigDecimal taxRate) {
        this.taxRate = taxRate;
    }

    public BigDecimal getDiscountRate() {
        return discountRate;
    }

    public String getFmtDiscountRate() {
        return String.format(Locale.ROOT, "%.2f", this.getDiscountRate().movePointRight(2)) + "%";
    }

    public void setDiscountRate(BigDecimal discountRate) {
        this.discountRate = discountRate;
    }

    /* getter methods that calculate the line amounts from existing params */

    // Total Price: the unit price times the quantity, without rounding
    public BigDecimal getTotalPrice() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }

    public String getFmtTotalPrice() {
        return String.format(Locale.ROOT, "%.2f", this.getTotalPrice());
    }

    // Total Price with Tax
    public BigDecimal getTotalPriceWithTax() {
        return this.getTotalPrice().add(this.getTotalTax());
    }

    // Total Price with Discount
    public BigDecimal getTotalPriceWithDiscount() {
        return this.getTotalPrice().subtract(this.getTotalDiscount());
    }

    public String getFmtTotalPriceWithDiscount() {
        return String.format(Locale.ROOT, "%.2f", this.getTotalPriceWithDiscount());
    }

    // Total Price with Tax and Discount (FINAL price)
    public BigDecimal getTotalPriceWithTaxAndDiscount() {
        return this.getTotalPriceWithDiscount().add(this.getTotalTax());
    }

    public String getFmtTotalPriceWithTaxAndDiscount() {
        return String.format(Locale.ROOT, "%.2f", this.getTotalPriceWithTaxAndDiscount());
    }

    // Total Tax: the total price times the tax rate, rounded to cents
    public BigDecimal getTotalTax() {
        return this.getTotalPrice().multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
    }

    public String getFmtTotalTax() {
        return String.format(Locale.ROOT, "%.2f", this.getTotalTax());
    }

    // Total Discount: the total price times the discount rate, rounded to cents
    public BigDecimal getTotalDiscount() {
        return this.getTotalPrice().multiply(discountRate).setScale(2, RoundingMode.HALF_UP);
    }

    public String getFmtTotalDiscount() {
        return String.format(Locale.ROOT, "%.2f", this.getTotalDiscount());
    }

    @Override
    public String toString() {
        return "Product{" +
                "name='" + name + '\'' +
                ", code='" + code + '\'' +
                ", description ='" + description + '\'' +
                ", ean='" + ean + '\'' +
                ", sku='" + sku + '\'' +
                ", brand='" + brand + '\'' +
                ", currency='" + currency + '\'' +
                ", taxType='" + taxType + '\'' +
                ", taxReference=" + taxReference +
                ", deliveryType='" + deliveryType + '\'' +
                ", price=" + price +
                ", quantity=" + quantity +
                ", taxRate=" + taxRate +
                ", discountRate=" + discountRate +
                '}';
    }

    /*
     * "brand": "Samsung",
     * "categories": [
     * "Large household appliances",
     * "Washing machine",
     * "Washing machine with porthole"
     * ],
     * "ean": "8806088499048",
     * "name": "Washing machine with porthole Samsung ADD WASH WW90K4437YW",
     * "price": 399.167,
     * "sku": "000000000001079579"
     */

}
