package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.google.gson.reflect.TypeToken;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

/**
 * The salary table of a payslip and the income tax. The values are BigDecimal numbers with two decimals, as the page
 * shows them. Each amount of a line has one rounding (HALF_UP to the cent), and each total is the sum of the rounded
 * amounts (PAY-9, as IMP-2 for invoices).
 */
public class SalaryCotisationTable {

    private List<SalaryLine> salaryTableLines = new ArrayList<SalaryLine>();
    private BigDecimal netTaxable;
    private BigDecimal netBeforeTax;
    private BigDecimal incomeTaxRate;
    private BigDecimal incomeTax;

    // News
    private String codeElementHead;
    private String headingHead;
    private String baseHead;
    private String salaryRateHead;
    private String employeeContrHead;
    private String employerRateHead;
    private String employerContrHead;

    public SalaryCotisationTable(String codeElementHead, String headingHead, String baseHead, String salaryRateHead,
            String employeeContrHead,
            String employerRateHead, String employerContrHead) {
        this.codeElementHead = codeElementHead;
        this.headingHead = headingHead;
        this.baseHead = baseHead;
        this.salaryRateHead = salaryRateHead;
        this.employeeContrHead = employeeContrHead;
        this.employerRateHead = employerRateHead;
        this.employerContrHead = employerContrHead;
    }

    public void addLineSalary(SalaryLine sLine) {
        salaryTableLines.add(sLine);
    }

    public List<SalaryLine> getSalaryTableLines() {
        return salaryTableLines;
    }

    public String getCodeElementHead() {
        return codeElementHead;
    }

    public String getHeadingHead() {
        return headingHead;
    }

    public String getBaseHead() {
        return baseHead;
    }

    public String getSalaryRateHead() {
        return salaryRateHead;
    }

    public String getEmployeeContrHead() {
        return employeeContrHead;
    }

    public String getEmployerRateHead() {
        return employerRateHead;
    }

    public String getEmployerContrHead() {
        return employerContrHead;
    }

    public void setSalaryTableLines(List<SalaryLine> salaryTableLines) {
        this.salaryTableLines = salaryTableLines;
    }

    public void setCodeElementHead(String codeElementHead) {
        this.codeElementHead = codeElementHead;
    }

    public void setHeadingHead(String headingHead) {
        this.headingHead = headingHead;
    }

    public void setBaseHead(String baseHead) {
        this.baseHead = baseHead;
    }

    public void setSalaryRateHead(String salaryRateHead) {
        this.salaryRateHead = salaryRateHead;
    }

    public void setEmployeeContrHead(String employeeContrHead) {
        this.employeeContrHead = employeeContrHead;
    }

    public void setEmployerRateHead(String employerRateHead) {
        this.employerRateHead = employerRateHead;
    }

    public void setEmployerContrHead(String employerContrHead) {
        this.employerContrHead = employerContrHead;
    }

    /** The gross salary minus the total of the employee contributions. */
    public BigDecimal getNetTaxable() {
        return netTaxable;
    }

    /** The net taxable salary minus the contributions that are not deductible. */
    public BigDecimal getNetBeforeTax() {
        return netBeforeTax;
    }

    /** The rate of the income tax, in percent, with two decimals. */
    public BigDecimal getIncomeTaxRate() {
        return incomeTaxRate;
    }

    /** The net taxable salary times the rate of the income tax, rounded to the cent. */
    public BigDecimal getIncomeTax() {
        return incomeTax;
    }

    /** The net pay before income tax minus the income tax. */
    public BigDecimal getNetPay() {
        return netBeforeTax.subtract(incomeTax);
    }

    @Override
    public String toString() {
        return "SalaryCotisationTable{" +
                "salaryTableLines=" + salaryTableLines +
                '}';
    }

    public static class Generator {// implements ModelGenerator<SalaryCotisationTable> {

        private static final Map<String, List<String>> codeElementHeads = Map.of(
                "fr", List.of("Élément"),
                "en", List.of("Element"));
        private static final Map<String, List<String>> headingHeads = Map.of(
                "fr", List.of("Désignation", "Rubriques", "libellé"),
                "en", List.of("Designation", "Headings", "Description"));
        private static final Map<String, List<String>> baseHeads = Map.of(
                "fr", List.of("Base", "Nombre ou base", "Quantité ou base"),
                "en", List.of("Base", "Number or base", "Quantity or base"));
        private static final Map<String, List<String>> salaryRateHeads = Map.of(
                "fr", List.of("Taux salarial", "Taux ou %", "Tx. SAL", "TAUX"),
                "en", List.of("Wage Rate", "Rate or %", "RATE"));
        private static final Map<String, List<String>> employeeContrHeads = Map.of(
                "fr", List.of("Cot. Salariales", "Montant", "Mt. SAL", "Montant salarial", "À déduire"),
                "en", List.of("Employee contributions", "Amount", "Employee amount"));
        private static final Map<String, List<String>> employerRateHeads = Map.of(
                "fr", List.of("Taux patronal", "Tx. PAT", "Taux"),
                "en", List.of("Employer rate", "Rate"));
        private static final Map<String, List<String>> employerContrHeads = Map.of(
                "fr", List.of("Cot. Patronales", "Montant", "Mt. PAT", "Mt. Patronal"),
                "en", List.of("Employer contributions", "Employer amount"));

