package com.ssdgen.generator.documents.common;

import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.encoding.GlyphList;
import org.apache.pdfbox.pdmodel.font.encoding.WinAnsiEncoding;

import java.io.IOException;

public class VerifCharEncoding {

    /**
     * Gives the part of the text that the page can show with the font. A character stays if WinAnsiEncoding has its
     * glyph name and the font has a glyph for it. Some TrueType fonts do not have all the WinAnsi glyphs, for example
     * "€". Some space characters change to a normal space.
     */
    public static String shownText(String text, PDFont font) throws IOException {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);
            i += Character.charCount(codePoint);
            if (codePoint == '\u00A0' || codePoint == '\u009D' || codePoint == '\u0095' || codePoint == '\u008A') {
                b.append(' ');
            } else if (canShow(codePoint, font)) {
                b.appendCodePoint(codePoint);
            }
        }
        return b.toString();
    }

    private static boolean canShow(int codePoint, PDFont font) throws IOException {
        if (!WinAnsiEncoding.INSTANCE.contains(GlyphList.getAdobeGlyphList().codePointToName(codePoint))) {
            return false;
        }
        try {
            font.encode(Character.toString(codePoint));
            return true;
        } catch (IllegalArgumentException e) {
            return false; // the font has no glyph for the character
        }
    }

}
