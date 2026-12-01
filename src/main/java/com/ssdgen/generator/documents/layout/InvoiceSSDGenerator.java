package com.ssdgen.generator.documents.layout;

import com.ssdgen.generator.documents.PageImage;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.layout.invoiceSSD.InvoiceSSDLayout;
import org.apache.pdfbox.pdmodel.PDDocument;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class InvoiceSSDGenerator {

    private static final String DATE_FORMAT = "MM/dd/yyyy HH:mm";
    private static final DateTimeFormatter HEADER_DATE = DateTimeFormatter.ofPattern(DATE_FORMAT, Locale.ROOT);

    private static class InvoiceGeneratorHolder {
        private final static InvoiceSSDGenerator instance = new InvoiceSSDGenerator();
    }

    public static InvoiceSSDGenerator getInstance() {
        return InvoiceGeneratorHolder.instance;
    }

    private InvoiceSSDGenerator() {
    }

    public void generateInvoice(InvoiceSSDLayout layout, InvoiceModel model, Path pdf, Path xml, Path img,
            Path xmlForEvaluation) throws Exception {

        GenerationContext ctx = model.getContext();
        // The files and the document close also when a step fails (STAB-6)
        try (Writer xmlFile = Files.newBufferedWriter(xml, StandardCharsets.UTF_8);
                Writer evalFile = Files.newBufferedWriter(xmlForEvaluation, StandardCharsets.UTF_8);
                PDDocument document = new PDDocument()) {
            XMLStreamWriter xmlout = startXml(xmlFile, ctx, img);
            XMLStreamWriter xmloutEval = startXml(evalFile, ctx, img);
            ctx.runLayout(() -> layout.builtSSD(model, document, xmlout, xmloutEval));
            document.save(pdf.toFile());
            PageImage.write(document, pdf, PageImage.Renderer.PDFBOX, img);

            endXml(xmlout);
            endXml(xmloutEval);
        }
    }

    // Writes the start of a GEDI XML file. XMLStreamWriter.close() does not close the file, thus the caller closes it.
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

    // Writes the end of a GEDI XML file
    private static void endXml(XMLStreamWriter xmlout) throws XMLStreamException {
        xmlout.writeEndElement();
        xmlout.writeEndElement();
        xmlout.writeEndDocument();
        xmlout.close();
    }

    public static void main(String[] args) throws Exception {
        Path generated = Paths.get("target/generated/" + args[0]);
        // The evaluation XML file goes to the xmlEval folder, with the name of the XML file
        Files.createDirectories(generated.resolve("xmlEval"));

        int start = Integer.parseInt(args[1]);
        int stop = Integer.parseInt(args[2]);
        for ( int i=start; i<stop; i++) {
            Path pdf = Paths.get("target/generated/" + args[0] + "/basic-"+ i + ".pdf");
            Path xml = Paths.get("target/generated/" + args[0] + "/basic-"+ i + ".xml");
            Path img = Paths.get("target/generated/" + args[0] + "/basic-"+ i + ".jpg");
            Path xmlEval = Paths.get("target/generated/" + args[0] + "/xmlEval/basic-"+ i + ".xml");

            GenerationContext ctx = GenerationContext.generate();
            InvoiceModel model = new InvoiceModel.Generator().generate(ctx);
            InvoiceSSDLayout layout = new InvoiceSSDLayout();
            InvoiceSSDGenerator.getInstance().generateInvoice(layout, model, pdf, xml, img, xmlEval);
            System.out.println("current: " + i);
        }
    }

}
