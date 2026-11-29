package com.ssdgen.generator.documents.data.helper;

import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;
import org.apache.pdfbox.pdmodel.graphics.blend.BlendMode;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.util.Matrix;

import uk.org.okapibarcode.backend.Ean;
import uk.org.okapibarcode.output.Java2DRenderer;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import java.io.IOException;
import java.util.Random;

public class HelperImage {

    public HelperImage() {
    }

    /**
     * Draws an EAN-13 barcode for 13 digits: 12 digits and the check digit. The image has 1 bit per pixel and is
     * 238 x 112 px, 2 px for each module. This is almost the size of the barcode4j image at 160 dpi that it replaces
     * (239 x 112 px). The digits are below the bars, and the first digit is at the left of the guard bars.
     */
    public static BufferedImage generateEAN13BarcodeImage(String barcodeText) {
        Ean ean = new Ean(Ean.Mode.EAN13);
        ean.setModuleWidth(2);
        ean.setBarHeight(90);
        ean.setGuardPatternExtraHeight(9);
        ean.setFontSize(18);
        ean.setQuietZoneHorizontal(24); // space for the first digit
        ean.setContent(barcodeText.substring(0, 12)); // Okapi accepts only the 12 digits and adds the check digit

        BufferedImage image = new BufferedImage(ean.getWidth(), ean.getHeight(), BufferedImage.TYPE_BYTE_BINARY);
        Graphics2D g2d = image.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON); // as barcode4j
        new Java2DRenderer(g2d, 1, uk.org.okapibarcode.graphics.Color.WHITE,
                uk.org.okapibarcode.graphics.Color.BLACK).render(ean);
        g2d.dispose();
        return image;
    }

    public static void drawLine(PDPageContentStream stream, float x1, float y1, float x2, float y2) throws Exception {
        drawLine(stream, x1, y1, x2, y2, Color.BLACK);
    }

    public static void drawLine(PDPageContentStream stream, float x1, float y1, float x2, float y2, Color strokeColor)
            throws Exception {
        stream.moveTo(x1, y1);
        stream.lineTo(x2, y2);
        stream.closePath();
        stream.setStrokingColor(strokeColor);
        stream.stroke();
    }

    public static void drawPolygon(PDPageContentStream stream, float[] x, float[] y) throws IOException {
        if (x.length != y.length) {
            throw new IllegalArgumentException("Error: some points are missing coordinate");
        }
        for (int i = 0; i < x.length; i++) {
            if (i == 0) {
                stream.moveTo(x[i], y[i]);
            } else {
                stream.lineTo(x[i], y[i]);
            }
        }
        stream.closePath();
        stream.stroke();
    }

    public static BufferedImage getRotatedImage(BufferedImage buffImage, double angle) {
        // Stackoverflow https://stackoverflow.com/a/66189875
        double radian = Math.toRadians(angle);
        double sin = Math.abs(Math.sin(radian));
        double cos = Math.abs(Math.cos(radian));

        int width = buffImage.getWidth();
        int height = buffImage.getHeight();

        int nWidth = (int) Math.floor((double) width * cos + (double) height * sin);
        int nHeight = (int) Math.floor((double) height * cos + (double) width * sin);

        BufferedImage rotatedImage = new BufferedImage(
                nWidth, nHeight, BufferedImage.TYPE_INT_ARGB);

        Graphics2D graphics = rotatedImage.createGraphics();

        graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        graphics.translate((nWidth - width) / 2, (nHeight - height) / 2);
        // rotation around the center point
        graphics.rotate(radian, width / 2, height / 2);
        graphics.drawImage(buffImage, 0, 0, null);
        graphics.dispose();

        return rotatedImage;
    }

    public static void addWatermarkImagePDF(final PDDocument doc, final PDPage page, final PDImageXObject imgPDF,
            final Random rnd) throws IOException {

        float oImgW = imgPDF.getWidth();
        float oImgH = imgPDF.getHeight();
        float pageW = page.getMediaBox().getWidth();
        float pageH = page.getMediaBox().getHeight();
        // rescale img dims to be 1/2.5 of page dim
        float nImgW = (1f / 2.5f) * pageW;
        float nimgH = (nImgW * oImgH) / oImgW;
        float xoff = (pageW - nImgW) / 2;
        float yoff = (pageH - nimgH) / 2;

        float minImgAlpha = 0.08f;
        float maxImgAlpha = 0.18f;
        double rotAngle = 0;
        addWatermarkImagePDF(doc, page, imgPDF, xoff, yoff, nImgW, nimgH, minImgAlpha, maxImgAlpha, rotAngle, rnd);
    }

    public static void addWatermarkImagePDF(
            final PDDocument doc, final PDPage page, final PDImageXObject imgPDF,
            final float xPos, final float yPos, final float imgW, final float imgH,
            final float minAlpha, final float maxAlpha, final double rotAngle, final Random rnd) throws IOException {
        try (PDPageContentStream stream = new PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND,
                true,
                true)) {
            stream.saveGraphicsState();
            final PDExtendedGraphicsState pdState = new PDExtendedGraphicsState();
            pdState.setBlendMode(BlendMode.MULTIPLY);
            float alpha = HelperCommon.rand_uniform(minAlpha, maxAlpha, rnd);
            pdState.setNonStrokingAlphaConstant(alpha);
            stream.setGraphicsStateParameters(pdState);

            // draw on document,check if rotation is required or not
            if (rotAngle != 0.0) {
                BufferedImage imgBuf = HelperImage.getRotatedImage(imgPDF.getImage(), rotAngle);
                PDImageXObject imgPDFRot = LosslessFactory.createFromImage(doc, imgBuf);
                stream.drawImage(imgPDFRot, xPos, yPos, imgW, imgH);
            } else {
                stream.drawImage(imgPDF, xPos, yPos, imgW, imgH);
            }
            stream.restoreGraphicsState();
            stream.close();
        }
    }

    public static void addWatermarkTextPDF(final PDDocument doc, final PDPage page, final PDFont font,
            final String text, final Random rnd) throws IOException {
        try (PDPageContentStream stream = new PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND,
                true,
                true)) {
            final float fontHeight = 90 + rnd.nextInt(20); // arbitrary for short text
            final float width = page.getMediaBox().getWidth();
            final float height = page.getMediaBox().getHeight();
            final float stringWidth = font.getStringWidth(text) / 1000 * fontHeight; /// mult by fontSize to get width
                                                                                     /// as well
            final float diagonalLength = (float) Math.sqrt(width * width + height * height);
            final float angle = (float) Math.atan2(height, width) + (float) rnd.nextInt(5) / 100;
            final float x = (diagonalLength - stringWidth) / 2; // "horizontal" position in rotated world
            final float y = -fontHeight / 4; // 4 is a trial-and-error thing, this lowers the text a bit
            stream.transform(Matrix.getRotateInstance(angle, 0, 0));
            stream.setFont(font, fontHeight);
            if (rnd.nextInt(10) < 3) {
                stream.setRenderingMode(RenderingMode.STROKE); // for "hollow" effect
            }
            final PDExtendedGraphicsState gs = new PDExtendedGraphicsState();

            float alpha = HelperCommon.rand_uniform(0.10f, 0.25f, rnd);
            gs.setNonStrokingAlphaConstant(alpha);
            gs.setStrokingAlphaConstant(alpha);
            gs.setBlendMode(BlendMode.MULTIPLY);
            gs.setLineWidth(3f);
            stream.setGraphicsStateParameters(gs);

            stream.setNonStrokingColor(Color.red);
            stream.setStrokingColor(Color.red);

            stream.beginText();
            stream.newLineAtOffset(x, y);
            stream.showText(text);
            stream.endText();
        }
    }
}
