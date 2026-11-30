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
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.awt.image.BufferedImage;
import java.io.IOException;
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
        ReceiptAnnotModel annot = new ReceiptAnnotModel();
        // The files and the document close also when a step fails (STAB-6). Without xmlForEvaluation, there is no
        // evaluation file.
        try (Writer xmlFile = Files.newBufferedWriter(xml, StandardCharsets.UTF_8);
                Writer evalFile = xmlForEvaluation == null ? null
                        : Files.newBufferedWriter(xmlForEvaluation, StandardCharsets.UTF_8);
                PDDocument document = new PDDocument()) {
            XMLStreamWriter xmlout = startXml(xmlFile, ctx, img);
            XMLStreamWriter xmloutEval = evalFile == null ? null : startXml(evalFile, ctx, img);
            // The layout sets the crop box of the page before the save. The PDF and the image show the crop box only.
            ctx.runLayout(() -> layout.builtReceipt(model, document, xmlout, xmloutEval, annot));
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

            endXml(xmlout);
            if (xmloutEval != null) {
                endXml(xmloutEval);
            }
        }
    }

    /** Writes the start of a GEDI file and returns the writer for the zones. */
    private static XMLStreamWriter startXml(Writer file, GenerationContext ctx, Path img) throws XMLStreamException {
        XMLStreamWriter xmlout = XMLOutputFactory.newInstance().createXMLStreamWriter(file);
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
        return xmlout;
    }

    /** Ends the elements that startXml started, and writes the end of the file. */
    private static void endXml(XMLStreamWriter xmlout) throws XMLStreamException {
        xmlout.writeEndElement();
        xmlout.writeEndElement();
        xmlout.writeEndDocument();
        xmlout.close();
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
