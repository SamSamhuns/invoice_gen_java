package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.helper.HelperRegex;

import java.util.List;
import java.util.Map;

public class ReceiptModel extends Model {
    private ReceiptDate date;
    private ProductReceiptContainer productReceiptContainer;
    private String headTitle;
    private InvoiceNumber reference;
    private Client client;
    private String cashierLabel;
    private List<String> footnotes;

    public ReceiptModel(GenerationContext context) {
        super(context);
    }

    public String getHeadTitle() {
        return headTitle;
    }

    public void setHeadTitle(String headTitle) {
        this.headTitle = headTitle;
    }

    public ReceiptDate getDate() {
        return date;
    }

    public void setDate(ReceiptDate date) {
        this.date = date;
    }

    public ProductReceiptContainer getProductReceiptContainer() {
        return productReceiptContainer;
    }

    public void setProductReceiptContainer(ProductReceiptContainer productReceiptContainer) {
        this.productReceiptContainer = productReceiptContainer;
    }

    public void setReference(InvoiceNumber reference) {
        this.reference = reference;
    }

    public InvoiceNumber getReference() {
        return reference;
    }

    @Override
    public Client getClient() {
        return client;
    }

    @Override
    public void setClient(Client client) {
        this.client = client;
    }

    public String getCashierLabel() {
        return cashierLabel;
    }

    public void setCashierLabel(String cashierLabel) {
        this.cashierLabel = cashierLabel;
    }

    public List<String> getFootnotes() {
        return footnotes;
    }

    public void setFootnotes(List<String> footnotes) {
        this.footnotes = footnotes;
    }

    @Override
    public String toString() {
        return "ReceiptModel{" +
                "date=" + getDate() +
                "reference" + getReference() +
                ", company=" + getCompany() +
                ", headTitle='" + headTitle + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<ReceiptModel> {
        private static final Map<String, List<String>> headerLabels = Map.of(
                "en", List.of("CASH BILL", "Receipt", "Invoice", "CASH RECEIPT"),
                "fr", List.of("Reçu", "Facture", "TICKET DE CAISSE"));
        private static final Map<String, List<String>> cashierLabels = Map.of(
                "en", List.of("Cashier"),
                "fr", List.of("Caisse", "CAISSE"));
        private static final Map<String, List<List<String>>> footnotesLabels = Map.of(
                "en", List.of(
                        List.of("Thank You ! Please Come Again ", "Goods Sold are not Returnable",
                                "Dealing In Wholesale And Retail"),
                        List.of("GOODS SOLD ARE NOT RETURNABLE ARE NOT RETURNABLE OR EXCHANGEABLE", "THANK YOU",
                                "PLEASE COME AGAIN"),
                        List.of("EXCHANGE ARE ALLOWED WITHIN 7 DAYS WITH RECEIPT.", "STRICTLY NO CASH REFUND."),
                        List.of("THANKS YOUR SUPPORT"),
                        List.of("********* THANK YOU **********",
                                "ANY GOODS RETURN PLEASE DO WITHIN 7 DAYS WITH ORIGINAL RECEIPT TQ^^"),
                        List.of("THANK YOU FOR SHOPPING", "GOODS SOLD ARE NOT RETURNABLE."),
                        List.of("THANK YOU! PLEASE COME AGAIN!", "\"GOODS ARE NOT RETURNABLE",
                                "DEALING IN WHOLESALE AND RETAIL")),
                "fr", List.of(
                        List.of("Merci de votre visite"),
                        List.of("TICKET CLIENT", "A CONSERVER", "MERCI ET A BIENTOT")));

        @Override
        public ReceiptModel generate(GenerationContext ctx) {
            ReceiptModel model = new ReceiptModel(ctx);
            model.setDate(new ReceiptDate.Generator().generate(ctx));
            model.setLang(ctx.getLanguage());
            model.setCompany(new Company.Generator().generate(ctx));
            model.setProductReceiptContainer(new ProductReceiptContainer.Generator().generate(ctx));
            model.setReference(new InvoiceNumber.Generator().generate(ctx));
            model.setClient(new Client.Generator().generate(ctx));
            String language = ctx.getLanguage();
            model.setHeadTitle(HelperRegex.generate(ctx.pick(headerLabels.get(language)), ctx.getRandom()));
            model.setCashierLabel(HelperRegex.generate(ctx.pick(cashierLabels.get(language)), ctx.getRandom()));
            model.setFootnotes(ctx.pick(footnotesLabels.get(language)));
            return model;
        }
    }
}
