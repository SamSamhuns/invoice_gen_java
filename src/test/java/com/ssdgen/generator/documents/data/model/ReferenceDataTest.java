package com.ssdgen.generator.documents.data.model;

import com.google.gson.reflect.TypeToken;
import com.ssdgen.generator.documents.InvoiceGenerator;
import com.ssdgen.generator.documents.PageImage.Renderer;
import com.ssdgen.generator.documents.PayslipGenerator;
import com.ssdgen.generator.documents.ReceiptGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperCommon;
import com.ssdgen.generator.documents.layout.InvoiceSSDGenerator;
import com.ssdgen.generator.documents.layout.amazon.AmazonLayout;
import com.ssdgen.generator.documents.layout.invoiceSSD.InvoiceSSDLayout;
import com.ssdgen.generator.documents.layout.payslip.GenericPayslipLayout;
import com.ssdgen.generator.documents.layout.receipt.GenericReceiptLayout;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;

/**
 * Regression tests for the shared reference data: load it one time (STAB-1), find logos and stamps by exact name
 * (VAL-4), open the files that have NFD names (STAB-4), and the English payslip data (PAY-8). The tests use the
 * resource bundle. Without the bundle, JUnit skips them.
 */
public class ReferenceDataTest {

    // The files of the salary lines of payslips
    private static final List<String> SALARY_FILES = List.of("composantes_remunération.json",
            "cotisations_accidents.json", "cotisations_autres.json", "cotisations_chomage.json",
            "cotisations_csg_nondeduct.json", "cotisations_prestation_fam.json", "cotisations_retraite.json",
            "cotisations_santé.json");

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Before
    public void requireBundle() {
        assumeNotNull(ReferenceDataTest.class.getClassLoader().getResource("common"));
    }

    @Test
    public void staticCollectionsKeepTheirSizeWhenDocumentsAreGenerated() throws Exception {
        generateDocuments(1);
        Map<String, Integer> before = staticCollectionSizes();
        generateDocuments(2);
        Map<String, Integer> after = staticCollectionSizes();
        Map<String, String> changed = new TreeMap<>();
        before.forEach((field, size) -> {
            if (!size.equals(after.get(field))) {
                changed.put(field, size + " -> " + after.get(field));
            }
        });
        assertEquals(Map.of(), changed);
    }

    @Test
    public void eachDocumentGetsItsOwnCompanySignatureAndProducts() {
        // There are fewer companies and signatures than draws, and many draws of products. Thus the generators often
        // select the same row again. Each draw must give a new object, because the document changes it.
        Set<Object> objects = Collections.newSetFromMap(new IdentityHashMap<>());
        int draws = 0;
        for (int i = 0; i < 2000; i++) {
            GenerationContext ctx = GenerationContext.generate();
            Company company = new Company.Generator().generate(ctx);
            objects.add(company);
            objects.add(company.getSignature());
            draws += 2;
            List<Product> products = new ProductReceiptContainer.Generator().generate(ctx).getProducts();
            objects.addAll(products);
            draws += products.size();
        }
        assertEquals(draws, objects.size());
    }

    @Test
    public void eachCompanyGetsItsOwnLogoAndStamp() throws IOException {
        // 57 names have regular expression characters, for example "Al Shirawi Enterprises (L.L.C.)"
        GenerationContext ctx = GenerationContext.generate();
        ctx.setCountry("AE_en");
        List<CSVRecord> records = HelperCommon.readCsv("common/company/companies_ae_en.csv",
                CSVFormat.newFormat(';').builder().setQuote('"').setHeader().setSkipHeaderRecord(true).get());
        int companies = 0;
        for (CSVRecord record : records) {
            String name = record.get("name");
            if (name.length() > 3) { // the same filter as Company.Generator
                assertEquals(name, new Logo(ctx, name).getName());
                String stamp = new Stamp(ctx, name).getName().replaceFirst("_rect$", "");
                assertEquals(name, Logo.companyKey(name), Logo.companyKey(stamp));
                companies++;
            }
        }
        assertTrue(companies > 0);
    }

