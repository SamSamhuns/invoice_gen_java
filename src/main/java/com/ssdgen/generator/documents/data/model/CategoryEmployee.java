package com.ssdgen.generator.documents.data.model;

import java.util.List;

public class CategoryEmployee {

    private String category_code;
    private String category;
    // the category of the coefficient range in categorie_coeff.json
    private String coeff_category;
    List<Job> list_job;

    public CategoryEmployee() {
    }

    public String getCode_categorie() {
        return category_code;
    }

    public String getCategorie() {
        return category;
    }

    public String getCoeffCategory() {
        return coeff_category;
    }

    public List<Job> getList_job() {
        return list_job;
    }
}
