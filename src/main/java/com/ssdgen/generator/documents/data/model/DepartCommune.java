package com.ssdgen.generator.documents.data.model;

public class DepartCommune {

    private String code_comm;
    private String code_dept;

    public DepartCommune() {
    }

    public String getCode_comm() {
        return code_comm;
    }

    public String getCode_dept() {
        return code_dept;
    }

    @Override
    public String toString() {
        return "DepartCommune{" +
                "code_comm='" + code_comm + '\'' +
                ", code_dept='" + code_dept + '\'' +
                '}';
    }
}
