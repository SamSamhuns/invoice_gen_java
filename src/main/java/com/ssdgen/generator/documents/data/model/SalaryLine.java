package com.ssdgen.generator.documents.data.model;

import java.math.BigDecimal;

/**
 * One line of the salary table. A value that is null or zero is not on the page. In the data files, some values are
 * markers that SalaryCotisationTable.Generator replaces.
 */
public class SalaryLine {

    private int codeElement;
    private String heading;
    private BigDecimal base;
    private BigDecimal salaryRate; // employee rate: a percentage, or an hourly rate
    private BigDecimal employeeContributions; // pay amount, total or employee contribution
    private BigDecimal employerRate; // a percentage
    private BigDecimal employerContributions;

    public int getCodeElement() {
        return codeElement;
    }

    public String getHeading() {
        return heading;
    }

    public BigDecimal getBase() {
        return base;
    }

    public BigDecimal getSalaryRate() {
        return salaryRate;
    }

    public BigDecimal getEmployeeContributions() {
        return employeeContributions;
    }

    public BigDecimal getEmployerRate() {
        return employerRate;
    }

    public BigDecimal getEmployerContributions() {
        return employerContributions;
    }

    public void setCodeElement(int codeElement) {
        this.codeElement = codeElement;
    }

    public void setHeading(String heading) {
        this.heading = heading;
    }

    public void setBase(BigDecimal base) {
        this.base = base;
    }

    public void setSalaryRate(BigDecimal salaryRate) {
        this.salaryRate = salaryRate;
    }

    public void setEmployeeContributions(BigDecimal employeeContributions) {
        this.employeeContributions = employeeContributions;
    }

    public void setEmployerRate(BigDecimal employerRate) {
        this.employerRate = employerRate;
    }

    public void setEmployerContributions(BigDecimal employerContributions) {
        this.employerContributions = employerContributions;
    }

    public SalaryLine(int codeElement, String heading, BigDecimal base, BigDecimal salaryRate,
            BigDecimal employeeContributions, BigDecimal employerRate, BigDecimal employerContributions) {
        this.codeElement = codeElement;
        this.heading = heading;
        this.base = base;
        this.salaryRate = salaryRate;
        this.employeeContributions = employeeContributions;
        this.employerRate = employerRate;
        this.employerContributions = employerContributions;
    }

    public SalaryLine() {
    }

    @Override
    public String toString() {
        return "SalaryLine{" +
                "codeElement=" + codeElement +
                ", heading='" + heading + '\'' +
                ", base=" + base +
                ", salaryRate=" + salaryRate +
                ", employeeContributions=" + employeeContributions +
                ", employerRate=" + employerRate +
                ", employerContributions=" + employerContributions +
                '}';
    }

    /*
     * public String getFmtPrice() {
     * return String.format("%.2f", this.getPrice()) + " " + currency;
     * }
     */

    /*
     * "price": "479.0",
     * "ean": "8806088499048",
     * "name": "Lave linge hublot Samsung ADD WASH WW90K4437YW",
     * "brand": "Samsung",
     * "sku": "000000000001079579",
     * "categories": [
     * "Gros électroménager",
     * "Lave-linge",
     * "Lave-linge hublot"
     * ]
     *
     */

}
