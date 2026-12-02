package com.ssdgen.generator.documents.data.model;

public class Job {

    private String code;
    private String label;

    public Job() {
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return "Job{" +
                "code='" + code + '\'' +
                ", label='" + label + '\'' +
                '}';
    }
}
