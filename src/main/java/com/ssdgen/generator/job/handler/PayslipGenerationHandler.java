package com.ssdgen.generator.job.handler;

import com.ssdgen.generator.documents.PayslipGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.model.PayslipModel;
import com.ssdgen.generator.documents.layout.payslip.GenericPayslipLayout;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Writes the files payslip_<number> (.pdf, .xml, .jpg, .json). */
@Dependent
public class PayslipGenerationHandler extends GenerationJobHandler {

    private static final Logger LOGGER = Logger.getLogger(PayslipGenerationHandler.class.getName());

    @Inject
    @Any
    Instance<GenericPayslipLayout> layouts;

    public PayslipGenerationHandler() {
        LOGGER.log(Level.INFO, "PayslipGenerationHandler instanciated");
    }

    @Override
    protected String jobType() {
        return "payslip.generate";
    }

    @Override
    protected String documentType() {
        return "payslip";
    }

    @Override
    protected String documentsLabel() {
        return "payslips";
    }

    @Override
    protected void prepare() {
        // TODO Filter layouts according to param
        long available = layouts.stream().count();
        LOGGER.log(Level.INFO, "availableLayouts.size() = " + available);
        if (available == 0) {
            throw new IllegalStateException("Unable to find available layouts for this job");
        }
    }

    @Override
    protected String stem(int number) {
        return "payslip_" + number;
    }

    @Override
    protected void generate(Path dir, String stem, int number) throws Exception {
        // TODO configure context according to config
        GenerationContext ctx = GenerationContext.generate();
        PayslipModel model = new PayslipModel.Generator().generate(ctx);
        PayslipGenerator.getInstance().generatePayslip(new GenericPayslipLayout(), model, dir.resolve(stem + ".pdf"),
                dir.resolve(stem + ".xml"), dir.resolve(stem + ".jpg"), dir.resolve(stem + ".json"), null, renderer());
    }

}
