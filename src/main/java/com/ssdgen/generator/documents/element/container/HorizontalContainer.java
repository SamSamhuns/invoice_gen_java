package com.ssdgen.generator.documents.element.container;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import org.apache.pdfbox.pdmodel.PDPageContentStream;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public class HorizontalContainer extends ElementBox {

    private static final Logger LOGGER = Logger.getLogger(HorizontalContainer.class.getName());

    private final List<ElementBox> elements;
    private final BoundingBox box;
    private float borderThickness;
    private Color borderColor;
    private Color backgroundColor;

    public HorizontalContainer(float posX, float posY) {
        this(posX, posY, 1, null, null);
    }

    public HorizontalContainer(float posX, float posY, float borderThickness, Color borderColor,
            Color backgroundColor) {
        this.elements = new ArrayList<>();
        this.box = new BoundingBox(posX, posY, 0, 0);
        this.borderThickness = borderThickness;
        this.borderColor = borderColor;
        this.backgroundColor = backgroundColor;
    }

    public void addElement(ElementBox element) throws Exception {
        this.elements.add(element);
        element.getBBox().setPosX(0);
        element.getBBox().setPosY(0);
        element.translate(box.getPosX() + this.box.getWidth(), box.getPosY());
        if (element.getBBox().getHeight() > box.getHeight()) {
            this.box.setHeight(element.getBBox().getHeight());
        }
        this.box.setWidth(this.box.getWidth() + element.getBBox().getWidth());
    }

    public void setBorderThickness(float thick) {
        this.borderThickness = thick;
    }

    public void setBorderColor(Color color) {
        this.borderColor = color;
    }

    public void setBackgroundColor(Color color) {
        this.backgroundColor = color;
    }

    @Override
    public BoundingBox getBBox() {
        return box;
    }

    /**
     * Sets the width. If the elements are wider, the elements that do not fit go on the next line, and an element
     * that is wider than the width wraps its text. Thus no text goes out of the container (VAL-10, RCPT-4).
     */
    @Override
    public void setWidth(float width) throws Exception {
        ElementBox last = elements.getLast();
        if (last.getBBox().getPosX() + last.getBBox().getWidth() - box.getPosX() > width + FIT_TOLERANCE) {
            float x = 0;
            float lineTop = 0;
            float lineHeight = 0;
            for (ElementBox element : elements) {
                if (element.getBBox().getWidth() > width + FIT_TOLERANCE) {
                    element.setWidth(width);
                }
                if (x > 0 && x + element.getBBox().getWidth() > width + FIT_TOLERANCE) {
                    x = 0;
                    lineTop += lineHeight;
                    lineHeight = 0;
                }
                element.translate(box.getPosX() + x - element.getBBox().getPosX(),
                        box.getPosY() - lineTop - element.getBBox().getPosY());
                x += element.getBBox().getWidth();
                lineHeight = Math.max(lineHeight, element.getBBox().getHeight());
            }
            this.box.setHeight(lineTop + lineHeight);
        }
        this.box.setWidth(width);
    }

    @Override
    public void setHeight(float height) throws Exception {
        this.box.setHeight(height);
        // throw new Exception("Not allowed");
    }

    @Override
    public void translate(float offsetX, float offsetY) {
        box.translate(offsetX, offsetY);
        for (ElementBox element : elements) {
            element.translate(offsetX, offsetY);
        }
    }

    @Override
    public void build(PDPageContentStream stream, XMLStreamWriter writer) throws Exception {
        if (borderColor != null) {
            stream.setLineWidth(borderThickness);
            stream.setStrokingColor(borderColor);
            stream.addRect(box.getPosX() - borderThickness, box.getPosY() - box.getHeight() - borderThickness,
                    box.getWidth() + borderThickness * 2, box.getHeight() + borderThickness * 2);
            stream.stroke();
        }
        if (backgroundColor != null) {
            stream.setNonStrokingColor(backgroundColor);
            stream.addRect(box.getPosX(), box.getPosY() - box.getHeight(), box.getWidth(), box.getHeight());
            stream.fill();
        }

        for (ElementBox element : elements) {
            element.build(stream, writer);
        }
    }
}
