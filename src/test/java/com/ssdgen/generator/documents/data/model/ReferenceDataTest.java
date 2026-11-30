package com.ssdgen.generator.documents.data.model;

import com.google.gson.reflect.TypeToken;
import com.ssdgen.generator.documents.InvoiceGenerator;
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
 * (VAL-4), and open the files that have NFD names (STAB-4). The tests use the resource bundle. Without the bundle,
 * JUnit skips them.
 */
public class ReferenceDataTest {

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
        assertEquals(entries("common/logo/ae_en/metadata.json") + entries("common/logo/fr/metadata.json"),
                Logo.getLogoList().size());
        assertEquals(entries("common/stamp/ae_en/metadata.json"), Stamp.getStampList().size());
        GenerationContext ctx = GenerationContext.generate();
        ctx.setCountry("AE_en");
        for (String company : List.of("Engel & Völkers Dubai", "Fäm Properties Dubai")) {
            assertTrue(HelperCommon.readResource("common/logo/" + new Logo(ctx, company).getFullPath()).length > 0);
            assertTrue(HelperCommon.readResource("common/stamp/" + new Stamp(ctx, company).getFullPath()).length > 0);
        }
    }

    private static int entries(String metadataFile) throws IOException {
        List<Object> entries = HelperCommon.readJson(metadataFile, new TypeToken<List<Object>>() {
        }.getType());
        return entries.size();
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

    private void generateDocuments(int round) throws Exception {
        Path dir = tmp.newFolder("round" + round).toPath();
        InvoiceGenerator.getInstance().generateInvoice(new AmazonLayout(),
                new InvoiceModel.Generator().generate(GenerationContext.generate()),
                dir.resolve("i.pdf"), dir.resolve("i.xml"), dir.resolve("i.jpg"), dir.resolve("i.json"));
        InvoiceSSDGenerator.getInstance().generateInvoice(new InvoiceSSDLayout(),
                new InvoiceModel.Generator().generate(GenerationContext.generate()),
                dir.resolve("s.pdf"), dir.resolve("s.xml"), dir.resolve("s.jpg"), dir.resolve("s.json"),
                dir.resolve("s-eval.xml"));
        PayslipGenerator.getInstance().generatePayslip(new GenericPayslipLayout(),
                new PayslipModel.Generator().generate(GenerationContext.generate()),
                dir.resolve("p.pdf"), dir.resolve("p.xml"), dir.resolve("p.jpg"), dir.resolve("p.json"), null);
        ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(),
                new ReceiptModel.Generator().generate(GenerationContext.generate()),
                dir.resolve("r.pdf"), dir.resolve("r.xml"), dir.resolve("r.jpg"), dir.resolve("r.json"), null);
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
