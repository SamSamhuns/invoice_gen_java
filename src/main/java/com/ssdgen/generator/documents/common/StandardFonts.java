package com.ssdgen.generator.documents.common;

import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;

/**
 * Shared instances of the standard 14 PDF fonts used by the layouts.
 *
 * PDFBox 3 removed the {@code PDType1Font.HELVETICA}-style constants. These instances replace them,
 * so the font metrics are loaded once rather than for every document.
 */
public final class StandardFonts {

    public static final PDType1Font HELVETICA = new PDType1Font(FontName.HELVETICA);
    public static final PDType1Font HELVETICA_BOLD = new PDType1Font(FontName.HELVETICA_BOLD);
    public static final PDType1Font HELVETICA_OBLIQUE = new PDType1Font(FontName.HELVETICA_OBLIQUE);
    public static final PDType1Font COURIER = new PDType1Font(FontName.COURIER);
    public static final PDType1Font COURIER_BOLD = new PDType1Font(FontName.COURIER_BOLD);
    public static final PDType1Font COURIER_OBLIQUE = new PDType1Font(FontName.COURIER_OBLIQUE);
    public static final PDType1Font TIMES_ROMAN = new PDType1Font(FontName.TIMES_ROMAN);
    public static final PDType1Font TIMES_BOLD = new PDType1Font(FontName.TIMES_BOLD);
    public static final PDType1Font TIMES_ITALIC = new PDType1Font(FontName.TIMES_ITALIC);

    private StandardFonts() {
    }
}
