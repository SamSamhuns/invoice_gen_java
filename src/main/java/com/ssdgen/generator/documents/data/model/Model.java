package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;

import java.util.Map;
import java.util.List;
import java.util.Random;

public class Model {
    private final GenerationContext context;
    private String lang;
    private String locale;
    private PaymentInfo paymentInfo;
    private Company company;
    private Client client;
    private ProductContainer productContainer;

    public Model(GenerationContext context) {
        this.context = context;
    }

    /** The context of the document. The layouts get the random values and the time of the document from it. */
    public GenerationContext getContext() {
        return context;
    }

    public Random getRandom() {
        return context.getRandom();
    }

    public Object callviaName(Object c, String methodName) throws Exception {
        // Calls a method with its name as a string
        return c.getClass().getMethod(methodName).invoke(c);
    }

    public String getLang() {
        return lang;
    }

    public void setLang(String lang) {
        this.lang = lang;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    public PaymentInfo getPaymentInfo() {
        return paymentInfo;
    }

    public void setPaymentInfo(PaymentInfo paymentInfo) {
        this.paymentInfo = paymentInfo;
    }

    public Company getCompany() {
        return company;
    }

    public void setCompany(Company company) {
        this.company = company;
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
    }

    public ProductContainer getProductContainer() {
        return productContainer;
    }

    public void setProductContainer(ProductContainer productContainer) {
        this.productContainer = productContainer;
    }

    public List<Map<String, Object>> getConfigMaps() {
        return context.getConfigMaps();
    }

    @Override
    public String toString() {
        return "Model{" +
                ", lang=" + lang +
                ", locale=" + locale +
                ", paymentInfo=" + paymentInfo +
                ", company=" + company +
                ", client=" + client +
                ", productContainer=" + productContainer +
                ", configMaps=" + getConfigMaps() +
                '}';
    }
}