    @Test
    public void filesWithNfdNamesOpen() throws IOException {
        GenerationContext ctx = GenerationContext.generate();
        ctx.setCountry("AE_en");
        for (String company : List.of("Engel & Völkers Dubai", "Fäm Properties Dubai")) {
            // The company gets its own logo and stamp. If the index lost the entry of a file with an NFD name, the
            // company would get a logo or a stamp of another company.
            Logo logo = new Logo(ctx, company);
            assertEquals(company, logo.getName());
            assertTrue(HelperCommon.readResource("common/logo/" + logo.getFullPath()).length > 0);
            Stamp stamp = new Stamp(ctx, company);
            assertEquals(Logo.companyKey(company), Logo.companyKey(stamp.getName().replaceFirst("_rect$", "")));
            assertTrue(HelperCommon.readResource("common/stamp/" + stamp.getFullPath()).length > 0);
        }
    }

    // Makes one document of each type. Thus the code of each element that has static collections runs.
    @Test
    public void everyCollectiveAgreementHasACodeAndOneName() throws IOException {
        // A row had its name in the code field, other rows had two or three agreements in one name or a name in
        // two keys. A payslip that drew the row without a name failed when the payslips got a JSON file (found at
        // the merge on 2026-11-30). Gson stops on a repeated key.
        List<Map<String, String>> rows = HelperCommon.readJson("payslips/employee/conventions_list.json",
                new TypeToken<List<Map<String, String>>>() {
                }.getType());
        Pattern code = Pattern.compile("[0-9]{4} *");
        Pattern joined = Pattern.compile("\\p{L}[0-9]{4}"); // a code directly after a letter: two agreements in one name
        for (Map<String, String> row : rows) {
            assertTrue(row.toString(), code.matcher(row.get("idcc")).matches());
            assertTrue(row.toString(), row.get("name") != null && !row.get("name").isBlank());
            assertFalse(row.toString(), joined.matcher(row.get("name")).find());
        }
    }

    @Test
    public void payslipDataIsEnglish() throws IOException {
        // Before the fix, English payslips showed the French salary headings, jobs, job categories and collective
        // agreements of these files (PAY-8)
        Pattern frenchWord = Pattern.compile("\\b(de|des|du|la|le|les|et|en|au|aux)\\b", Pattern.CASE_INSENSITIVE);
        List<String> texts = new ArrayList<>();
        for (String file : SALARY_FILES) {
            salaryGroups(file).forEach(group -> group.forEach(line -> texts.add((String) line.get("heading"))));
        }
        // The generator does not read the name of a job category, thus the test reads the rows as maps
        List<Map<String, Object>> categories = HelperCommon.readJson("payslips/employee/employeeCode.json",
                new TypeToken<List<Map<String, Object>>>() {
                }.getType());
        for (Map<String, Object> category : categories) {
            texts.add((String) category.get("category"));
            for (Object job : (List<?>) category.get("list_job")) {
                texts.add((String) ((Map<?, ?>) job).get("label"));
            }
        }
        for (String text : texts) {
            assertTrue(text, text.chars().allMatch(c -> c < 128));
            assertFalse(text, frenchWord.matcher(text).find());
        }
        // The agreement names keep the French names of places and organisations. Thus the test examines the start.
        List<Map<String, String>> agreements = HelperCommon.readJson("payslips/employee/conventions_list.json",
                new TypeToken<List<Map<String, String>>>() {
                }.getType());
        Pattern frenchStart = Pattern.compile("(Convention|Conventions|Accord|Accords|Statut|Grille|Recommandations"
                + "|Ancienne)\\b.*");
        for (Map<String, String> agreement : agreements) {
            assertFalse(agreement.get("name"), frenchStart.matcher(agreement.get("name")).matches());
        }
    }