        // Each file has groups of salary lines. A document gets a copy of one group, thus the groups do not change.
        // health contributions
        private static final Supplier<List<List<SalaryLine>>> santeCotisations =
                loadGroups("payslips/salary/cotisations_santé.json");
        // work accident contributions
        private static final Supplier<List<List<SalaryLine>>> accidentCotisation =
                loadGroups("payslips/salary/cotisations_accidents.json");
        // pension contributions
        private static final Supplier<List<List<SalaryLine>>> retaraiteCotisation =
                loadGroups("payslips/salary/cotisations_retraite.json");
        // family benefit contributions
        private static final Supplier<List<List<SalaryLine>>> prestationsCotisation =
                loadGroups("payslips/salary/cotisations_prestation_fam.json");
        // unemployment contributions
        private static final Supplier<List<List<SalaryLine>>> chomageCotisation =
                loadGroups("payslips/salary/cotisations_chomage.json");
        // other contributions
        private static final Supplier<List<List<SalaryLine>>> othercotisations =
                loadGroups("payslips/salary/cotisations_autres.json");
        // CSG that is not deductible
        private static final Supplier<List<List<SalaryLine>>> csgcotisations =
                loadGroups("payslips/salary/cotisations_csg_nondeduct.json");
        // pay components
        private static final Supplier<List<List<SalaryLine>>> composantesRenum =
                loadGroups("payslips/salary/composantes_remunération.json");

        private static Supplier<List<List<SalaryLine>>> loadGroups(String file) {
            return HelperCommon.loadJsonRows(file, new TypeToken<List<List<SalaryLine>>>() {
            }.getType());
        }

        // Gives a copy of a random group of salary lines, with the values that the page shows: two decimals. Some
        // rates of the files have three decimals; the amounts use the rounded rates.
        private static List<SalaryLine> randomGroup(Supplier<List<List<SalaryLine>>> groups, GenerationContext ctx) {
            List<List<SalaryLine>> all = groups.get();
            List<SalaryLine> copy = new ArrayList<>();
            for (SalaryLine line : all.get(ctx.getRandom().nextInt(all.size()))) {
                copy.add(new SalaryLine(line.getCodeElement(), line.getHeading(), cents(line.getBase()),
                        cents(line.getSalaryRate()), cents(line.getEmployeeContributions()),
                        cents(line.getEmployerRate()), cents(line.getEmployerContributions())));
            }
            return copy;
        }

        private static BigDecimal cents(BigDecimal value) {
            return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
        }

        private static BigDecimal cents(double value) {
            return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
        }

        // base x rate / 100, rounded to the cent
        private static BigDecimal percent(BigDecimal base, BigDecimal rate) {
            return base.multiply(rate).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
        }

        private static boolean isZero(BigDecimal value) {
            return value == null || value.signum() == 0;
        }

        // True if the value of the file is the marker, for example base 1
        private static boolean isMarker(BigDecimal value, int marker) {
            return value != null && value.compareTo(BigDecimal.valueOf(marker)) == 0;
        }

        private static BigDecimal orZero(BigDecimal value) {
            return value == null ? BigDecimal.ZERO : value;
        }

        // A contribution: base 1 is the gross salary, and an amount is the base times its rate / 100. A line without a
        // rate keeps the amount of the file.
        private static void contribution(SalaryLine line, BigDecimal gross) {
            if (isMarker(line.getBase(), 1)) {
                line.setBase(gross);
            }
            if (!isZero(line.getSalaryRate())) {
                line.setEmployeeContributions(percent(line.getBase(), line.getSalaryRate()));
            }
            if (!isZero(line.getEmployerRate())) {
                line.setEmployerContributions(percent(line.getBase(), line.getEmployerRate()));
            }
        }

