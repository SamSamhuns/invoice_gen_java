package com.ssdgen.generator.documents.element.textbox;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.util.Matrix;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.awt.geom.Point2D;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.logging.Logger;

public class RotatedTextBox extends ElementBox {

    private static final Logger LOGGER = Logger.getLogger(RotatedTextBox.class.getName());

    private final PDFont font;
    private final float fontSize;
    private final BoundingBox box;
    private final float rotAngle;
    private final String text;
    private EntityTag entityName;
    private final float textWidth;
    private final float textHeight;
    private final float pageWidth;
    private Color textColor;
    private Color backgroundColor;

    /*
     * (posX, posY) represent the top left corner of image
     */
    public RotatedTextBox(PDFont font, float fontSize, float posX, float posY, float pageWidth, String text)
            throws Exception {
        this(font, fontSize, posX, posY, 90f, pageWidth, text, Color.BLACK, null, EntityTag.undefined, true);
    }

    public RotatedTextBox(PDFont font, float fontSize, float posX, float posY, float pageWidth, String text,
            EntityTag entityName) throws Exception {
        this(font, fontSize, posX, posY, 90f, pageWidth, text, Color.BLACK, null, entityName, true);
    }

    public RotatedTextBox(PDFont font, float fontSize, float posX, float posY, float rotAngle, float pageWidth,
            String text) throws Exception {
        this(font, fontSize, posX, posY, rotAngle, pageWidth, text, Color.BLACK, null, EntityTag.undefined, true);
    }

    public RotatedTextBox(PDFont font, float fontSize, float posX, float posY, float rotAngle, float pageWidth,
            String text, EntityTag entityName) throws Exception {
        this(font, fontSize, posX, posY, rotAngle, pageWidth, text, Color.BLACK, null, entityName, true);
    }

    public RotatedTextBox(PDFont font, float fontSize, float posX, float posY, float rotAngle, float pageWidth,
            String text, EntityTag entityName, Boolean useANSIEncoding) throws Exception {
        this(font, fontSize, posX, posY, rotAngle, pageWidth, text, Color.BLACK, null, entityName, useANSIEncoding);
    }

    public RotatedTextBox(PDFont font, float fontSize, float posX, float posY, float rotAngle, float pageWidth,
            String text, Color textColor, Color backgroundColor) throws Exception {
        this(font, fontSize, posX, posY, rotAngle, pageWidth, text, textColor, backgroundColor, EntityTag.undefined,
                true);
    }

    public RotatedTextBox(PDFont font, float fontSize, float posX, float posY, float rotAngle, float pageWidth,
            String text, Color textColor, Color backgroundColor, EntityTag entityName) throws Exception {
        this(font, fontSize, posX, posY, rotAngle, pageWidth, text, textColor, backgroundColor, entityName, true);
    }

    public RotatedTextBox(PDFont font, float fontSize, float posX, float posY, float rotAngle, float pageWidth,
            String text, Color textColor, Color backgroundColor, EntityTag entityName, Boolean useANSIEncoding)
            throws Exception {
        this.font = font;
        this.fontSize = fontSize;
        this.rotAngle = rotAngle;
        this.pageWidth = pageWidth;
        if (text == null) {
            text = "";
        }
        this.text = useANSIEncoding ? VerifCharEncoding.shownText(text, font) : text;
        this.entityName = entityName;

        this.textWidth = font.getStringWidth(this.text) / 1000;
        this.textHeight = fontSize;
        this.box = new BoundingBox(posX, posY, fontSize * this.textWidth, this.textHeight);

        this.textColor = textColor;
        this.backgroundColor = backgroundColor;
    }

    public EntityTag getEntityName() {
        return entityName;
    }

    public void setEntityName(EntityTag entityName) {
        this.entityName = entityName;
    }

    @Override
    public BoundingBox getBBox() {
        return box;
    }

    @Override
    public void setWidth(float width) throws Exception {
        throw new Exception("Not allowed");
    }

    @Override
    public void setHeight(float height) throws Exception {
        throw new Exception("Not allowed");
    }

    public void setBackgroundColor(Color color) {
        this.backgroundColor = color;
    }

    public void setTextColor(Color color) {
        this.textColor = color;
    }

    @Override
    public void translate(float offsetX, float offsetY) {
        this.getBBox().translate(offsetX, offsetY);
    }

    public void build(PDPageContentStream stream, XMLStreamWriter writer) throws Exception {
        if (backgroundColor != null) {
            stream.setNonStrokingColor(backgroundColor);
            stream.addRect(box.getPosX(), box.getPosY() - box.getHeight(), box.getWidth(), box.getHeight());
            stream.fill();
        }

        float xPos = box.getPosX();
        float yPos = box.getPosY();

        Matrix matrix = Matrix.getRotateInstance(Math.toRadians(rotAngle), 0, 0);
        matrix.translate(0, -pageWidth);
        matrix.translate(yPos - textWidth / 2 - fontSize, pageWidth - xPos - textWidth / 2 - fontSize);

        stream.beginText();
        stream.setNonStrokingColor(textColor);
        stream.setFont(font, fontSize);
        stream.setTextMatrix(matrix);
        stream.showText(text);
        stream.endText();

        // Each word box is the page area of the rotated word (ANN-1)
        PDRectangle fontBox = font.getFontDescriptor().getFontBoundingBox();
        float underline = fontBox.getLowerLeftY() / 1000 * fontSize;
        float overline = fontBox.getUpperRightY() / 1000 * fontSize;
        Matcher word = SimpleTextBox.WORD.matcher(text);
        while (word.find()) {
            float start = width(text.substring(0, word.start()));
            float end = start + width(word.group());
            Point2D.Float[] corners = { matrix.transformPoint(start, underline), matrix.transformPoint(end, underline),
                    matrix.transformPoint(start, overline), matrix.transformPoint(end, overline) };
            float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            for (Point2D.Float corner : corners) {
                minX = Math.min(minX, corner.x);
                minY = Math.min(minY, corner.y);
                maxX = Math.max(maxX, corner.x);
                maxY = Math.max(maxY, corner.y);
            }
            writeXMLZone(writer, "ocrx_word", word.group(), new BoundingBox(minX, minY, maxX - minX, maxY - minY),
                    entityName.name());
        }
    }

    private float width(String s) throws IOException {
        return fontSize * font.getStringWidth(s) / 1000;
    }
}
