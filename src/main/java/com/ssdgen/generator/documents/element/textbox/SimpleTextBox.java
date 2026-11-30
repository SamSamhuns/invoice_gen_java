package com.ssdgen.generator.documents.element.textbox;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.Padding;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.HAlign;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SimpleTextBox extends ElementBox {

    private static final Logger LOGGER = Logger.getLogger(SimpleTextBox.class.getName());

    /** A word is a sequence of characters that are not white space. Two spaces give no empty word (ANN-9). */
    static final Pattern WORD = Pattern.compile("\\S+");

    private Color textColor;
    private Color backgroundColor;
    private final PDFont font;
    private final float fontSize;
    private final BoundingBox box;
    private Padding padding;
    private final float lineHeight;
    private final float underline;
    private final float overline;
    private final String text;
    private List<String> textLines;
    private String entityName;
    private HAlign halign;

    /*
     * (posX, posY) represent the top left corner of image
     */
    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text) throws Exception {
        this(font, fontSize, posX, posY, text, Color.BLACK, null, HAlign.LEFT, "undefined", true);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, String entityName)
            throws Exception {
        this(font, fontSize, posX, posY, text, Color.BLACK, null, HAlign.LEFT, entityName, true);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, HAlign halign)
            throws Exception {
        this(font, fontSize, posX, posY, text, Color.BLACK, null, halign, "undefined", true);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, String entityName,
            Boolean useANSIEncoding) throws Exception {
        this(font, fontSize, posX, posY, text, Color.BLACK, null, HAlign.LEFT, entityName, useANSIEncoding);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, HAlign halign,
            String entityName) throws Exception {
        this(font, fontSize, posX, posY, text, Color.BLACK, null, halign, entityName, true);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, Color textColor,
            Color backgroundColor) throws Exception {
        this(font, fontSize, posX, posY, text, textColor, backgroundColor, HAlign.LEFT, "undefined", true);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, Color textColor,
            Color backgroundColor, String entityName) throws Exception {
        this(font, fontSize, posX, posY, text, textColor, backgroundColor, HAlign.LEFT, entityName, true);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, Color textColor,
            Color backgroundColor, HAlign halign) throws Exception {
        this(font, fontSize, posX, posY, text, textColor, backgroundColor, halign, "undefined", true);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, Color textColor,
            Color backgroundColor, HAlign halign, String entityName) throws Exception {
        this(font, fontSize, posX, posY, text, textColor, backgroundColor, halign, entityName, true);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, Color textColor,
            Color backgroundColor, HAlign halign, String entityName, Boolean useANSIEncoding) throws Exception {
        this.padding = new Padding();
        this.font = font;
        this.fontSize = fontSize;
        if (text == null) {
            text = "";
        }
        this.text = useANSIEncoding ? VerifCharEncoding.shownText(text, font) : text;
        // this.text = text.replace("\n", "").replace("\r", "");
        this.entityName = entityName;
        this.textLines = new ArrayList<>();
        this.textLines.add(this.text);
        this.underline = font.getFontDescriptor().getFontBoundingBox().getLowerLeftY() / 1000 * fontSize;
        this.overline = font.getFontDescriptor().getFontBoundingBox().getUpperRightY() / 1000 * fontSize;
        this.lineHeight = overline - underline;
        this.box = new BoundingBox(posX, posY, width(this.text), lineHeight);
        this.textColor = textColor;
        this.backgroundColor = backgroundColor;
        this.halign = halign;
    }

    public String getEntityName() {
        return entityName;
    }

    public void setEntityName(String entityName) {
        this.entityName = entityName;
    }

    @Override
    public BoundingBox getBBox() {
        return box;
    }

    /**
     * The width of a text in this font and size. PDFBox draws the glyphs one after the other, with the widths that
     * this method adds. Thus the wrap, the alignment and the word boxes all use this method (IMP-5).
     */
    private float width(String s) throws IOException {
        return fontSize * font.getStringWidth(s) / 1000;
    }

    /** Sets the width of the box, padding included. The text wraps to the width that is left for it. */
    @Override
    public void setWidth(float width) throws IOException {
        this.textLines = wrap(width - padding.getHorizontalPadding());
        this.box.setHeight((this.textLines.size() * lineHeight) + padding.getVerticalPadding());
        this.box.setWidth(width);
    }

    /**
     * Breaks the text into lines that are not wider than maxWidth. A line breaks at white space. Only a word that is
     * wider than maxWidth breaks between two characters. Each line is a part of the text, thus a line keeps the spaces
     * between its words.
     */
    private List<String> wrap(float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        if (fits(text, maxWidth)) {
            lines.add(text);
            return lines;
        }
        Matcher word = WORD.matcher(text);
        int start = -1; // the start of the current line
        int end = -1; // the end of the last word of the current line
        while (word.find()) {
            if (start >= 0 && fits(text.substring(start, word.end()), maxWidth)) {
                end = word.end();
                continue;
            }
            if (start >= 0) {
                lines.add(text.substring(start, end));
            }
            start = word.start();
            for (int cut = fittingEnd(start, word.end(), maxWidth); cut < word.end();
                    cut = fittingEnd(start, word.end(), maxWidth)) {
                lines.add(text.substring(start, cut));
                start = cut;
            }
            end = word.end();
        }
        if (start >= 0) {
            lines.add(text.substring(start, end));
        }
        return lines;
    }

    /** The end of the longest part of the text from start to at most end that fits: at least one character. */
    private int fittingEnd(int start, int end, float maxWidth) throws IOException {
        int cut = start + Character.charCount(text.codePointAt(start));
        while (cut < end) {
            int next = cut + Character.charCount(text.codePointAt(cut));
            if (!fits(text.substring(start, next), maxWidth)) {
                break;
            }
            cut = next;
        }
        return cut;
    }

    private boolean fits(String s, float maxWidth) throws IOException {
        return width(s) <= maxWidth + FIT_TOLERANCE;
    }

    @Override
    public void setHeight(float height) throws Exception {
        throw new Exception("Not allowed");
    }

    /** Sets the space around the text. The text keeps its width and its lines, and the box gets bigger (PAY-1). */
    public void setPadding(float left, float top, float right, float bottom) {
        float contentWidth = box.getWidth() - padding.getHorizontalPadding();
        this.padding = new Padding(left, top, right, bottom);
        this.box.setWidth(contentWidth + padding.getHorizontalPadding());
        this.box.setHeight((this.textLines.size() * lineHeight) + padding.getVerticalPadding());
    }

    public void setBackgroundColor(Color color) {
        this.backgroundColor = color;
    }

    public void setTextColor(Color color) {
        this.textColor = color;
    }

    public void setHalign(HAlign halign) {
        this.halign = halign;
    }

    @Override
    public void translate(float offsetX, float offsetY) {
        this.getBBox().translate(offsetX, offsetY);
    }

    /** The distance from the left side of the box to the start of the line. */
    private float lineOffsetX(String line) throws IOException {
        return switch (halign) {
            case LEFT -> padding.getLeft();
            case RIGHT -> box.getWidth() - width(line) - padding.getRight();
            case CENTER -> padding.getLeft() + ((box.getWidth() - width(line) - padding.getHorizontalPadding()) / 2);
        };
    }

    public void build(PDPageContentStream stream, XMLStreamWriter writer) throws Exception {
        if (backgroundColor != null) {
            stream.setNonStrokingColor(backgroundColor);
            stream.addRect(box.getPosX(), box.getPosY() - box.getHeight(), box.getWidth(), box.getHeight());
            stream.fill();
        }
        if (text.isEmpty()) {
            // A subset font that draws no glyph cannot be saved ("The font has no glyphs", STAB-8)
            return;
        }

        stream.beginText();
        stream.setNonStrokingColor(textColor);
        stream.setFont(font, fontSize);
        stream.newLineAtOffset(box.getPosX(), box.getPosY() - underline - padding.getTop());
        for (String line : this.textLines) {
            float lineOffsetX = lineOffsetX(line);
            stream.newLineAtOffset(lineOffsetX, 0 - lineHeight);
            stream.showText(line);
            stream.newLineAtOffset(0 - lineOffsetX, 0);
        }
        stream.endText();

        // Each word box starts at the measured width of the line text before the word (ANN-1)
        float offsetY = 0 - padding.getTop() - lineHeight;
        for (String line : this.textLines) {
            float lineX = box.getPosX() + lineOffsetX(line);
            Matcher word = WORD.matcher(line);
            while (word.find()) {
                BoundingBox wordBox = new BoundingBox(lineX + width(line.substring(0, word.start())),
                        box.getPosY() + offsetY, width(word.group()), lineHeight);
                writeXMLZone(writer, "ocrx_word", word.group(), wordBox, entityName);
            }
            offsetY = offsetY - lineHeight;
        }
    }

}
