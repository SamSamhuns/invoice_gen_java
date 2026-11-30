package com.ssdgen.generator.documents.element.textbox;

import com.ssdgen.generator.documents.element.BoundingBox;
import com.ssdgen.generator.documents.element.Padding;
import com.ssdgen.generator.documents.common.VerifCharEncoding;
import com.ssdgen.generator.documents.element.ElementBox;
import com.ssdgen.generator.documents.element.EntityTag;
import com.ssdgen.generator.documents.element.HAlign;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;

import javax.xml.stream.XMLStreamWriter;
import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SimpleTextBox extends ElementBox {

    private static final Logger LOGGER = Logger.getLogger(SimpleTextBox.class.getName());

    /** A word is a sequence of characters that are not white space. Two spaces give no empty word (ANN-9). */
    static final Pattern WORD = Pattern.compile("\\S+");

    /**
     * A part of the text and the tag of its words (ANN-3). A box that shows a label and a value in one text, for
     * example "Invoice No: 123", gives them as two parts. The parts do not change the drawn text.
     */
    public record Part(String text, EntityTag tag) {

        /** A part that is not a value, for example a label. Its words are undefined. */
        public Part(String text) {
            this(text, EntityTag.undefined);
        }

        /**
         * An amount and the currency text after it, for example "12.50" and " AED". The currency code is a value of
         * its own (CUR). The currency text can be empty.
         */
        public static List<Part> withCurrency(String amount, EntityTag tag, String currency) {
            return List.of(new Part(amount, tag), new Part(currency, EntityTag.CUR));
        }
    }

    /** A line of the text, from the index start to the index end. */
    private record Line(int start, int end) {
    }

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
    // the parts of the text, with the text that the page shows
    private final List<Part> parts;
    private List<Line> lines;
    private HAlign halign;

    /*
     * (posX, posY) represent the top left corner of image
     */
    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text) throws Exception {
        this(font, fontSize, posX, posY, text, Color.BLACK, null, HAlign.LEFT, EntityTag.undefined);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, EntityTag tag)
            throws Exception {
        this(font, fontSize, posX, posY, text, Color.BLACK, null, HAlign.LEFT, tag);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, HAlign halign)
            throws Exception {
        this(font, fontSize, posX, posY, text, Color.BLACK, null, halign, EntityTag.undefined);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, EntityTag tag,
            boolean useANSIEncoding) throws Exception {
        this(font, fontSize, posX, posY, List.of(new Part(text, tag)), Color.BLACK, null, HAlign.LEFT,
                useANSIEncoding);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, HAlign halign,
            EntityTag tag) throws Exception {
        this(font, fontSize, posX, posY, text, Color.BLACK, null, halign, tag);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, Color textColor,
            Color backgroundColor) throws Exception {
        this(font, fontSize, posX, posY, text, textColor, backgroundColor, HAlign.LEFT, EntityTag.undefined);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, Color textColor,
            Color backgroundColor, EntityTag tag) throws Exception {
        this(font, fontSize, posX, posY, text, textColor, backgroundColor, HAlign.LEFT, tag);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, Color textColor,
            Color backgroundColor, HAlign halign) throws Exception {
        this(font, fontSize, posX, posY, text, textColor, backgroundColor, halign, EntityTag.undefined);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, String text, Color textColor,
            Color backgroundColor, HAlign halign, EntityTag tag) throws Exception {
        this(font, fontSize, posX, posY, List.of(new Part(text, tag)), textColor, backgroundColor, halign, true);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, List<Part> parts) throws Exception {
        this(font, fontSize, posX, posY, parts, Color.BLACK, null, HAlign.LEFT, true);
    }

    public SimpleTextBox(PDFont font, float fontSize, float posX, float posY, List<Part> parts, Color textColor,
            Color backgroundColor, HAlign halign) throws Exception {
        this(font, fontSize, posX, posY, parts, textColor, backgroundColor, halign, true);
    }

    private SimpleTextBox(PDFont font, float fontSize, float posX, float posY, List<Part> parts, Color textColor,
            Color backgroundColor, HAlign halign, boolean useANSIEncoding) throws Exception {
        this.padding = new Padding();
        this.font = font;
        this.fontSize = fontSize;
        List<Part> shownParts = new ArrayList<>();
        StringBuilder shown = new StringBuilder();
        for (Part part : parts) {
            String partText = part.text() == null ? "" : part.text();
            partText = useANSIEncoding ? shownLines(partText, font) : partText;
            shownParts.add(new Part(partText, part.tag()));
            shown.append(partText);
        }
        this.parts = List.copyOf(shownParts);
        this.text = shown.toString();
        this.underline = font.getFontDescriptor().getFontBoundingBox().getLowerLeftY() / 1000 * fontSize;
        this.overline = font.getFontDescriptor().getFontBoundingBox().getUpperRightY() / 1000 * fontSize;
        this.lineHeight = overline - underline;
        this.lines = text.indexOf('\n') < 0 ? List.of(new Line(0, text.length())) : wrap(Float.MAX_VALUE);
        this.box = new BoundingBox(posX, posY, widestLine(), lines.size() * lineHeight);
        this.textColor = textColor;
        this.backgroundColor = backgroundColor;
        this.halign = halign;
    }

    /**
     * Gives the text that the page can show with the font. The filter removes a line break ("\n"), thus the filter
     * gets each line alone, and the line breaks stay. The box starts a new line at each line break (VAL-12).
     */
    private static String shownLines(String text, PDFont font) throws IOException {
        String[] lines = text.split("\n", -1);
        StringBuilder shown = new StringBuilder(VerifCharEncoding.shownText(lines[0], font));
        for (int i = 1; i < lines.length; i++) {
            shown.append('\n').append(VerifCharEncoding.shownText(lines[i], font));
        }
        return shown.toString();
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

    /** The smallest box width that breaks the text only at white space: the widest word and the padding. */
    public float getWidestWordWidth() throws IOException {
        float widest = 0;
        Matcher word = WORD.matcher(text);
        while (word.find()) {
            widest = Math.max(widest, width(word.group()));
        }
        return widest + padding.getHorizontalPadding();
    }

    /** Sets the width of the box, padding included. The text wraps to the width that is left for it. */
    @Override
    public void setWidth(float width) throws IOException {
        this.lines = wrap(width - padding.getHorizontalPadding());
        this.box.setHeight((this.lines.size() * lineHeight) + padding.getVerticalPadding());
        this.box.setWidth(width);
    }

    /**
     * Breaks the text into lines that are not wider than maxWidth. A line breaks at white space, and always at a line
     * break (VAL-12). Only a word that is wider than maxWidth breaks between two characters. Each line is a part of the
     * text, thus a line keeps the spaces between its words.
     */
    private List<Line> wrap(float maxWidth) throws IOException {
        List<Line> lines = new ArrayList<>();
        if (text.indexOf('\n') < 0 && fits(text, maxWidth)) {
            lines.add(new Line(0, text.length()));
            return lines;
        }
        Matcher word = WORD.matcher(text);
        int start = -1; // the start of the current line
        int end = -1; // the end of the last word of the current line
        while (word.find()) {
            if (start >= 0 && !lineBreakBetween(end, word.start())
                    && fits(text.substring(start, word.end()), maxWidth)) {
                end = word.end();
                continue;
            }
            if (start >= 0) {
                lines.add(new Line(start, end));
            }
            start = word.start();
            for (int cut = fittingEnd(start, word.end(), maxWidth); cut < word.end();
                    cut = fittingEnd(start, word.end(), maxWidth)) {
                lines.add(new Line(start, cut));
                start = cut;
            }
            end = word.end();
        }
        if (start >= 0) {
            lines.add(new Line(start, end));
        }
        return lines;
    }

    /** True if the text has a line break between the indexes from and to. */
    private boolean lineBreakBetween(int from, int to) {
        int lineBreak = text.indexOf('\n', from);
        return lineBreak >= 0 && lineBreak < to;
    }

    /** The width of the widest line. */
    private float widestLine() throws IOException {
        float widest = 0;
        for (Line line : lines) {
            widest = Math.max(widest, width(text.substring(line.start(), line.end())));
        }
        return widest;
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
        this.box.setHeight((this.lines.size() * lineHeight) + padding.getVerticalPadding());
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
        for (Line line : this.lines) {
            String lineText = text.substring(line.start(), line.end());
            float lineOffsetX = lineOffsetX(lineText);
            stream.newLineAtOffset(lineOffsetX, 0 - lineHeight);
            stream.showText(lineText);
            stream.newLineAtOffset(0 - lineOffsetX, 0);
        }
        stream.endText();

        // Each word box starts at the measured width of the line text before the word (ANN-1)
        float offsetY = 0 - padding.getTop() - lineHeight;
        for (Line line : this.lines) {
            String lineText = text.substring(line.start(), line.end());
            float lineX = box.getPosX() + lineOffsetX(lineText);
            Matcher word = WORD.matcher(lineText);
            while (word.find()) {
                BoundingBox wordBox = new BoundingBox(lineX + width(lineText.substring(0, word.start())),
                        box.getPosY() + offsetY, width(word.group()), lineHeight);
                EntityTag tag = wordTag(line.start() + word.start(), line.start() + word.end());
                writeXMLZone(writer, "ocrx_word", word.group(), wordBox, tag.name());
            }
            offsetY = offsetY - lineHeight;
        }
    }

    /**
     * The tag of the word from the index start to the index end of the text: the tag of its letters and digits.
     * Punctuation next to a value thus does not change the tag, for example in "12.50,". A word with letters or
     * digits of two parts is undefined. A word with no letters and no digits gets the tag of its first character.
     */
    private EntityTag wordTag(int start, int end) {
        Set<EntityTag> tags = EnumSet.noneOf(EntityTag.class);
        for (int i = start; i < end; i++) {
            if (Character.isLetterOrDigit(text.charAt(i))) {
                tags.add(tagAt(i));
            }
        }
        if (tags.isEmpty()) {
            return tagAt(start);
        }
        return tags.size() == 1 ? tags.iterator().next() : EntityTag.undefined;
    }

    /** The tag of the part that holds the character at the index i of the text. */
    private EntityTag tagAt(int i) {
        int partEnd = 0;
        for (Part part : parts) {
            partEnd += part.text().length();
            if (i < partEnd) {
                return part.tag();
            }
        }
        throw new IndexOutOfBoundsException(i);
    }

}
