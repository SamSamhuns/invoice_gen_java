package com.ssdgen.generator.documents;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.data.model.PayslipModel;
import com.ssdgen.generator.documents.data.model.ReceiptModel;
import com.ssdgen.generator.documents.layout.InvoiceLayout;
import com.ssdgen.generator.documents.layout.amazon.AmazonLayout;
import com.ssdgen.generator.documents.layout.bdmobilier.BDmobilierLayout;
import com.ssdgen.generator.documents.layout.cdiscount.CdiscountLayout;
import com.ssdgen.generator.documents.layout.naturedecouvertes.NatureDecouvertesLayout;
import com.ssdgen.generator.documents.layout.payslip.GenericPayslipLayout;
import com.ssdgen.generator.documents.layout.receipt.GenericReceiptLayout;
import org.junit.Assume;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.Assert.assertTrue;

/**
 * Runs the output validator of TODO.md item TEST-1. The first test generates a small batch and validates it. The
 * second test validates the directory in the system property validate.dir, for example generated_data/admin.
 */
public class OutputValidatorTest {

    // The seeds and the time are fixed, thus each run validates the same documents.
    private static final ZonedDateTime NOW = ZonedDateTime.of(2019, 12, 30, 15, 4, 5, 0, ZoneOffset.UTC);

    @Test
    public void generatedBatchPassesTheEnforcedRules() throws Exception {
        Path dir = Paths.get("target/validator");
        Files.createDirectories(dir);
        try (Stream<Path> old = Files.list(dir)) {
            for (Path file : old.toList()) {
                Files.delete(file);
            }
        }
        // the 4 layouts of the web API, with the file names of the web API
        List<InvoiceLayout> layouts = List.of(new AmazonLayout(), new BDmobilierLayout(), new CdiscountLayout(),
                new NatureDecouvertesLayout());
        for (int i = 1; i <= 12; i++) {
            InvoiceLayout layout = layouts.get(i % layouts.size());
            String stem = "invoice_" + layout.name() + "_" + i;
            InvoiceModel model = new InvoiceModel.Generator().generate(GenerationContext.generate(i, NOW));
            InvoiceGenerator.getInstance().generateInvoice(layout, model, dir.resolve(stem + ".pdf"),
                    dir.resolve(stem + ".xml"), dir.resolve(stem + ".jpg"), dir.resolve(stem + ".json"));
        }
        for (int i = 1; i <= 6; i++) {
            PayslipModel payslip = new PayslipModel.Generator().generate(GenerationContext.generate(100 + i, NOW));
            PayslipGenerator.getInstance().generatePayslip(new GenericPayslipLayout(), payslip,
                    dir.resolve("payslip_" + i + ".pdf"), dir.resolve("payslip_" + i + ".xml"),
                    dir.resolve("payslip_" + i + ".jpg"), dir.resolve("payslip_" + i + ".json"), null);
            ReceiptModel receipt = new ReceiptModel.Generator().generate(GenerationContext.generate(200 + i, NOW));
            ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(), receipt,
                    dir.resolve("receipt_" + i + ".pdf"), dir.resolve("receipt_" + i + ".xml"),
                    dir.resolve("receipt_" + i + ".jpg"), dir.resolve("receipt_" + i + ".json"), null);
        }
        assertEnforcedRulesPass(dir);
    }

    @Test
    public void directoryPassesTheEnforcedRules() throws Exception {
        String dir = System.getProperty("validate.dir");
        Assume.assumeTrue("Set -Dvalidate.dir=<directory> to validate a directory", dir != null);
        assertEnforcedRulesPass(Paths.get(dir));
    }

    private static void assertEnforcedRulesPass(Path dir) throws Exception {
        OutputValidator.Report report = OutputValidator.validate(dir);
        System.out.println(report.text());
        assertTrue("No documents in " + dir, report.documents() > 0);
        List<OutputValidator.Violation> enforced = report.enforcedViolations();
        assertTrue(enforced.size() + " violations of enforced rules:\n"
                + enforced.stream().map(String::valueOf).collect(Collectors.joining("\n")), enforced.isEmpty());
    }
}
