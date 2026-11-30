package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import com.ssdgen.generator.documents.data.helper.HelperCommon;

import com.google.gson.reflect.TypeToken;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Supplier;
import java.util.logging.Logger;

public class EmployeeInformation {

    private static final Logger LOGGER = Logger.getLogger(EmployeeInformation.class.getName());
    private final Random random;
    private String employeCode;
    private String registrationNumber; // Matricule
    private String socialSecurityNumber;

    private String assignment; // affectation
    private String qualification;
    private String employment;
    private String classification;
    private String echelon;
    private String contratType;
    private String arrivalDate;
    private String socialSecurityCeiling; // plafonSecuriteSociale
    private String timetable; // monthly hours of the base salary
    private String hourlyRate; // hourly rate of the base salary
    private String mincoef;
    private String coef;
    private String monthlyPay; // salaireMensuel
    private String monthlyPayRef; // the lowest monthly salary of the coefficient
    private String categoryLabel; // libCategorie
    private String dateSeniority; // dateEnciennte
    private String localisation;
    private String meansOfPayment; // moyenPaiement
    private String PaymentDate;
    private LocalDate periode;
    private String conv;

    public EmployeeInformation(String employeCode, String registrationNumber, String socialSecurityNumber,
            String assignment, String qualification,
            String employment, String classification, String echelon, String contratType,
            String arrivalDate, String socialSecurityCeiling, String timetable, String hourlyRate,
            String mincoef, String coef, String monthlyPay, String monthlyPayRef, String categoryLabel,
            String dateSeniority, String localisation, String meansOfPayment, String PaymentDate,
            LocalDate periode, String conv, Random random) {
        this.employeCode = employeCode;
        this.registrationNumber = registrationNumber;
        this.socialSecurityNumber = socialSecurityNumber;
        this.assignment = assignment;
        this.qualification = qualification;
        this.employment = employment;
        this.classification = classification;
        this.echelon = echelon;
        this.contratType = contratType;
        this.arrivalDate = arrivalDate;
        this.socialSecurityCeiling = socialSecurityCeiling;
        this.timetable = timetable;
        this.hourlyRate = hourlyRate;
        this.mincoef = mincoef;
        this.coef = coef;
        this.monthlyPay = monthlyPay;
        this.monthlyPayRef = monthlyPayRef;
        this.categoryLabel = categoryLabel;
        this.dateSeniority = dateSeniority;
        this.localisation = localisation;
        this.meansOfPayment = meansOfPayment;
        this.PaymentDate = PaymentDate;
        this.periode = periode;
        this.conv = conv;
        this.random = random;
    }

    public EmployeeInformation(Random random) {
        this.random = random;
    }

