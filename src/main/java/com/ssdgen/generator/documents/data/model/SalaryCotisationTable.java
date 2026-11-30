package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

public class SalaryCotisationTable {

    private final Random random;
    private List<SalaryLine> salaryTableLines = new ArrayList<SalaryLine>();
    private float baseSalary = 1539.42f;
    private float brutSalary = 1539.42f;
    private float netSalary = 0;
    private float netImposabel = 0;
    private float tauxHorr = 10.15f;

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
            String employerRateHead, String employerContrHead, Random random) {
        this.codeElementHead = codeElementHead;
        this.headingHead = headingHead;
        this.baseHead = baseHead;
        this.salaryRateHead = salaryRateHead;
        this.employeeContrHead = employeeContrHead;
        this.employerRateHead = employerRateHead;
        this.employerContrHead = employerContrHead;
        this.random = random;
    }

    public void addLineSalary(SalaryLine sLine) {
        salaryTableLines.add(sLine);
        // TODO ADD THE NECESSARY CALCULATIONS
    }

    public List<Float> getTotalCotisations(List<SalaryLine> listCot) {
        float sumEmployee = 0;
        float sumEmployer = 0;
        List<Float> list = new ArrayList<>();

        for (int i = 0; i < listCot.size(); i++) {
            sumEmployee += listCot.get(i).getEmployeeContributions();
            sumEmployer += listCot.get(i).getEmployerContributions();
        }
        list.add(sumEmployee);
        list.add(sumEmployer);
        return list;
    }

    public List<SalaryLine> getTotalCotisationslist(List<Float> listCot) {
        List<SalaryLine> totalCot = new ArrayList<SalaryLine>();
        int rnd = random.nextInt(2);
        switch (rnd) {
            case 0:
                SalaryLine s = new SalaryLine(0, "Total deductions", 0, 0, listCot.get(0), 0, listCot.get(1));
                totalCot.add(s);
                break;
            case 1:
                SalaryLine s1 = new SalaryLine(0, "TOTAL EMPLOYEE CONTRIBUTIONS", 0, 0, listCot.get(0),
                        0, 0);
                totalCot.add(s1);
                SalaryLine s2 = new SalaryLine(0, "TOTAL EMPLOYER CONTRIBUTIONS", 0, 0, 0, 0,
                        listCot.get(1));
                totalCot.add(s2);
                break;
        }
        return totalCot;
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

    public float getBaseSalary() {
        return baseSalary;
    }

    public float getBrutSalary() {
        return brutSalary;
    }

    public float getNetSalary() {
        return netSalary;
    }

    public void setBaseSalary(float baseSalary) {
        this.baseSalary = baseSalary;
    }

    public void setBrutSalary(float brutSalary) {
        this.brutSalary = brutSalary;
    }

    public void setNetSalary(float netSalary) {
        this.netSalary = netSalary;
    }

    public double getTauxHorr() {
        return tauxHorr;
    }

    public void setTauxHorr(float tauxHorr) {
        this.tauxHorr = tauxHorr;
    }

    public float getNetImposabel() {
        return netImposabel;
    }

    public void setNetImposabel(float netImposabel) {
        this.netImposabel = netImposabel;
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
                "en", List.of("Designation", "Headings", "Wording"));
        private static final Map<String, List<String>> baseHeads = Map.of(
                "fr", List.of("Base", "Nombre ou base", "Quantité ou base"),
                "en", List.of("Base", "Number or base", "Quantity or base"));
        private static final Map<String, List<String>> salaryRateHeads = Map.of(
                "fr", List.of("Taux salarial", "Taux ou %", "Tx. SAL", "TAUX"),
                "en", List.of("Wage Rate", "Rate or %", "RATE"));
        private static final Map<String, List<String>> employeeContrHeads = Map.of(
                "fr", List.of("Cot. Salariales", "Montant", "Mt. SAL", "Montant salarial", "À déduire"),
                "en", List.of("Cost Salaries", "Raise", "Salary Amount"));
        private static final Map<String, List<String>> employerRateHeads = Map.of(
                "fr", List.of("Taux patronal", "Tx. PAT", "Taux"),
                "en", List.of("To employers", "Rate"));
        private static final Map<String, List<String>> employerContrHeads = Map.of(
                "fr", List.of("Cot. Patronales", "Montant", "Mt. PAT", "Mt. Patronal"),
                "en", List.of("Cost Employers", "Raise"));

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

        // Gives a copy of a random group of salary lines
        private static List<SalaryLine> randomGroup(Supplier<List<List<SalaryLine>>> groups, GenerationContext ctx) {
            List<List<SalaryLine>> all = groups.get();
            List<SalaryLine> copy = new ArrayList<>();
            for (SalaryLine line : all.get(ctx.getRandom().nextInt(all.size()))) {
                copy.add(new SalaryLine(line.getCodeElement(), line.getHeading(), line.getBase(),
                        line.getSalaryRate(), line.getEmployeeContributions(), line.getEmployerRate(),
                        line.getEmployerContributions()));
            }
            return copy;
        }

        // @Override
        public SalaryCotisationTable generate(GenerationContext ctx, String brutSal) {

            float brut;
            float tauxHorr;
            float base;
            List<SalaryLine> listCotisations = new ArrayList<SalaryLine>();

            String language = ctx.getLanguagePayslip();
            SalaryCotisationTable salaryTableContainer = new SalaryCotisationTable(
                    ctx.pick(codeElementHeads.get(language)),
                    ctx.pick(headingHeads.get(language)),
                    ctx.pick(baseHeads.get(language)),
                    ctx.pick(salaryRateHeads.get(language)),
                    ctx.pick(employeeContrHeads.get(language)),
                    ctx.pick(employerRateHeads.get(language)),
                    ctx.pick(employerContrHeads.get(language)),
                    ctx.getRandom());

            // composantes remun
            List<SalaryLine> composantesRemunLines = randomGroup(composantesRenum, ctx);

            if (composantesRemunLines.size() == 1) {

                // **
                brut = Float.parseFloat(brutSal.replace(',', '.'));
                // brut=
                // (float)(salaryTableContainer.getBrutSalary()+salaryTableContainer.random.nextDouble()*100);
                salaryTableContainer.setBrutSalary(brut);
                SalaryLine s = composantesRemunLines.get(0);
                s.setEmployeeContributions(brut);
                salaryTableContainer.addLineSalary(s);
            } else {
                tauxHorr = (float) salaryTableContainer.getTauxHorr() + salaryTableContainer.random.nextFloat() * 10;
                salaryTableContainer.setTauxHorr(tauxHorr);

                // la base
                brut = Float.parseFloat(brutSal.replace(',', '.'));
                SalaryLine s = composantesRemunLines.get(0);
                s.setBase(brut / tauxHorr);
                s.setSalaryRate(tauxHorr);
                base = brut;// s.getBase()*tauxHorr;
                s.setEmployeeContributions(base);
                salaryTableContainer.addLineSalary(s);

                // The pay lines between the base salary and the gross salary. In the file, base 1 is the base
                // salary, base 2 is a random base, and salary rate 2 is the hourly rate plus up to 10.
                // - overtime (the base is a number of hours): amount = hours x rate
                // - bonus (base 1): amount = base salary x rate / 100
                // - fixed amount, for example a benefit in kind (a base and no rate): amount = base
                // - subtotal (no base and no rate): amount = the sum of the lines above it. The gross salary does not
                //   include it.
                // gross salary = base salary + the amounts of the lines that are not subtotals
                for (int i = 1; i < composantesRemunLines.size() - 1; i++) {
                    SalaryLine s1 = composantesRemunLines.get(i);
                    boolean bonus = s1.getBase() == 1;
                    if (bonus)
                        s1.setBase(base);
                    else if (s1.getBase() == 2)
                        s1.setBase(salaryTableContainer.random.nextFloat() * 200);
                    if (s1.getSalaryRate() == 2)
                        s1.setSalaryRate(tauxHorr + salaryTableContainer.random.nextFloat() * 10);
                    if (s1.getBase() == 0 && s1.getSalaryRate() == 0) {
                        s1.setEmployeeContributions(brut);
                    } else {
                        if (s1.getSalaryRate() == 0)
                            s1.setEmployeeContributions(s1.getBase());
                        else if (bonus)
                            s1.setEmployeeContributions(s1.getBase() * s1.getSalaryRate() / 100);
                        else
                            s1.setEmployeeContributions(s1.getBase() * s1.getSalaryRate());
                        brut += s1.getEmployeeContributions();
                    }
                    salaryTableContainer.addLineSalary(s1);
                }
                salaryTableContainer.setBrutSalary(brut);

                SalaryLine s2 = composantesRemunLines.get(composantesRemunLines.size() - 1);
                s2.setEmployeeContributions(brut);
                salaryTableContainer.addLineSalary(s2);
            }
            // santé
            List<SalaryLine> santeLines = randomGroup(santeCotisations, ctx);
            for (int i = 0; i < santeLines.size(); i++) {
                SalaryLine s = santeLines.get(i);
                if (s.getBase() == 1)
                    s.setBase(brut);
                if (s.getSalaryRate() != 0)
                    s.setEmployeeContributions(s.getBase() * s.getSalaryRate() / 100);
                if (s.getEmployerRate() != 0)
                    s.setEmployerContributions(s.getBase() * s.getEmployerRate() / 100);
                salaryTableContainer.addLineSalary(s);
                listCotisations.add(s);
            }
            // accident de travail
            List<SalaryLine> accidentLines = randomGroup(accidentCotisation, ctx);
            for (int i = 0; i < accidentLines.size(); i++) {
                SalaryLine s = accidentLines.get(i);
                if (s.getBase() == 1)
                    s.setBase(brut);
                if (s.getSalaryRate() != 0)
                    s.setEmployeeContributions(s.getBase() * s.getSalaryRate() / 100);
                if (s.getEmployerRate() != 0)
                    s.setEmployerContributions(s.getBase() * s.getEmployerRate() / 100);
                salaryTableContainer.addLineSalary(s);
                listCotisations.add(s);
            }
            // Retraite
            List<SalaryLine> retraiteLines = randomGroup(retaraiteCotisation, ctx);
            for (int i = 0; i < retraiteLines.size(); i++) {
                SalaryLine s = retraiteLines.get(i);
                if (s.getBase() == 1)
                    s.setBase(brut);
                if (s.getSalaryRate() != 0)
                    s.setEmployeeContributions(s.getBase() * s.getSalaryRate() / 100);
                if (s.getEmployerRate() != 0)
                    s.setEmployerContributions(s.getBase() * s.getEmployerRate() / 100);
                salaryTableContainer.addLineSalary(s);
                listCotisations.add(s);
            }
            // prestations familiales
            List<SalaryLine> prestationLines = randomGroup(prestationsCotisation, ctx);
            for (int i = 0; i < prestationLines.size(); i++) {
                SalaryLine s = prestationLines.get(i);
                if (s.getBase() == 1)
                    s.setBase(brut);
                if (s.getSalaryRate() != 0)
                    s.setEmployeeContributions(s.getBase() * s.getSalaryRate() / 100);
                if (s.getEmployerRate() != 0)
                    s.setEmployerContributions(s.getBase() * s.getEmployerRate() / 100);
                salaryTableContainer.addLineSalary(s);
                listCotisations.add(s);
            }
            // chomage
            List<SalaryLine> chomageLines = randomGroup(chomageCotisation, ctx);
            for (int i = 0; i < chomageLines.size(); i++) {
                SalaryLine s = chomageLines.get(i);
                if (s.getBase() == 1)
                    s.setBase(brut);
                if (s.getSalaryRate() != 0)
                    s.setEmployeeContributions(s.getBase() * s.getSalaryRate() / 100);
                if (s.getEmployerRate() != 0)
                    s.setEmployerContributions(s.getBase() * s.getEmployerRate() / 100);
                salaryTableContainer.addLineSalary(s);
                listCotisations.add(s);
            }
            // autres contributions due à l'emplyeur
            List<SalaryLine> otherCotLines = randomGroup(othercotisations, ctx);
            for (int i = 0; i < otherCotLines.size(); i++) {
                SalaryLine s = otherCotLines.get(i);
                if (s.getBase() == 1)
                    s.setBase(brut);
                if (s.getSalaryRate() != 0)
                    s.setEmployeeContributions(s.getBase() * s.getSalaryRate() / 100);
                if (s.getEmployerRate() != 0)
                    s.setEmployerContributions(s.getBase() * s.getEmployerRate() / 100);
                salaryTableContainer.addLineSalary(s);
                listCotisations.add(s);
            }
            // Total des retenues
            List<Float> totalRetenue = salaryTableContainer.getTotalCotisations(listCotisations);

            List<SalaryLine> totalCotisations = salaryTableContainer.getTotalCotisationslist(totalRetenue);
            for (int i = 0; i < totalCotisations.size(); i++) {
                salaryTableContainer.addLineSalary(totalCotisations.get(i));
            }
            // Total imposable
            float netImpos = brut - totalRetenue.get(0);
            salaryTableContainer.setNetImposabel(netImpos);
            SalaryLine netimposable = new SalaryLine(0, "Net taxable", 0, 0, netImpos, 0, 0);
            salaryTableContainer.addLineSalary(netimposable);

            // csg non deductible
            List<SalaryLine> csgCotLines = randomGroup(csgcotisations, ctx);
            for (int i = 0; i < csgCotLines.size(); i++) {
                SalaryLine s = csgCotLines.get(i);
                if (s.getBase() == 1)
                    s.setBase(brut);
                if (s.getSalaryRate() != 0)
                    s.setEmployeeContributions(s.getBase() * s.getSalaryRate() / 100);
                if (s.getEmployerRate() != 0)
                    s.setEmployerContributions(s.getBase() * s.getEmployerRate() / 100);
                csgCotLines.set(i, s);
                salaryTableContainer.addLineSalary(s);
            }
            float adeduire = 0;
            // a deduite du net imoosable
            for (int i = 0; i < csgCotLines.size(); i++) {
                adeduire += csgCotLines.get(i).getEmployeeContributions();
            }
            float net = netimposable.getEmployeeContributions() - adeduire;

            salaryTableContainer.setNetSalary(net);
            // net à payer avnt impot sur le revenue
            SalaryLine s1 = new SalaryLine(0, "NET PAY BEFORE INCOME TAX", 0, 0, net, 0, 0);
            salaryTableContainer.addLineSalary(s1);
            //
            return salaryTableContainer;
        }
    }
}
