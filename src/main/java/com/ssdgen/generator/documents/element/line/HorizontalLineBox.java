package com.ssdgen.generator.documents.element.line;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;

import org.apache.pdfbox.pdmodel.PDPageContentStream;

import java.awt.Color;
import javax.xml.stream.XMLStreamWriter;

/**
 * A horizontal line at y = posY, from x = posX to x = targetX. The line does not use targetY. The box keeps the start
 * of the line, and the line keeps the offset of its end, thus translate() moves the two ends. A container moves the
 * box to its next free slot. Thus for a line in a container, give posX = 0: targetX is the length of the line.
 */
public class HorizontalLineBox extends ElementBox {

    // the offset of the end of the line from its start
    private final float dx;
    private final float lineWidth;
    private final BoundingBox box;
    private Color strokeColor;

    public HorizontalLineBox(float posX, float posY, float targetX, float targetY) {
        this(posX, posY, targetX, targetY, 1f, Color.BLACK);
    }

    public HorizontalLineBox(float posX, float posY, float targetX, float targetY, Color strokeColor) {
        this(posX, posY, targetX, targetY, 1f, strokeColor);
    }

    public HorizontalLineBox(float posX, float posY, float targetX, float targetY, float lineWidth) {
        this(posX, posY, targetX, targetY, lineWidth, Color.BLACK);
    }

    public HorizontalLineBox(float posX, float posY, float targetX, float targetY, float lineWidth, Color strokeColor) {
        this.lineWidth = lineWidth;
        this.dx = targetX - posX;
        this.strokeColor = strokeColor;
        this.box = new BoundingBox(posX, posY, 0, 0);
    }

    public void setStrokeColor(Color strokeColor) {
        this.strokeColor = strokeColor;
    }

    @Override
    public BoundingBox getBBox() {
        return box;
    }

    @Override
    public void translate(float offsetX, float offsetY) {
        this.getBBox().translate(offsetX, offsetY);
    }

    @Override
    public void setWidth(float width) throws Exception {
        this.getBBox().setWidth(width);
    }

    @Override
    public void setHeight(float height) throws Exception {
        this.getBBox().setHeight(height);
    }

    @Override
    public void build(PDPageContentStream stream, XMLStreamWriter writer) throws Exception {
        stream.setLineWidth(lineWidth);
        stream.moveTo(this.getBBox().getPosX(), this.getBBox().getPosY());
        stream.lineTo(this.getBBox().getPosX() + dx, this.getBBox().getPosY());
        stream.closePath();
        stream.setStrokingColor(strokeColor);
        stream.stroke();
    }

}
