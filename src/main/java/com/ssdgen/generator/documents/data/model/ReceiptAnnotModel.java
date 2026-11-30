package com.ssdgen.generator.documents.data.model;

import java.util.ArrayList;
import java.util.List;

/**
 * The JSON annotation of a receipt. Gson writes it to the JSON file. The layout sets each value where it draws the
 * value, with the text that the page shows. A receipt field that is also an invoice field has the key and the
 * structure of InvoiceAnnotModel. An amount holds the number only, and total.currency holds the currency.
 * src/main/resources/receipts/sample_receipt_annotation.json describes the fields.
 */
public class ReceiptAnnotModel {

    /** The totals of an invoice, and the rounding adjustment of a receipt. */
    public static class Total extends InvoiceAnnotModel.Total {
        private String rounding_price;

        public String getRoundingPrice() {
            return rounding_price;
        }

        public void setRoundingPrice(String roundingPrice) {
            this.rounding_price = roundingPrice;
        }
    }

    private String title;
    private final InvoiceAnnotModel.Invoice invoice = new InvoiceAnnotModel.Invoice();
    private final InvoiceAnnotModel.Vendor vendor = new InvoiceAnnotModel.Vendor();
    private final List<InvoiceAnnotModel.Item> items = new ArrayList<>();
    private final Total total = new Total();

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public InvoiceAnnotModel.Invoice getInvoice() {
        return invoice;
    }

    public InvoiceAnnotModel.Vendor getVendor() {
        return vendor;
    }

    public List<InvoiceAnnotModel.Item> getItems() {
        return items;
    }

    public Total getTotal() {
        return total;
    }
}