        // @Override
        public SalaryCotisationTable generate(GenerationContext ctx, EmployeeInformation info) {
            Random random = ctx.getRandom();
            String language = ctx.getLanguagePayslip();
            SalaryCotisationTable table = new SalaryCotisationTable(
                    ctx.pick(codeElementHeads.get(language)),
                    ctx.pick(headingHeads.get(language)),
                    ctx.pick(baseHeads.get(language)),
                    ctx.pick(salaryRateHeads.get(language)),
                    ctx.pick(employeeContrHeads.get(language)),
                    ctx.pick(employerRateHeads.get(language)),
                    ctx.pick(employerContrHeads.get(language)));

            // The pay components. The last line of a group is the gross salary.
            BigDecimal monthlyPay = new BigDecimal(info.getMonthlyPay());
            BigDecimal hourlyRate = new BigDecimal(info.getHourlyRate());
            List<SalaryLine> payLines = randomGroup(composantesRenum, ctx);
            BigDecimal gross = monthlyPay;
            if (payLines.size() > 1) {
                // The base salary: the monthly hours and the hourly rate of the employee information, and the
                // monthly pay (PAY-2)
                SalaryLine baseLine = payLines.getFirst();
                baseLine.setBase(new BigDecimal(info.getTimetable()));
                baseLine.setSalaryRate(hourlyRate);
                baseLine.setEmployeeContributions(monthlyPay);
                table.addLineSalary(baseLine);

                // The pay lines between the base salary and the gross salary. In the file, base 1 is the base
                // salary, base 2 is a random base, and salary rate 2 is the overtime rate at 25 %: 1.25 x the hourly
                // rate, rounded to the cent (PAY-10).
                // - overtime (the base is a number of hours): amount = hours x rate
                // - bonus (base 1): amount = base salary x rate / 100
                // - fixed amount, for example a benefit in kind (a base and no rate): amount = base
                // - subtotal (no base and no rate): amount = the sum of the lines above it. The gross salary does not
                //   include it.
                // gross salary = base salary + the amounts of the lines that are not subtotals
                for (SalaryLine line : payLines.subList(1, payLines.size() - 1)) {
                    boolean bonus = isMarker(line.getBase(), 1);
                    if (bonus) {
                        line.setBase(monthlyPay);
                    } else if (isMarker(line.getBase(), 2)) {
                        line.setBase(cents(random.nextDouble() * 200));
                    }
                    if (isMarker(line.getSalaryRate(), 2)) {
                        line.setSalaryRate(hourlyRate.multiply(new BigDecimal("1.25"))
                                .setScale(2, RoundingMode.HALF_UP));
                    }
                    if (isZero(line.getBase()) && isZero(line.getSalaryRate())) {
                        line.setEmployeeContributions(gross);
                    } else {
                        BigDecimal amount = isZero(line.getSalaryRate()) ? line.getBase()
                                : bonus ? percent(line.getBase(), line.getSalaryRate())
                                : line.getBase().multiply(line.getSalaryRate()).setScale(2, RoundingMode.HALF_UP);
                        line.setEmployeeContributions(amount);
                        gross = gross.add(amount);
                    }
                    table.addLineSalary(line);
                }
            }
            SalaryLine grossLine = payLines.getLast();
            grossLine.setEmployeeContributions(gross);
            table.addLineSalary(grossLine);

            // The contributions, in the order of the page: health, work accidents, pension, family benefits,
            // unemployment and the other contributions
            List<SalaryLine> contributions = new ArrayList<SalaryLine>();
            for (Supplier<List<List<SalaryLine>>> groups : List.of(santeCotisations, accidentCotisation,
                    retaraiteCotisation, prestationsCotisation, chomageCotisation, othercotisations)) {
                for (SalaryLine line : randomGroup(groups, ctx)) {
                    contribution(line, gross);
                    table.addLineSalary(line);
                    contributions.add(line);
                }
            }
            // The totals are the sums of the amounts that the lines show
            BigDecimal employeeTotal = BigDecimal.ZERO;
            BigDecimal employerTotal = BigDecimal.ZERO;
            for (SalaryLine line : contributions) {
                employeeTotal = employeeTotal.add(orZero(line.getEmployeeContributions()));
                employerTotal = employerTotal.add(orZero(line.getEmployerContributions()));
            }
            if (random.nextInt(2) == 0) {
                table.addLineSalary(new SalaryLine(0, "Total deductions", null, null, employeeTotal, null,
                        employerTotal));
            } else {
                table.addLineSalary(new SalaryLine(0, "TOTAL EMPLOYEE CONTRIBUTIONS", null, null, employeeTotal,
                        null, null));
                table.addLineSalary(new SalaryLine(0, "TOTAL EMPLOYER CONTRIBUTIONS", null, null, null, null,
                        employerTotal));
            }
            table.netTaxable = gross.subtract(employeeTotal);
            table.addLineSalary(new SalaryLine(0, "Net taxable", null, null, table.netTaxable, null, null));

            // The contributions that are not deductible from the taxable salary
            BigDecimal notDeductible = BigDecimal.ZERO;
            for (SalaryLine line : randomGroup(csgcotisations, ctx)) {
                contribution(line, gross);
                table.addLineSalary(line);
                notDeductible = notDeductible.add(orZero(line.getEmployeeContributions()));
            }
            table.netBeforeTax = table.netTaxable.subtract(notDeductible);
            table.addLineSalary(new SalaryLine(0, "NET PAY BEFORE INCOME TAX", null, null, table.netBeforeTax, null,
                    null));

            // The income tax: net taxable salary x rate / 100, with a rate of 10 to 20 % that has the two decimals of
            // the page (PAY-2, PAY-9)
            table.incomeTaxRate = cents(10 + random.nextDouble() * 10);
            table.incomeTax = percent(table.netTaxable, table.incomeTaxRate);
            return table;
        }
    }
}
