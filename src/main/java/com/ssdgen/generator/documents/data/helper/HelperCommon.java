package com.ssdgen.generator.documents.data.helper;

import com.ssdgen.generator.documents.common.StandardFonts;
import org.apache.fontbox.ttf.TTFParser;
import org.apache.fontbox.ttf.TrueTypeFont;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.lang3.text.WordUtils;

import com.google.gson.reflect.TypeToken;
import com.google.gson.Gson;

import com.ibm.icu.text.RuleBasedNumberFormat;
import com.ibm.icu.text.NumberFormat;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;

import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashMap;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Random;

public class HelperCommon {

    private static final Logger LOGGER = Logger.getLogger(HelperCommon.class.getName());

    public static class PDCustomFonts {
        private PDFont fontNormal;
        private PDFont fontBold;
        private PDFont fontI;

        public PDCustomFonts(PDFont fontNormal, PDFont fontBold, PDFont fontI) {
            this.fontNormal = fontNormal;
            this.fontBold = fontBold;
            this.fontI = fontI;
        }

        public PDFont getFontNormal() {
            return this.fontNormal;
        }

        public void setfontNormal(PDFont font) {
            this.fontNormal = font;
        }

        public PDFont getFontBold() {
            return this.fontBold;
        }

        public void setfontBold(PDFont font) {
            this.fontBold = font;
        }

        public PDFont getFontItalic() {
            return this.fontI;
        }

        public void setfontItalic(PDFont font) {
            this.fontI = font;
        }
    }

    public HelperCommon() {
    }

    public static float rand_uniform(float minA, float maxA, Random rnd) {
        // get uniform dist from minA to maxA in default steps of 0.01
        return HelperCommon.rand_uniform(minA, maxA, 0.01f, rnd);
    }

    public static float rand_uniform(float minA, float maxA, float diff, Random rnd) {
        // get uniform dist from minA to maxA in steps differences
        float steps = 1 / diff;
        return (rnd.nextInt((int) ((maxA - minA) * steps + 1)) + minA * steps) / steps;
    }

    public static String spellout_number(BigDecimal num, Locale locale) {
        // conv 128.34 -> one hundred twenty eight point three four, etc.
        NumberFormat fmtr = new RuleBasedNumberFormat(locale, RuleBasedNumberFormat.SPELLOUT);
        return WordUtils.capitalizeFully(fmtr.format(num));
    }

    public static String ordinalize_number(int num, Locale locale) {
        // conv 1 -> 1st, 2 -> 2nd, etc.
        BigDecimal bd = new BigDecimal(Integer.toString(num));
        NumberFormat fmtr = new RuleBasedNumberFormat(locale, RuleBasedNumberFormat.ORDINAL);
        return fmtr.format(bd);
    }

    /* //////////////////////////// Resources //////////////////////////// */

    // All reads use streams, because in a packaged jar a resource is not a file (PKG-1).

    private static final String COMMON = "common/";
    private static final Supplier<CommonFiles> COMMON_FILES = loadOnce(
            () -> new CommonFiles(HelperCommon.class.getClassLoader()));

    /**
     * The files under the classpath directory common/. The bundle has some file names in Unicode form NFD, and the
     * metadata gives the same names in form NFC. Linux does not find a file if the form is different (STAB-4).
     * Thus the index keys are the NFC names, and each lookup changes the name to NFC.
     */
    static final class CommonFiles {

        private final ClassLoader loader;
        private final Map<String, String> storedNames;

        CommonFiles(ClassLoader loader) throws IOException {
            this.loader = loader;
            URL root = loader.getResource("common");
            if (root == null) {
                throw new FileNotFoundException("The classpath has no directory " + COMMON
                        + ". Download the resource bundle as the README tells, then build the jar or the image again.");
            }
            try {
                if (root.getProtocol().equals("jar")) {
                    // jar:file:/path/app.jar!/common
                    String spec = root.toURI().getRawSchemeSpecificPart();
                    Path jar = Path.of(new URI(spec.substring(0, spec.indexOf("!/"))));
                    try (FileSystem zip = FileSystems.newFileSystem(jar)) {
                        this.storedNames = index(zip.getPath("/common"));
                    }
                } else {
                    this.storedNames = index(Path.of(root.toURI()));
                }
            } catch (URISyntaxException e) {
                throw new IOException("Cannot list the files of " + root, e);
            }
            LOGGER.info("Found " + storedNames.size() + " files in " + root);
        }

        private static Map<String, String> index(Path dir) throws IOException {
            try (Stream<Path> files = Files.walk(dir)) {
                return files.filter(Files::isRegularFile)
                        .map(file -> COMMON + dir.relativize(file))
                        .collect(Collectors.toUnmodifiableMap(HelperCommon::nfc, name -> name));
            }
        }