    public String getEmployeCode() {
        return employeCode;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getSocialSecurityNumber() {
        return socialSecurityNumber;
    }

    public String getAssignment() {
        return assignment;
    }

    /** The qualification of the job: the coefficient category of its job category, for example Worker. */
    public String getQualification() {
        return qualification;
    }

    public String getClassification() {
        return classification;
    }

    public String getEchelon() {
        return echelon;
    }

    public String getSocialSecurityCeiling() {
        return socialSecurityCeiling;
    }

    public String getTimetable() {
        return timetable;
    }

    public String getHourlyRate() {
        return hourlyRate;
    }

    public String getMincoef() {
        return mincoef;
    }

    public String getMonthlyPay() {
        return monthlyPay;
    }

    public String getMonthlyPayRef() {
        return monthlyPayRef;
    }

    public String getCategoryLabel() {
        return categoryLabel;
    }

    public String getDateSeniority() {
        return dateSeniority;
    }

    public String getLocalisation() {
        return localisation;
    }

    public String getMeansOfPayment() {
        return meansOfPayment;
    }

    public String getPaymentDate() {
        return PaymentDate;
    }

    public String getEmployment() {
        return employment;
    }

    public String getContratType() {
        return contratType;
    }

    public String getArrivalDate() {
        return arrivalDate;
    }

    public String getCoef() {
        return coef;
    }

    public void setSocialSecurityNumber(String socialSecurityNumber) {
        this.socialSecurityNumber = socialSecurityNumber;
    }

    public void setEmployment(String employment) {
        this.employment = employment;
    }

    public void setContratType(String contratType) {
        this.contratType = contratType;
    }

    public void setArrivalDate(String arrivalDate) {
        this.arrivalDate = arrivalDate;
    }

    public void setCoef(String coef) {
        this.coef = coef;
    }

    public void setEmployeCode(String employeCode) {
        this.employeCode = employeCode;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public void setAssignment(String assignment) {
        this.assignment = assignment;
    }

    public void setClassification(String classification) {
        this.classification = classification;
    }

    public void setEchelon(String echelon) {
        this.echelon = echelon;
    }

    public void setSocialSecurityCeiling(String socialSecurityCeiling) {
        this.socialSecurityCeiling = socialSecurityCeiling;
    }

    public void setTimetable(String timetable) {
        this.timetable = timetable;
    }

    public void setHourlyRate(String hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public void setMincoef(String mincoef) {
        this.mincoef = mincoef;
    }

    public void setMonthlyPay(String monthlyPay) {
        this.monthlyPay = monthlyPay;
    }

    public void setMonthlyPayRef(String monthlyPayRef) {
        this.monthlyPayRef = monthlyPayRef;
    }

    public void setCategoryLabel(String categoryLabel) {
        this.categoryLabel = categoryLabel;
    }

    public void setDateSeniority(String dateSeniority) {
        this.dateSeniority = dateSeniority;
    }

    public void setLocalisation(String localisation) {
        this.localisation = localisation;
    }

    public void setMeansOfPayment(String meansOfPayment) {
        this.meansOfPayment = meansOfPayment;
    }

    public void setPaymentDate(String paymentDate) {
        PaymentDate = paymentDate;
    }

    public LocalDate getPeriode() {
        return periode;
    }

    public void setPeriode(LocalDate periode) {
        this.periode = periode;
    }

    public String getConv() {
        return conv;
    }

    public void setConv(String conv) {
        this.conv = conv;
    }

    public String getEmployeCodeLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Code", "Employee Code"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getRegistartionNumberLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Reg. No:", "Registration No."));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getSecurityNumberLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Social Security Number", "SSN"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getDateStartLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Entry on : ", "Entry Date"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getEmploymentLabel() {
        List<String> labels = new ArrayList<String>(Collections.singletonList("Job :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getQualifLabel() {
        List<String> labels = new ArrayList<String>(Collections.singletonList("Qualification :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getClassificationLabel() {
        List<String> labels = new ArrayList<String>(Collections.singletonList("Classification :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getCoeffLabel() {
        List<String> labels = new ArrayList<String>(Collections.singletonList("Coefficient :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getSocialSecurityCeilingLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Security Ceiling :", "Social Security Ceiling"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getHourlyRateLabel() {
        List<String> labels = new ArrayList<String>(Collections.singletonList("Hourly Rate :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getDateSeniorityLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Seniority :", "Seniority Date :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getMonthlyRefPayLabel() {
        List<String> labels = new ArrayList<String>(Collections.singletonList("Monthly Salary Ref :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getMonthlyPayLabel() {
        List<String> labels = new ArrayList<String>(Collections.singletonList("Monthly Salary :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getTimeTableLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Monthly hours :", "Number of hours"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getEchelonLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("echelon :", "Echelon", "Ech"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getContratLabel() {
        List<String> labels = new ArrayList<String>(Collections.singletonList("Contract :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getAssignementLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Assignment :", "Assn"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getMinCoeffLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Coef.min :", "min"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getPaymentDateLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Payment on:", "Payment Date"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getPaymentPeriodLabel() {
        List<String> labels = new ArrayList<String>(Collections.singletonList("Period :"));
        return labels.get(this.random.nextInt(labels.size()));
    }

    public String getPaymentPeriodDatesLabel() {
        List<String> labels = new ArrayList<String>(Arrays.asList("Payment Period :", ""));
        return labels.get(this.random.nextInt(labels.size()));
    }

    @Override
    public String toString() {
        return "EmployeeInformation{" +
                "employeCode='" + employeCode + '\'' +
                ", registrationNumber='" + registrationNumber + '\'' +
                ", socialSecurityNumber='" + socialSecurityNumber + '\'' +
                ", assignment='" + assignment + '\'' +
                ", qualification='" + qualification + '\'' +
                ", employment='" + employment + '\'' +
                ", classification='" + classification + '\'' +
                ", echelon='" + echelon + '\'' +
                ", contratType='" + contratType + '\'' +
                ", arrivalDate='" + arrivalDate + '\'' +
                ", socialSecurityCeiling='" + socialSecurityCeiling + '\'' +
                ", timetable='" + timetable + '\'' +
                ", hourlyRate='" + hourlyRate + '\'' +
                ", mincoef='" + mincoef + '\'' +
                ", monthlyPay='" + monthlyPay + '\'' +
                ", monthlyPayRef='" + monthlyPayRef + '\'' +
                ", categoryLabel='" + categoryLabel + '\'' +
                ", dateSeniority='" + dateSeniority + '\'' +
                ", localisation='" + localisation + '\'' +
                ", meansOfPayment='" + meansOfPayment + '\'' +
                ", PaymentDate='" + PaymentDate + '\'' +
                '}';
    }

    public static class Generator implements ModelGenerator<EmployeeInformation> {
        // TODO HEADS AND CONTENT LISTS

        // The date formats of payslips: the arrival date, the payment date and the leave date
        public static final List<DateTimeFormatter> dateFormats = List.of(
                DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
                DateTimeFormatter.ofPattern("d/MM/yyyy", Locale.ENGLISH));

        // No code changes the rows of these files.
        private static final Supplier<List<DepartCommune>> departsCommData = HelperCommon.loadJsonRows(
                "payslips/employee/commonCodeInsee.json", new TypeToken<List<DepartCommune>>() {
                }.getType());
        private static final Supplier<List<CategoryEmployee>> categoriesEmpData = HelperCommon.loadJsonRows(
                "payslips/employee/employeeCode.json", new TypeToken<List<CategoryEmployee>>() {
                }.getType());
        private static final Supplier<List<CategorieCoef>> categorieCoefData = HelperCommon.loadJsonRows(
                "payslips/employee/categorie_coeff.json", new TypeToken<List<CategorieCoef>>() {
                }.getType());
        private static final Supplier<List<ConventionCollec>> convCollData = HelperCommon.loadJsonRows(
                "payslips/employee/conventions_list.json", new TypeToken<List<ConventionCollec>>() {
                }.getType());
        private static final Supplier<List<CoeffSalary>> coefSalaryData = HelperCommon.loadJsonRows(
                "payslips/employee/coeff_salary_min.json", new TypeToken<List<CoeffSalary>>() {
                }.getType());

        @Override
        public EmployeeInformation generate(GenerationContext ctx) {
            List<DepartCommune> DepartsComm = departsCommData.get();
            List<CategoryEmployee> CategoriesEmp = categoriesEmpData.get();
            List<CategorieCoef> coeffRanges = categorieCoefData.get();
            List<ConventionCollec> ConvColl = convCollData.get();
            List<CoeffSalary> CoefSalary = coefSalaryData.get();
            Random rand = ctx.getRandom();
            EmployeeInformation employeeInformation = new EmployeeInformation(rand);

            String registrationNumber = String.format("%03d", rand.nextInt(100) + 1);

            String gender = "" + (rand.nextInt(2) + 1);
            String yearBirth = String.format("%02d", rand.nextInt(99) + 1);

            String monthBirth = String.format("%02d", rand.nextInt(12) + 1);

            DepartCommune departComm = DepartsComm.get(ctx.getRandom().nextInt(DepartsComm.size()));
            String departmentCode = departComm.getCode_dept();
            String commonBirth = departComm.getCode_comm();

            String orderBirth = String.format("%03d", rand.nextInt(999) + 1);
            String keySS = String.format("%02d", rand.nextInt(99) + 1);

            String socialSecurityNumber = gender + yearBirth + monthBirth + departmentCode + commonBirth + orderBirth
                    + keySS;

            String assignment = String.format("%03d", rand.nextInt(999) + 1);

            CategoryEmployee categorieEmp = CategoriesEmp.get(ctx.getRandom().nextInt(CategoriesEmp.size()));
            List<Job> listEmp = categorieEmp.getList_job();
            Job emp = listEmp.get(ctx.getRandom().nextInt(listEmp.size()));
            String categoryLabel = categorieEmp.getCategorie();
            String employeCode = emp.getCode();
            String employment = emp.getLabel();
            /*
             * String arr[] = employment.split(" ", 4);
             * if (arr.length>=3) employment = arr[0]+ " "+ arr[1] +" "+arr[2];
             * else if (arr.length>=2 ) employment = arr[0]+ " "+ arr[1] ;
             * else employment = arr[0];
             */
            String classification = categorieEmp.getCoeffCategory().equals("executive") ? "EXECUTIVE" : "NON-EXECUTIVE";

            String echelon = String.format("%01d", rand.nextInt(9) + 1);

            int cntrType = rand.nextInt(2);
            String contratType = "";
            switch (cntrType) {
                case 0:
                    contratType = "Permanent";
                    break;
                case 1:
                    contratType = "Fixed-term";
                    break;
            }

            /////////////////
            long from = 946684800;
            long to = 1483228800;
            long date = ctx.getRandom().nextInt((int) (to - from)) + from;
            ZoneId zone = ctx.getNow().getZone();
            LocalDate d1 = Instant.ofEpochSecond(date).atZone(zone).toLocalDate();
            ////////////////
            DateTimeFormatter df = dateFormats.get(ctx.getRandom().nextInt(dateFormats.size()));
            String arrivalDate = df.format(d1);
            String mincoef = "120";
            // The coefficient is in the range of the coefficient category of the job category
            CategorieCoef range = coeffRanges.stream()
                    .filter(r -> r.getCategorie().equals(categorieEmp.getCoeffCategory())).findFirst().orElseThrow();
            int coefInt = rand.nextInt(range.getCoeffMax() - range.getCoeffMin()) + range.getCoeffMin();
            String coef = Integer.toString(coefInt);
            String socialSecurityCeiling = "2435";
            String dateSeniority = arrivalDate;
            // The coefficient category with an upper-case first letter, for example "Worker" (PAY-7)
            String coeffCategory = categorieEmp.getCoeffCategory();
            String qualification = Character.toUpperCase(coeffCategory.charAt(0)) + coeffCategory.substring(1);

            ///////////////
            long from1 = 1483228800;
            long to1 = ctx.getNow().toEpochSecond();
            long date1 = ctx.getRandom().nextInt((int) (to1 - from1)) + from1;
            LocalDate periode = Instant.ofEpochSecond(date1).atZone(zone).toLocalDate();
            //////////////
            String PaymentDate = df.format(periode.with(TemporalAdjusters.lastDayOfMonth()));

            String meansOfPayment = null;
            int randPay = rand.nextInt(2);
            switch (randPay) {
                case 0:
                    meansOfPayment = "By cheque";
                    break;
                case 1:
                    meansOfPayment = "By transfer";
                    break;
            }

            int diff = Math.abs(CoefSalary.get(0).getCoefficient() - coefInt);
            int indexCloser = 0;
            for (int j = 1; j < CoefSalary.size(); j++) {
                if (diff > Math.abs(CoefSalary.get(j).getCoefficient() - coefInt)) {
                    diff = Math.abs(CoefSalary.get(j).getCoefficient() - coefInt);
                    indexCloser = j;
                }
            }

            String monthlyPay = String.format(Locale.ROOT, "%.2f",
                    CoefSalary.get(indexCloser).getBaseMin() + (rand.nextDouble() * 200));
            String monthlyPayRef = String.format(Locale.ROOT, "%.2f", CoefSalary.get(indexCloser).getBaseMin());
            // The base salary line of the salary table shows these values (PAY-2): hours = monthly pay / hourly rate
            BigDecimal rate = BigDecimal.valueOf(10.15 + rand.nextDouble() * 10).setScale(2, RoundingMode.HALF_UP);
            String hourlyRate = rate.toPlainString();
            String timetable = new BigDecimal(monthlyPay).divide(rate, 2, RoundingMode.HALF_UP).toPlainString();

            String localisation = " ";
            ConventionCollec conv = ConvColl.get(rand.nextInt(ConvColl.size()));
            String convColl = conv.getName();

            return new EmployeeInformation(employeCode, registrationNumber, socialSecurityNumber, assignment,
                    qualification, employment, classification, echelon, contratType, arrivalDate,
                    socialSecurityCeiling, timetable, hourlyRate, mincoef, coef, monthlyPay, monthlyPayRef,
                    categoryLabel, dateSeniority, localisation, meansOfPayment, PaymentDate, periode, convColl, rand);
        }
    }
}
