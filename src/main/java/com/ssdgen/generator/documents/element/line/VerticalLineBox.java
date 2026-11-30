package com.ssdgen.generator.documents.element.line;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;

import org.apache.pdfbox.pdmodel.PDPageContentStream;

import java.awt.Color;
import javax.xml.stream.XMLStreamWriter;

/**
 * A vertical line at x = targetX, from y = posY to y = targetY. The box keeps the point (posX, posY). The line keeps the
 * offset of its ends from that point, thus translate() moves the two ends. A container moves the box to its next free
 * slot. Thus for a line in a container, give posX = 0 and posY = 0: targetX is the x of the line in the container, and
 * the line goes up from the slot by targetY.
 */
public class VerticalLineBox extends ElementBox {

    // the offset of the line from the point of the box
    private final float dx;
    private final float dy;
    private final float lineWidth;
    private final BoundingBox box;
    private Color strokeColor;

    public VerticalLineBox(float posX, float posY, float targetX, float targetY) {
        this(posX, posY, targetX, targetY, 1f, Color.BLACK);
    }

    public VerticalLineBox(float posX, float posY, float targetX, float targetY, Color strokeColor) {
        this(posX, posY, targetX, targetY, 1f, strokeColor);
    }

    public VerticalLineBox(float posX, float posY, float targetX, float targetY, float lineWidth) {
        this(posX, posY, targetX, targetY, lineWidth, Color.BLACK);
    }

    public VerticalLineBox(float posX, float posY, float targetX, float targetY, float lineWidth, Color strokeColor) {
        this.lineWidth = lineWidth;
        this.dx = targetX - posX;
        this.dy = targetY - posY;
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
        float x = this.getBBox().getPosX() + dx;
        stream.setLineWidth(lineWidth);
        stream.moveTo(x, this.getBBox().getPosY());
        stream.lineTo(x, this.getBBox().getPosY() + dy);
        stream.closePath();
        stream.setStrokingColor(strokeColor);
        stream.stroke();
    }

}