        int size() {
            return storedNames.size();
        }

        boolean has(String name) {
            return storedNames.containsKey(nfc(name));
        }

        InputStream open(String name) throws IOException {
            String stored = storedNames.get(nfc(name));
            InputStream in = stored == null ? null : loader.getResourceAsStream(stored);
            if (in == null) {
                throw new FileNotFoundException("Missing resource: " + name);
            }
            return in;
        }
    }

    private static String nfc(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFC);
    }

    /** Loads a value with an operation that can throw an IOException. */
    @FunctionalInterface
    public interface Loader<T> {
        T load() throws IOException;
    }

    /**
     * Gives a supplier that loads the value at the first call and then keeps it. All threads get the same value.
     * If the load fails, the call throws and the next call tries again. Do not load data in a static initializer:
     * there, a failure becomes an Error, and the job handlers catch only exceptions.
     */
    public static <T> Supplier<T> loadOnce(Loader<T> loader) {
        return new Supplier<>() {
            private T value;

            @Override
            public synchronized T get() {
                if (value == null) {
                    try {
                        value = loader.load();
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                }
                return value;
            }
        };
    }

    /**
     * Makes the index of common/ now, and not at the first read. Returns the number of files. The app calls it at
     * startup, thus a missing resource bundle shows at once (PKG-2). If the classpath has no directory common/, the
     * method throws an UncheckedIOException.
     */
    public static int indexCommonFiles() {
        return COMMON_FILES.get().size();
    }

    /**
     * Opens a classpath resource, for example "common/company/companies_fr.csv". For a name in common/, the Unicode
     * form of the name has no effect. If there is no resource with this name, the method throws.
     */
    public static InputStream openResource(String name) throws IOException {
        if (name.startsWith(COMMON)) {
            return COMMON_FILES.get().open(name);
        }
        InputStream in = HelperCommon.class.getClassLoader().getResourceAsStream(name);
        if (in == null) {
            throw new FileNotFoundException("Missing resource: " + name);
        }
        return in;
    }

    public static byte[] readResource(String name) throws IOException {
        try (InputStream in = openResource(name)) {
            return in.readAllBytes();
        }
    }

    public static <T> T readJson(String name, Type type) throws IOException {
        try (Reader reader = new InputStreamReader(openResource(name), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, type);
        }
    }

    public static List<CSVRecord> readCsv(String name, CSVFormat format) throws IOException {
        try (Reader reader = new InputStreamReader(openResource(name), StandardCharsets.UTF_8);
                CSVParser parser = format.parse(reader)) {
            return parser.getRecords();
        }
    }

    /**
     * The largest width in pixels that an image needs. No layout draws an image wider than the logo watermark: 2/5 of
     * the A4 page width, 238 pt, which is 992 pixels in the image of 300 DPI.
     */
    static final int MAX_IMAGE_WIDTH = 992;
    // The images that are wider than MAX_IMAGE_WIDTH, scaled down to this width, as PNG bytes (PERF-3)
    private static final Map<String, byte[]> SCALED_IMAGES = new ConcurrentHashMap<>();

    /**
     * Puts an image file, for example "common/logo/fr/LDLC.png", into the document. An image that is wider than
     * MAX_IMAGE_WIDTH is scaled down to this width one time, when it loads the first time. The documents then use the
     * small copy. Thus a document does not decode a logo of up to 36 megapixels for a small box (PERF-3). The copy keeps
     * the aspect ratio, and the layouts get the drawn size from the aspect ratio. Thus they draw the copy at the same size.
     */
    public static PDImageXObject loadImage(PDDocument doc, String name) throws IOException {
        byte[] bytes = SCALED_IMAGES.get(name);
        if (bytes == null) {
            byte[] file = readResource(name);
            bytes = imageWidth(file, name) <= MAX_IMAGE_WIDTH ? file
                    : SCALED_IMAGES.computeIfAbsent(name, n -> scaleDown(file));
        }
        return PDImageXObject.createFromByteArray(doc, bytes, name);
    }

    /** Reads the width of an image from its header, without the pixels. */
    private static int imageWidth(byte[] bytes, String name) throws IOException {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                throw new IOException("No image reader for " + name);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                return reader.getWidth(0);
            } finally {
                reader.dispose();
            }
        }
    }

    /**
     * Scales the image down to MAX_IMAGE_WIDTH and gives it as PNG bytes. The reader keeps only each n-th pixel of each
     * n-th row, thus it does not hold all the pixels of a large image, and the image that it gives is 2 to 4 times as
     * wide as MAX_IMAGE_WIDTH. Then each step halves the size with bilinear interpolation, and the last step goes to
     * MAX_IMAGE_WIDTH. The heights come from the full size, thus the copy keeps the aspect ratio. The copy keeps the
     * transparency and the gray scale of the image.
     */
    private static byte[] scaleDown(byte[] bytes) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            ImageReader reader = ImageIO.getImageReaders(in).next();
            BufferedImage image;
            int fullWidth;
            int fullHeight;
            try {
                reader.setInput(in);
                fullWidth = reader.getWidth(0);
                fullHeight = reader.getHeight(0);
                ImageReadParam param = reader.getDefaultReadParam();
                int n = Math.max(1, fullWidth / (2 * MAX_IMAGE_WIDTH));
                param.setSourceSubsampling(n, n, 0, 0);
                image = reader.read(0, param);
            } finally {
                reader.dispose();
            }
            int type = image.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB
                    : image.getColorModel().getColorSpace().getType() == ColorSpace.TYPE_GRAY
                            ? BufferedImage.TYPE_BYTE_GRAY : BufferedImage.TYPE_INT_RGB;
            BufferedImage scaled = image;
            while (scaled.getWidth() > MAX_IMAGE_WIDTH) {
                int width = Math.max(MAX_IMAGE_WIDTH, scaled.getWidth() / 2);
                int height = Math.max(1, Math.round((float) fullHeight * width / fullWidth));
                BufferedImage step = new BufferedImage(width, height, type);
                Graphics2D g = step.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(scaled, 0, 0, width, height, null);
                g.dispose();
                scaled = step;
            }
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(scaled, "png", png);
            return png.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Gives a supplier of the rows of a JSON file. The supplier reads the file at the first call. */
    public static <T> Supplier<List<T>> loadJsonRows(String name, Type listType) {
        return loadOnce(() -> requireRows(readJson(name, listType), name));
    }

    /** Throws if a data file gives no rows. Returns the rows in a list that cannot change. */
    public static <T> List<T> requireRows(List<T> rows, String name) {
        if (rows == null || rows.isEmpty()) {
            throw new IllegalStateException("No rows in resource: " + name);
        }
        return List.copyOf(rows);
    }

    /**
     * Reads a metadata file of logos, stamps or signatures. The path of each entry is relative to assetDir, for
     * example "common/logo/". The method logs and removes each entry that has no file.
     */
    public static <T> List<T> readAssetMetadata(String assetDir, String metadataFile, Type listType,
            Function<T, String> fullPath) throws IOException {
        List<T> entries = requireRows(readJson(metadataFile, listType), metadataFile);
        CommonFiles files = COMMON_FILES.get();
        List<T> resolved = entries.stream().filter(entry -> {
            boolean found = files.has(assetDir + fullPath.apply(entry));
            if (!found) {
                LOGGER.warning(metadataFile + " gives " + fullPath.apply(entry) + ", but " + assetDir
                        + " has no such file. The generator does not use this entry.");
            }
            return found;
        }).toList();
        LOGGER.info(metadataFile + ": " + entries.size() + " entries, "
                + (entries.size() - resolved.size()) + " without a file");
        return requireRows(resolved, metadataFile);
    }

    /* //////////////////////////// Colors //////////////////////////// */

    public static Color getRandomGrayishColor(Random rnd) throws Exception {
        final List<Color> colorsList = Arrays.asList(
                new Color(220, 220, 220), // gainsboro
                new Color(211, 211, 211), // lightgray
                new Color(192, 192, 192), // silver
                new Color(169, 169, 169) // darkgray
        );
        return colorsList.get(rnd.nextInt(colorsList.size()));
    }

    public static Color getRandomColor(int cSize, Random rnd) throws Exception {
        final List<Color> colorsList = Arrays.asList(
                Color.GRAY,
                Color.LIGHT_GRAY,
                Color.DARK_GRAY,
                Color.WHITE,
                Color.ORANGE,
                Color.YELLOW,
                Color.BLACK);
        return colorsList.get(rnd.nextInt(Math.min(cSize, colorsList.size())));
    }

    /**
     * Returns an HashMap object
     * that states whether the component (key) should be used in the layout
     * generation
     * 
     * @param configMaps an absolute URL giving the base location of the image
     * @param layout     the location of the image, relative to the url argument
     * @param rnd        the random generator of the document
     * @return HashMap linking keys to booleans
     */
    public static Map<String, Boolean> getMatchedConfigMap(List<Map<String, Object>> configMaps, String layout,
            Random rnd) throws Exception {
        List<Map<String, Object>> matchedConfigs = configMaps.stream()
                .filter(cfg -> cfg.get("layout").equals(layout))
                .collect(Collectors.toList());
        if (matchedConfigs.size() == 0) {
            throw new Exception("No matching layout was found for " + layout + " in existing layout config list.");
        }
        // convert probability Object to String -> Float map
        Object cfg = matchedConfigs.get(0).get("probability");
        Type type = new TypeToken<Map<String, Integer>>() {
        }.getType();
        Map<String, Integer> probMap = new Gson().fromJson(cfg.toString(), type);
        // convert probability map into a boolean use or not use map
        // int value out of 100, 60 -> 60% proba
        Map<String, Boolean> genMap = new HashMap<String, Boolean>();
        for (Map.Entry<String, Integer> entry : probMap.entrySet())
            genMap.put(entry.getKey(), rnd.nextInt(100) < entry.getValue());

        return genMap;
    }

    /* //////////////////////////// Font //////////////////////////// */

    // Each family is the normal, bold and italic files in common/font/.
    private static final List<List<String>> TTF_FAMILIES = List.of(
            List.of("Arial.ttf", "Arial Bold.ttf", "Arial Italic.ttf"),
            List.of("Baskerville.ttf", "Baskerville Bold.ttf", "Baskerville Italic.ttf"),
            List.of("Century Gothic.ttf", "Century Gothic Bold.ttf", "Century Gothic Italic.ttf"),
            List.of("Futura.ttf", "Futura Bold.ttf", "Futura Italic.ttf"),
            List.of("Georgia.ttf", "Georgia Bold.ttf", "Georgia Italic.ttf"),
            List.of("Optima.ttf", "Optima Bold.ttf", "Optima Italic.ttf"),
            List.of("Palatino.ttf", "Palatino Bold.ttf", "Palatino Italic.ttf"),
            List.of("Univers.ttf", "UniversBlack.ttf", "Univers Italic.ttf"),
            List.of("Verdana.ttf", "Verdana Bold.ttf", "Verdana Italic.ttf"),
            List.of("bookman old style.ttf", "bookman old style Bold.ttf", "bookman old style Italic.ttf"));
    private static final List<List<String>> NON_ANSI_TTF_FAMILIES = List.of(
            List.of("A_Nefel_Sereke.ttf", "A_Nefel_Sereke_Bold.ttf", "A_Nefel_Sereke.ttf"));
    private static final List<List<PDFont>> STANDARD_FAMILIES = List.of(
            List.of(StandardFonts.HELVETICA, StandardFonts.HELVETICA_BOLD, StandardFonts.HELVETICA_OBLIQUE),
            List.of(StandardFonts.COURIER, StandardFonts.COURIER_BOLD, StandardFonts.COURIER_OBLIQUE),
            List.of(StandardFonts.TIMES_ROMAN, StandardFonts.TIMES_BOLD, StandardFonts.TIMES_ITALIC));
    // The bytes of each font file. The generator reads a file one time (PERF-2).
    private static final Map<String, byte[]> FONT_FILES = new ConcurrentHashMap<>();

    /**
     * Puts a TrueType font of common/font/, for example "Arial.ttf", into the document. The font does not use its GSUB
     * table: with GSUB, PDFBox 3 draws ligatures such as "fi", but PDFont.getStringWidth measures each letter. Then the
     * drawn text is narrower than the measured text, and the word boxes after a ligature are wrong (ANN-1).
     */
    public static PDFont loadFont(PDDocument doc, String file) throws IOException {
        byte[] bytes = FONT_FILES.computeIfAbsent(file, name -> {
            try {
                return readResource("common/font/" + name);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        TrueTypeFont ttf = new TTFParser().parse(new RandomAccessReadBuffer(bytes));
        ttf.setEnableGsub(false);
        doc.registerTrueTypeFontForClosing(ttf); // the subset is made when the document is saved
        return PDType0Font.load(doc, ttf, true);
    }

    private static PDCustomFonts loadFamily(PDDocument doc, List<String> files) throws IOException {
        return new PDCustomFonts(loadFont(doc, files.get(0)), loadFont(doc, files.get(1)), loadFont(doc, files.get(2)));
    }

    /*
     * When rendering non ANSI text, the useANSIEncoding must be set to false when
     * using SimpleTextBox
     */
    public static PDCustomFonts getNonANSIRandomPDFontFamily(PDDocument doc, Random rnd) throws IOException {
        return loadFamily(doc, NON_ANSI_TTF_FAMILIES.get(rnd.nextInt(NON_ANSI_TTF_FAMILIES.size())));
    }

    /** Selects a font family at random. Only the fonts of the selected family go into the document. */
    public static PDCustomFonts getRandomPDFontFamily(PDDocument doc, Random rnd) throws IOException {
        int fontIdx = rnd.nextInt(TTF_FAMILIES.size() + STANDARD_FAMILIES.size());
        if (fontIdx < TTF_FAMILIES.size()) {
            return loadFamily(doc, TTF_FAMILIES.get(fontIdx));
        }
        List<PDFont> family = STANDARD_FAMILIES.get(fontIdx - TTF_FAMILIES.size());
        return new PDCustomFonts(family.get(0), family.get(1), family.get(2));
    }
}
