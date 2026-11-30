package com.ssdgen.generator.documents.element.table;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.VAlign;
import org.apache.pdfbox.pdmodel.PDPageContentStream;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public class TableRowBox extends ElementBox {

    private static final Logger LOGGER = Logger.getLogger(TableRowBox.class.getName());

    private final List<ElementBox> elements;
    private final float[] config;
    private final BoundingBox box;
    private final VAlign valign;
    private float borderThickness;
    private Color borderColor;
    private Color backgroundColor;

    public TableRowBox(float[] config, float posX, float posY) {
        this(config, posX, posY, VAlign.TOP);
    }

    public TableRowBox(float[] config, float posX, float posY, VAlign valign) {
        this.config = config.clone(); // setWidth changes the columns of this row only
        this.elements = new ArrayList<>();
        float width = 0;
        for (float row : config) {
            width += row;
        }
        box = new BoundingBox(posX, posY, width, 0);
        this.valign = valign;
    }

    public void addElement(ElementBox element) throws Exception {
        addElement(element, false);
    }

    public void addElement(ElementBox element, Boolean center_align) throws Exception {
        if (elements.size() == config.length) {
            throw new Exception("Row is full, no more element allowed");
        }
        elements.add(element);
        element.setWidth(config[elements.size() - 1]);

        // TODO : Add Center Right & Left Horizontal alignment

        if (!(element.getBBox().getPosY() == 0 && element.getBBox().getPosX() != 0)) { // Translate only if x is not 0
                                                                                       // and y is 0 which is in case of
                                                                                       // image center alignment
            element.getBBox().setPosX(0);
            element.getBBox().setPosY(0);
        }

        element.translate(box.getPosX() + this.getColumnOffsetX(elements.size() - 1), box.getPosY());

        if (center_align && elements.size() > 1) {
            element.translate(element.getBBox().getWidth() / 3, box.getPosY());
        }
        if (element.getBBox().getHeight() > box.getHeight()) {
            this.getBBox().setHeight(element.getBBox().getHeight());
        }

        this.realignElements();
    }

    private void realignElements() {
        int cpt = 0;
        for (ElementBox element : elements) {
            float posY = box.getPosY();
            switch (valign) {
                case BOTTOM:
                    posY = box.getPosY() - box.getHeight() + element.getBBox().getHeight();
                    break;
                case CENTER:
                    posY = box.getPosY() - box.getHeight() + (element.getBBox().getHeight() / 2);
                    break;
            }
            float transY = posY - element.getBBox().getPosY();
            element.translate(0, transY);
            cpt++;
        }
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
     * Sets the width of the row. The last column gets the difference, and its element wraps to the new column width.
     * Thus a row that is too wide does not stop the document (STAB-5).
     */
    @Override
    public void setWidth(float width) throws Exception {
        int last = config.length - 1;
        config[last] += width - box.getWidth();
        ElementBox element = elements.get(last);
        element.setWidth(config[last]);
        box.setWidth(width);
        if (element.getBBox().getHeight() > box.getHeight()) {
            box.setHeight(element.getBBox().getHeight());
        }
        realignElements();
    }

    @Override
    public void setHeight(float height) throws Exception {
        throw new Exception("Not allowed");
    }

    @Override
    public void translate(float offsetX, float offsetY) {
        for (ElementBox element : elements) {
            element.translate(offsetX, offsetY);
        }
        this.getBBox().translate(offsetX, offsetY);

    }

    public void build(PDPageContentStream stream, XMLStreamWriter writer) throws Exception {
        if (borderColor != null) {
            stream.setLineWidth(borderThickness);
            stream.setStrokingColor(borderColor);
            // The border is 1 pt outside the border width. The build does not change the border width, thus each
            // build draws the same border.
            float outside = borderThickness + 1f;
            stream.addRect(box.getPosX() - outside, box.getPosY() - box.getHeight() - outside,
                    box.getWidth() + outside * 2, box.getHeight() + outside * 2);
            stream.stroke();
        }
        if (backgroundColor != null) {
            stream.setNonStrokingColor(backgroundColor);
            stream.addRect(box.getPosX(), box.getPosY() - box.getHeight(), box.getWidth(), box.getHeight());
            stream.fill();
        }

        for (ElementBox element : this.elements) {
            // if(element.getBBox().getHeight() < this.getBBox().getHeight()) {
            // element.translate(0, this.getBBox().getHeight() -
            // element.getBBox().getHeight());
            // }
            element.build(stream, writer);
        }
    }

    /**
     * The widths of the columns. The widths are proportional to the weights, and each column is at least as wide as
     * its minimum width. A column that is narrower than its minimum gets its minimum, and the other columns share the
     * width that is left, in proportion to their weights. The sum of the widths is the width of the table.
     */
    public static float[] columnWidths(float[] weights, float[] minWidths, float width) {
        float[] widths = new float[weights.length];
        boolean[] atMinimum = new boolean[weights.length];
        boolean changed = true;
        while (changed) {
            float freeWidth = width;
            float freeWeight = 0;
            for (int i = 0; i < weights.length; i++) {
                if (atMinimum[i]) {
                    freeWidth -= minWidths[i];
                } else {
                    freeWeight += weights[i];
                }
            }
            changed = false;
            for (int i = 0; i < weights.length; i++) {
                widths[i] = atMinimum[i] ? minWidths[i] : weights[i] * freeWidth / freeWeight;
                if (!atMinimum[i] && widths[i] < minWidths[i]) {
                    atMinimum[i] = true;
                    changed = true;
                }
            }
        }
        return widths;
    }

    private float getColumnOffsetX(int numCol) {
        // TODO maybe the offset X could be store in a float[] like config...
        float posX = 0;
        for (int i = 0; i < numCol; i++) {
            posX += config[i];
        }
        return posX;
    }

}
