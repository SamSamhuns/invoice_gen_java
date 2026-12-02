package com.ssdgen.generator.documents.data.model;

import java.util.List;

/*
  This class should be exporte dto JSON with gson to get an json annotation file
    A fully populated sample annot along with field descriptions
    is provided at src/main/resources/invoices/sample_invoice_annotation.json
*/
public class InvoiceAnnotModel {

    public static class Invoice {
        private String invoice_date;
        private String invoice_id;
        private String invoice_order_id;
        private String invoice_due_date;
        private String payment_term;

        public void setInvoiceDate(String invoiceDate) {
            this.invoice_date = invoiceDate;
        }

        public void setInvoiceId(String invoiceId) {
            this.invoice_id = invoiceId;
        }

        public void setInvoiceOrderId(String invoiceOrderId) {
            this.invoice_order_id = invoiceOrderId;
        }

        public void setInvoiceDueDate(String invoiceDueDate) {
            this.invoice_due_date = invoiceDueDate;
        }

        public void setPaymentTerm(String paymentTerm) {
            this.payment_term = paymentTerm;
        }

        public Invoice() {

        }
    }

    public static class Vendor {
        private String vendor_name;
        private String vendor_addr;
        private String vendor_po_box;
        private String vendor_trn;

        public void setVendorName(String vendorName) {
            this.vendor_name = vendorName;
        }

        public void setVendorAddr(String vendorAddr) {
            this.vendor_addr = vendorAddr;
        }

        public void setVendorPOBox(String vendorPOBox) {
            this.vendor_po_box = vendorPOBox;
        }

        public void setVendorTrn(String vendorTrn) {
            this.vendor_trn = vendorTrn;
        }

        public Vendor() {
        }
    }

    public static class Billto {
        private String customer_name;
        private String customer_addr;
        private String customer_po_box;
        private String customer_trn;

        public void setCustomerName(String customerName) {
            this.customer_name = customerName;
        }

        public void setCustomerAddr(String customerAddr) {
            this.customer_addr = customerAddr;
        }

        public void setCustomerPOBox(String customerPOBox) {
            this.customer_po_box = customerPOBox;
        }

        public void setCustomerTrn(String customerTrn) {
            this.customer_trn = customerTrn;
        }

        public Billto() {
        }
    }

    public static class Shipto {
        private String shipto_name;
        private String shipto_po_box;
        private String shipto_addr;

        public void setShiptoName(String shiptoName) {
            this.shipto_name = shiptoName;
        }

        public void setShiptoPOBox(String shiptoPOBox) {
            this.shipto_po_box = shiptoPOBox;
        }

        public void setShiptoAddr(String shiptoAddr) {
            this.shipto_addr = shiptoAddr;
        }

        public Shipto() {
        }
    }

    public static class Paymentto {
        private String bank_name;
        private String account_name;
        private String account_number;
        private String branch_address;
        private String iban_number;
        private String swift_code;
        private String routing_number;

        public void setBankName(String bankName) {
            this.bank_name = bankName;
        }

        public void setAccountName(String accountName) {
            this.account_name = accountName;
        }

        public void setAccountNumber(String accountNumber) {
            this.account_number = accountNumber;
        }

        public void setBranchAddress(String branchAddress) {
            this.branch_address = branchAddress;
        }

        public void setIbanNumber(String ibanNumber) {
            this.iban_number = ibanNumber;
        }

        public void setSwiftCode(String swiftCode) {
            this.swift_code = swiftCode;
        }

        public void setRoutingNumber(String routingNumber) {
            this.routing_number = routingNumber;
        }

        public Paymentto() {
        }
    }

    public static class Item {
        private String serial_number;
        private String description;
        private String item_code;
        private String quantity;
        private String unit_price;
        private String discount;
        private String discount_rate;
        private String tax;
        private String tax_rate;
        private String sub_total;
        private String total;

        public String getSerialNumber() {
            return serial_number;
        }

        public void setSerialNumber(String serialNumber) {
            this.serial_number = serialNumber;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getItemCode() {
            return item_code;
        }

        public void setItemCode(String itemCode) {
            this.item_code = itemCode;
        }

        public String getQuantity() {
            return quantity;
        }

        public void setQuantity(String quantity) {
            this.quantity = quantity;
        }

        public String getUnitPrice() {
            return unit_price;
        }

        public void setUnitPrice(String unitPrice) {
            this.unit_price = unitPrice;
        }

        public String getDiscount() {
            return discount;
        }

        public void setDiscount(String discount) {
            this.discount = discount;
        }

        public String getDiscountRate() {
            return discount_rate;
        }

        public void setDiscountRate(String discountRate) {
            this.discount_rate = discountRate;
        }

        public String getTax() {
            return tax;
        }

        public void setTax(String tax) {
            this.tax = tax;
        }

        public String getTaxRate() {
            return tax_rate;
        }

        public void setTaxRate(String taxRate) {
            this.tax_rate = taxRate;
        }

        public String getSubTotal() {
            return sub_total;
        }

        public void setSubTotal(String subTotal) {
            this.sub_total = subTotal;
        }

        public String getTotal() {
            return total;
        }

        public void setTotal(String total) {
            this.total = total;
        }

        public Item() {
        }
    }

    public static class Total {
        private String tax_price;
        private String tax_rate;
        private String discount_price;
        private String discount_rate;
        private String subtotal_price;
        private String total_price;
        private String currency;

        public String getTaxPrice() {
            return tax_price;
        }

        public void setTaxPrice(String taxPrice) {
            this.tax_price = taxPrice;
        }

        public void setTaxRate(String taxRate) {
            this.tax_rate = taxRate;
        }

        public void setDiscountPrice(String discountPrice) {
            this.discount_price = discountPrice;
        }

        public void setDiscountRate(String discountRate) {
            this.discount_rate = discountRate;
        }

        public String getSubtotalPrice() {
            return subtotal_price;
        }

        public void setSubtotalPrice(String subtotalPrice) {
            this.subtotal_price = subtotalPrice;
        }

        public String getTotalPrice() {
            return total_price;
        }

        public void setTotalPrice(String totalPrice) {
            this.total_price = totalPrice;
        }

        public void setCurrency(String currency) {
            this.currency = currency;
        }

        public Total() {
        }
    }

    private String title;
    private Invoice invoice;
    private Vendor vendor;
    private Billto billto;
    private Shipto shipto;
    private Paymentto paymentto;
    private List<Item> items;
    private Total total;

    public void setTitle(String title) {
        this.title = title;
    }

    public Invoice getInvoice() {
        return invoice;
    }

    public void setInvoice(Invoice invoice) {
        this.invoice = invoice;
    }

    public Vendor getVendor() {
        return vendor;
    }

    public void setVendor(Vendor vendor) {
        this.vendor = vendor;
    }

    public Billto getBillto() {
        return billto;
    }

    public void setBillto(Billto billto) {
        this.billto = billto;
    }

    public Shipto getShipto() {
        return shipto;
    }

    public void setShipto(Shipto shipto) {
        this.shipto = shipto;
    }

    public void setPaymentto(Paymentto paymentto) {
        this.paymentto = paymentto;
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }

    public Total getTotal() {
        return total;
    }

    public void setTotal(Total total) {
        this.total = total;
    }
}
