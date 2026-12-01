package com.ssdgen.generator.documents.demo;

import com.ssdgen.generator.documents.InvoiceGenerator;
import com.ssdgen.generator.documents.PageImage.Renderer;
import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.helper.HelperImage;
import com.ssdgen.generator.documents.data.model.InvoiceModel;
import com.ssdgen.generator.documents.element.image.ImageBox;
import com.ssdgen.generator.documents.layout.InvoiceLayout;

import com.ssdgen.generator.documents.data.model.InvoiceAnnotModel;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

import javax.xml.stream.XMLStreamWriter;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.Files;


@RunWith(JUnit4.class)
public class DemoImageBox implements InvoiceLayout {

    @Override
    public String name() {
        return "DemoImageBox";
    }

    @Override
    public void buildInvoice(InvoiceModel model, PDDocument document, XMLStreamWriter writer, InvoiceAnnotModel annot) throws Exception {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        writer.writeStartElement("DL_PAGE");
        writer.writeAttribute("gedi_type", "DL_PAGE");
        writer.writeAttribute("pageID", "1");
        writer.writeAttribute("width", "2480");
        writer.writeAttribute("height", "3508");

        PDPageContentStream stream = new PDPageContentStream(document, page);

        // The demo draws a barcode that the generator makes. The resource bundle has no barcode image.
        PDImageXObject pdBarcode = LosslessFactory.createFromImage(document,
                HelperImage.generateEAN13BarcodeImage("4006381333931"));
        new ImageBox(pdBarcode, 25, 750, pdBarcode.getWidth() / 2, pdBarcode.getHeight() / 2, "DMmZXznqN /-1 of 1 -// std-in-remote").build(stream,writer);

        stream.close();
        writer.writeEndElement();
    }

    @Test
    public void test() throws Exception {
        Path dir = Paths.get("target/demoimgbox");
        if ( !Files.exists(dir) ) {
                Files.createDirectories(dir);
        }

        Path pdf = Paths.get("target/demoimgbox/demoimgbox.pdf");
        Path xml = Paths.get("target/demoimgbox/demoimgbox.xml");
        Path img = Paths.get("target/demoimgbox/demoimgbox.jpg");
        Path json = Paths.get("target/demoimgbox/demoimgbox.json");

        GenerationContext ctx = GenerationContext.generate();
        InvoiceModel model = new InvoiceModel.Generator().generate(ctx);
        InvoiceGenerator.getInstance().generateInvoice(this, model, pdf, xml, img, json, Renderer.PDFBOX);
    }
}
