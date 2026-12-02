package com.ssdgen.generator.documents.data.model;

import java.util.ArrayList;
import java.util.List;

/**
 * The JSON annotation of a payslip. Gson writes it to the JSON file of the payslip. Each value is the text that the page
 * shows (VerifCharEncoding.shownText). An element of the payslip sets a value only for text that the page shows. Gson
 * does not write a field that has no value. src/main/resources/payslips/sample_payslip_annotation.json describes the
 * fields.
 *
 * <p>The fields that invoices also have use the classes, keys and structure of InvoiceAnnotModel: title,
 * invoice.invoice_date (the date of the document), vendor (the employer) and total. The other fields have payslip keys.
 */
public class PayslipAnnotModel {

    public static class Employee {
        private String employee_name;
        private String employee_addr;
        private String employee_code;
        private String registration_number;
        private String social_security_number;
        private String job;
        private String classification;
        private String coefficient;
        private String entry_date;
        private String seniority_date;
        private String monthly_salary;
        private String reference_salary;
        private String hourly_rate;
        private String monthly_hours;

        public void setEmployeeName(String employeeName) {
            this.employee_name = employeeName;
        }

        public void setEmployeeAddr(String employeeAddr) {
            this.employee_addr = employeeAddr;
        }

        public void setEmployeeCode(String employeeCode) {
            this.employee_code = employeeCode;
        }

        public void setRegistrationNumber(String registrationNumber) {
            this.registration_number = registrationNumber;
        }

        public void setSocialSecurityNumber(String socialSecurityNumber) {
            this.social_security_number = socialSecurityNumber;
        }

        public void setJob(String job) {
            this.job = job;
        }

        public void setClassification(String classification) {
            this.classification = classification;
        }

        public void setCoefficient(String coefficient) {
            this.coefficient = coefficient;
        }

        public void setEntryDate(String entryDate) {
            this.entry_date = entryDate;
        }

        public void setSeniorityDate(String seniorityDate) {
            this.seniority_date = seniorityDate;
        }

        public void setMonthlySalary(String monthlySalary) {
            this.monthly_salary = monthlySalary;
        }

        public void setReferenceSalary(String referenceSalary) {
            this.reference_salary = referenceSalary;
        }

        public void setHourlyRate(String hourlyRate) {
            this.hourly_rate = hourlyRate;
        }

        public void setMonthlyHours(String monthlyHours) {
            this.monthly_hours = monthlyHours;
        }
    }

    public static class Payslip {
        private String pay_period;
        private String period_start;
        private String period_end;
        private String collective_agreement;
        private String net_taxable;

        public void setPayPeriod(String payPeriod) {
            this.pay_period = payPeriod;
        }

        public void setPeriodStart(String periodStart) {
            this.period_start = periodStart;
        }

        public void setPeriodEnd(String periodEnd) {
            this.period_end = periodEnd;
        }

        public void setCollectiveAgreement(String collectiveAgreement) {
            this.collective_agreement = collectiveAgreement;
        }

        public void setNetTaxable(String netTaxable) {
            this.net_taxable = netTaxable;
        }
    }

    /** One line of the salary table. */
    public static class Line {
        private String code;
        private String heading;
        private String base;
        private String salary_rate;
        private String employee_amount;
        private String employer_rate;
        private String employer_amount;

        public void setCode(String code) {
            this.code = code;
        }

        public void setHeading(String heading) {
            this.heading = heading;
        }

        public void setBase(String base) {
            this.base = base;
        }

        public void setSalaryRate(String salaryRate) {
            this.salary_rate = salaryRate;
        }

        public void setEmployeeAmount(String employeeAmount) {
            this.employee_amount = employeeAmount;
        }

        public void setEmployerRate(String employerRate) {
            this.employer_rate = employerRate;
        }

        public void setEmployerAmount(String employerAmount) {
            this.employer_amount = employerAmount;
        }
    }

    private String title;
    private final InvoiceAnnotModel.Invoice invoice = new InvoiceAnnotModel.Invoice();
    private final InvoiceAnnotModel.Vendor vendor = new InvoiceAnnotModel.Vendor();
    private final Employee employee = new Employee();
    private final Payslip payslip = new Payslip();
    private final List<Line> salary_lines = new ArrayList<>();
    private final InvoiceAnnotModel.Total total = new InvoiceAnnotModel.Total();

    public void setTitle(String title) {
        this.title = title;
    }

    /** The date of the document: invoice_date is the payment date of the payslip. */
    public InvoiceAnnotModel.Invoice getInvoice() {
        return invoice;
    }

    /** The employer. */
    public InvoiceAnnotModel.Vendor getVendor() {
        return vendor;
    }

    public Employee getEmployee() {
        return employee;
    }

    public Payslip getPayslip() {
        return payslip;
    }

    public List<Line> getSalaryLines() {
        return salary_lines;
    }

    /**
     * subtotal_price is the net pay before income tax, tax_rate and tax_price are the income tax, and total_price is the
     * net pay. The employer keeps the tax: total_price = subtotal_price - tax_price.
     */
    public InvoiceAnnotModel.Total getTotal() {
        return total;
    }
}
