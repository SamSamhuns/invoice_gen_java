package com.ssdgen.generator.documents.common;

import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;
import org.apache.pdfbox.pdmodel.font.encoding.GlyphList;
import org.apache.pdfbox.pdmodel.font.encoding.WinAnsiEncoding;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Shared instances of the standard 14 PDF fonts used by the layouts.
 *
 * PDFBox 3 removed the {@code PDType1Font.HELVETICA}-style constants. These instances replace them,
 * so the font metrics are loaded once rather than for every document.
 *
 * The documents that the threads make at the same time use these objects together. A PDType1Font keeps the bytes of
 * each character that it encodes in a HashMap, which is not thread-safe, and the width of each code in a second map.
 * Thus this class encodes and measures all the characters that the fonts can show when it loads. After that, the
 * documents only read the two maps (STAB-9).
 */
public final class StandardFonts {

    // The characters that the fonts can show: WinAnsiEncoding has their glyph names, as in VerifCharEncoding
    private static final String SHOWN_CHARACTERS = shownCharacters();

    public static final PDType1Font HELVETICA = load(FontName.HELVETICA);
    public static final PDType1Font HELVETICA_BOLD = load(FontName.HELVETICA_BOLD);
    public static final PDType1Font HELVETICA_OBLIQUE = load(FontName.HELVETICA_OBLIQUE);
    public static final PDType1Font COURIER = load(FontName.COURIER);
    public static final PDType1Font COURIER_BOLD = load(FontName.COURIER_BOLD);
    public static final PDType1Font COURIER_OBLIQUE = load(FontName.COURIER_OBLIQUE);
    public static final PDType1Font TIMES_ROMAN = load(FontName.TIMES_ROMAN);
    public static final PDType1Font TIMES_BOLD = load(FontName.TIMES_BOLD);
    public static final PDType1Font TIMES_ITALIC = load(FontName.TIMES_ITALIC);

    private StandardFonts() {
    }

    private static String shownCharacters() {
        GlyphList glyphs = GlyphList.getAdobeGlyphList();
        StringBuilder shown = new StringBuilder();
        for (char c = Character.MIN_VALUE; c < Character.MAX_VALUE; c++) {
            if (!Character.isSurrogate(c) && WinAnsiEncoding.INSTANCE.contains(glyphs.codePointToName(c))) {
                shown.append(c);
            }
        }
        return shown.toString();
    }

    /** Makes the font and fills its caches with the shown characters and with the 256 codes of the encoding. */
    private static PDType1Font load(FontName name) {
        PDType1Font font = new PDType1Font(name);
        try {
            font.encode(SHOWN_CHARACTERS);
            for (int code = 0; code < 256; code++) {
                font.getWidth(code);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return font;
    }
}
