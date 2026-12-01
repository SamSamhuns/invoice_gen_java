package com.ssdgen.generator.job.handler;

import com.ssdgen.generator.documents.InvoiceGenerator;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.layout.InvoiceLayout;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/** Writes the files invoice_<layout>_<number> (.pdf, .xml, .jpg, .json). The layout changes with the number. */
@Dependent
public class InvoiceGenerationHandler extends GenerationJobHandler {

    private static final Logger LOGGER = Logger.getLogger(InvoiceGenerationHandler.class.getName());

    private static final Collection<String> SUPPORTED_LAYOUTS = Arrays.asList("Amazon", "BDMobilier", "Cdiscount",
            "Nature&Decouvertes");

    @Inject
    @Any
    Instance<InvoiceLayout> layouts;

    private List<InvoiceLayout> availableLayouts;

    public InvoiceGenerationHandler() {
        LOGGER.log(Level.INFO, "InvoiceGenerationHandler instanciated");
    }

    @Override
    protected String jobType() {
        return "invoice.generate";
    }

    @Override
    protected String documentType() {
        return "invoice";
    }

    @Override
    protected String documentsLabel() {
        return "invoices";
    }

    @Override
    protected void prepare() {
        // TODO Filter layouts according to param
        // currently filtering acc to SUPPORTED_LAYOUTS variable
        availableLayouts = layouts.stream().filter(l -> SUPPORTED_LAYOUTS.contains(l.name()))
                .collect(Collectors.toList());
        LOGGER.log(Level.INFO, "availableLayouts.size() = " + availableLayouts.size());
        if (availableLayouts.isEmpty()) {
            throw new IllegalStateException("Unable to find available layouts for this job");
        }
    }

    /** The file name has only the letters and digits of the layout name (WEB-5). The JSON keeps the full name. */
    @Override
    protected String stem(int number) {
        return "invoice_" + layoutFor(number).name().replaceAll("[^A-Za-z0-9]", "") + "_" + number;
    }

    @Override
    protected void generate(Path dir, String stem, int number) throws Exception {
        // TODO configure context according to config
        GenerationContext ctx = GenerationContext.generate();
        InvoiceModel model = new InvoiceModel.Generator().generate(ctx);
        InvoiceGenerator.getInstance().generateInvoice(layoutFor(number), model, dir.resolve(stem + ".pdf"),
                dir.resolve(stem + ".xml"), dir.resolve(stem + ".jpg"), dir.resolve(stem + ".json"), renderer());
    }

    private InvoiceLayout layoutFor(int number) {
        return availableLayouts.get(number % availableLayouts.size());
    }

}
