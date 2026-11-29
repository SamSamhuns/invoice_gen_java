package com.ssdgen.generator.job.handler;

import com.ssdgen.generator.documents.ReceiptGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.model.ReceiptModel;
import com.ssdgen.generator.documents.layout.receipt.GenericReceiptLayout;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Writes the files receipt_<number> (.pdf, .xml). The generator does not write the .jpg file yet (RCPT-2). */
@Dependent
public class ReceiptGenerationHandler extends GenerationJobHandler {

    private static final Logger LOGGER = Logger.getLogger(ReceiptGenerationHandler.class.getName());

    @Inject
    @Any
    Instance<GenericReceiptLayout> layouts;

    public ReceiptGenerationHandler() {
        LOGGER.log(Level.INFO, "ReceiptGenerationHandler instanciated");
    }

    @Override
    protected String jobType() {
        return "receipt.generate";
    }

    @Override
    protected String documentType() {
        return "receipt";
    }

    @Override
    protected String documentsLabel() {
        return "receipts";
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
        return "receipt_" + number;
    }

    @Override
    protected void generate(Path dir, String stem, int number) throws Exception {
        // TODO configure context according to config
        GenerationContext ctx = GenerationContext.generate();
        ReceiptModel model = new ReceiptModel.Generator().generate(ctx);
        ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(), model, dir.resolve(stem + ".pdf"),
                dir.resolve(stem + ".xml"), dir.resolve(stem + ".jpg"), null);
    }

}
