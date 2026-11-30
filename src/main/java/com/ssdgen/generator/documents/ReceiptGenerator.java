package com.ssdgen.generator.documents;

import com.google.gson.GsonBuilder;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.model.ReceiptAnnotModel;
import com.ssdgen.generator.documents.data.model.ReceiptModel;
import com.ssdgen.generator.documents.layout.ReceiptLayout;
import com.ssdgen.generator.documents.layout.receipt.GenericReceiptLayout;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.tools.imageio.ImageIOUtil;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamWriter;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ReceiptGenerator {
    private static final String DATE_FORMAT = "MM/dd/yyyy HH:mm";
    private static final DateTimeFormatter HEADER_DATE = DateTimeFormatter.ofPattern(DATE_FORMAT, Locale.ROOT);

    private static class PayslipGeneratorHolder {
        private final static ReceiptGenerator instance = new ReceiptGenerator();
    }

    public static ReceiptGenerator getInstance() {
        return PayslipGeneratorHolder.instance;
    }

    private ReceiptGenerator() {
    }

    public void generateReceipt(ReceiptLayout layout, ReceiptModel model, Path pdf, Path xml, Path img, Path json,
            Path xmlForEvaluation) throws Exception {

        GenerationContext ctx = model.getContext();
        Boolean modeEval = true;
        if (xmlForEvaluation == null)
            modeEval = false;
        OutputStream xmlos = Files.newOutputStream(xml);
        XMLStreamWriter xmlout = XMLOutputFactory.newInstance()
                .createXMLStreamWriter(new OutputStreamWriter(xmlos, StandardCharsets.UTF_8));
        xmlout.writeStartDocument();
        xmlout.writeStartElement("", "GEDI", "http://lamp.cfar.umd.edu/media/projects/GEDI/");
        xmlout.writeAttribute("GEDI_version", "2.4");
        xmlout.writeAttribute("GEDI_date", "07/29/2013");
        xmlout.writeStartElement("USER");
        xmlout.writeAttribute("name", "ssdgenGenerator");
        xmlout.writeAttribute("date", HEADER_DATE.format(ctx.getNow()));
        xmlout.writeAttribute("dateFormat", DATE_FORMAT);
        xmlout.writeEndElement();
        xmlout.writeStartElement("DL_DOCUMENT");
        xmlout.writeAttribute("src", img.getFileName().toString());
        xmlout.writeAttribute("NrOfPages", "1");
        xmlout.writeAttribute("docTag", "xml");

        ///
        OutputStream xmlosEval;
        XMLStreamWriter xmloutEval = null;
        if (modeEval) {
            xmlosEval = Files.newOutputStream(xmlForEvaluation);
            xmloutEval = XMLOutputFactory.newInstance()
                    .createXMLStreamWriter(new OutputStreamWriter(xmlosEval, StandardCharsets.UTF_8));
            xmloutEval.writeStartDocument();
            xmloutEval.writeStartElement("", "GEDI", "http://lamp.cfar.umd.edu/media/projects/GEDI/");
            xmloutEval.writeAttribute("GEDI_version", "2.4");
            xmloutEval.writeAttribute("GEDI_date", "07/29/2013");
            xmloutEval.writeStartElement("USER");
            xmloutEval.writeAttribute("name", "ssdgenGenerator");
            xmloutEval.writeAttribute("date", HEADER_DATE.format(ctx.getNow()));
            xmloutEval.writeAttribute("dateFormat", DATE_FORMAT);
            xmloutEval.writeEndElement();
            xmloutEval.writeStartElement("DL_DOCUMENT");
            xmloutEval.writeAttribute("src", img.getFileName().toString());
            xmloutEval.writeAttribute("NrOfPages", "1");
            xmloutEval.writeAttribute("docTag", "xml");
        }

        // The layout sets the crop box of the page before the save. The PDF and the image show the crop box only.
        PDDocument document = new PDDocument();
        XMLStreamWriter evalWriter = xmloutEval;
        ReceiptAnnotModel annot = new ReceiptAnnotModel();
        ctx.runLayout(() -> layout.builtReceipt(model, document, xmlout, evalWriter, annot));
        document.save(pdf.toFile());

        // Export the annotation to the JSON file
        try (Writer jsonWriter = Files.newBufferedWriter(json, StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(annot, jsonWriter);
        }

        // Export as img
        PDFRenderer pdfRenderer = new PDFRenderer(document);
        BufferedImage bim = pdfRenderer.renderImageWithDPI(0, 300, ImageType.RGB);
        if (!ImageIOUtil.writeImage(bim, img.toString(), 300)) {
            throw new IOException("The image " + img + " was not written");
        }
        document.close();

        xmlout.writeEndElement();
        xmlout.writeEndElement();
        xmlout.writeEndDocument();
        xmlout.close();

        //////
        if (modeEval) {
            xmloutEval.writeEndElement();
            xmloutEval.writeEndElement();
            xmloutEval.writeEndDocument();
            xmloutEval.close();
        }
    }

    public static void main(String[] args) throws Exception {

        Path generated = Paths.get("target/generated/" + args[0]);
        if (!Files.exists(generated)) {
            Files.createDirectories(generated);
        }

        int start = Integer.parseInt(args[1]);
        int stop = Integer.parseInt(args[2]);
        for (int i = start; i < stop; i++) {
            // String ts = "" + System.currentTimeMillis();

            Path pdf = Paths.get("target/generated/" + args[0] + "/basic-" + i + ".pdf");
            Path xml = Paths.get("target/generated/" + args[0] + "/basic-" + i + ".xml");
            Path xmlForEval = Paths.get("target/generated/" + args[0] + "/basic-2" + i + ".xml");
            Path img = Paths.get("target/generated/" + args[0] + "/basic-" + i + ".jpg");
            Path json = Paths.get("target/generated/" + args[0] + "/basic-" + i + ".json");
            GenerationContext ctx = GenerationContext.generate();
            ReceiptModel model = new ReceiptModel.Generator().generate(ctx);
            ReceiptGenerator.getInstance().generateReceipt(new GenericReceiptLayout(), model, pdf, xml, img, json,
                    xmlForEval);
            System.out.println("current: " + i);
        }
    }
}