    @Test
    public void payslipRatesHaveABaseAndBonusesHaveTheirOwnRate() throws IOException {
        for (String file : SALARY_FILES) {
            for (List<Map<String, Object>> group : salaryGroups(file)) {
                for (Map<String, Object> line : group) {
                    double base = number(line.get("base"));
                    double rate = number(line.get("salaryRate"));
                    // The rate 2 of a pay component identifies an overtime line. The generator sets its hours.
                    boolean overtime = file.startsWith("composantes") && rate == 2;
                    // Before the fix, a CSG/CRDS line had a rate and no base. Thus the page showed the rate with no
                    // base and no amount (PAY-8).
                    assertTrue(file + ": " + line, rate == 0 || base != 0 || overtime);
                    // Before the fix, the seniority bonus (base 1: the base salary) had the rate 2, the marker of the
                    // hourly rate plus up to 10. Thus the bonus was 10 to 30 % of the base salary (PAY-8).
                    assertFalse(file + ": " + line, file.startsWith("composantes") && base == 1 && rate == 2);
                }
            }
        }
    }

    // The groups of salary lines of a file, each line as a map from the field name to the value
    private static List<List<Map<String, Object>>> salaryGroups(String file) throws IOException {
        return HelperCommon.readJson("payslips/salary/" + file, new TypeToken<List<List<Map<String, Object>>>>() {
        }.getType());
    }

    // A number of a data file, or 0 for null
    private static double number(Object value) {
        return value == null ? 0 : ((Number) value).doubleValue();
    }

    private void generateDocuments(int round) throws Exception {
        Path dir = tmp.newFolder("round" + round).toPath();
        InvoiceGenerator.getInstance().generateInvoice(new AmazonLayout(),
                new InvoiceModel.Generator().generate(GenerationContext.generate()),
                dir.resolve("i.pdf"), dir.resolve("i.xml"), dir.resolve("i.jpg"), dir.resolve("i.json"),
                Renderer.PDFBOX);
        InvoiceSSDGenerator.getInstance().generateInvoice(new InvoiceSSDLayout(),
                new InvoiceModel.Generator().generate(GenerationContext.generate()),
                dir.resolve("s.pdf"), dir.resolve("s.xml"), dir.resolve("s.jpg"), dir.resolve("s-eval.xml"));
        PayslipGenerator.getInstance().generatePayslip(new GenericPayslipLayout(),
                new PayslipModel.Generator().generate(GenerationContext.generate()),
                dir.resolve("p.pdf"), dir.resolve("p.xml"), dir.resolve("p.jpg"), dir.resolve("p.json"), null,
                Renderer.PDFBOX);
        ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(),
                new ReceiptModel.Generator().generate(GenerationContext.generate()),
                dir.resolve("r.pdf"), dir.resolve("r.xml"), dir.resolve("r.jpg"), dir.resolve("r.json"), null,
                Renderer.PDFBOX);
    }

    // The size of each static collection in the model, generator, element and layout classes. The helper classes
    // have caches that can grow, thus the scan does not include them.
    private static Map<String, Integer> staticCollectionSizes() throws Exception {
        Path classes = Path.of(GenerationContext.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path documents = classes.resolve("com/ssdgen/generator/documents");
        Map<String, Integer> sizes = new TreeMap<>();
        try (Stream<Path> files = Files.walk(documents)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".class")).toList()) {
                String name = classes.relativize(file).toString().replace('/', '.').replaceAll("\\.class$", "");
                if (name.contains(".data.helper.")) {
                    continue;
                }
                for (Field field : Class.forName(name).getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers())) {
                        continue;
                    }
                    field.setAccessible(true);
                    Object value = field.get(null);
                    if (value instanceof Collection<?> collection) {
                        sizes.put(name + "." + field.getName(), collection.size());
                    } else if (value instanceof Map<?, ?> map) {
                        sizes.put(name + "." + field.getName(), map.size());
                    }
                }
            }
        }
        assertTrue(sizes.size() > 50);
        return sizes;
    }
}
