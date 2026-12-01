package com.ssdgen.generator.documents;

import com.ssdgen.generator.documents.PageImage.Renderer;
import com.ssdgen.generator.documents.element.ElementBox;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.w3c.dom.Element;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static java.lang.foreign.ValueLayout.JAVA_INT;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

/**
 * Tests of the page images. The test page has a crop box with a position and a size that are not whole pixels, as a
 * receipt has, and three filled rectangles.
 * <p>
 * The tests use the encoder that the computer has: libjpeg-turbo in the Docker image and in the Alpine Maven image
 * with the libturbojpeg package, else ImageIO. The test that compares the two encoders runs only where libjpeg-turbo
 * is available, and the test of PDFium only where PDFium is available. Elsewhere, JUnit skips them.
 */
public class PageImageTest {

    private static final String TURBO_JPEG = "libturbojpeg.so.0";
    private static final PDRectangle CROP = new PDRectangle(30.4f, 100.6f, 300.3f, 400.7f);

    /** A rectangle of the test page, in pixels from the top left corner of the crop box. */
    private record Box(int col, int row, int width, int height, Color color) {
    }

    private static final List<Box> BOXES = List.of(
            new Box(300, 300, 300, 200, Color.RED),
            new Box(700, 300, 200, 200, Color.GREEN),
            new Box(300, 700, 600, 100, Color.BLUE));

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void aMissingLibraryGivesImageIO() {
        assertNull(PageImage.TurboJpeg.load("libno-such-library.so"));
        // A library without the functions, for example libjpeg-turbo 2, which has no TurboJPEG 3 API
        String jvmLibrary = Path.of(System.getProperty("java.home"), "lib", System.mapLibraryName("java")).toString();
        assertNull(PageImage.TurboJpeg.load(jvmLibrary));
    }

    @Test
    public void withoutTheLibraryPdfiumIsNotAvailable() {
        assertNull(PageImage.Pdfium.load("libno-such-library.so"));
        // A library without the functions of PDFium
        String jvmLibrary = Path.of(System.getProperty("java.home"), "lib", System.mapLibraryName("java")).toString();
        assertNull(PageImage.Pdfium.load(jvmLibrary));
    }

    @Test
    public void imageShowsTheCropBoxAt300Dpi() throws Exception {
        assertShowsTheBoxes(writeBoxesPage(Renderer.PDFBOX));
    }

    @Test
    public void pdfiumImageHasTheSizeAndTheBoxesOfThePdfboxImage() throws Exception {
        assumeTrue("PDFium is not available", PageImage.pdfiumAvailable());
        BufferedImage pdfium = assertShowsTheBoxes(writeBoxesPage(Renderer.PDFIUM));
        BufferedImage pdfbox = ImageIO.read(writeBoxesPage(Renderer.PDFBOX).toFile());
        assertEquals(pdfbox.getWidth(), pdfium.getWidth());
        assertEquals(pdfbox.getHeight(), pdfium.getHeight());
    }

    @Test
    public void bgrxPixelsGiveTheImageThatImageIOEncodes() {
        // PDFium renders BGRX pixels. Without libjpeg-turbo, ImageIO encodes them as a TYPE_INT_RGB image.
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment pixels = arena.allocate(JAVA_INT, 2);
            pixels.asByteBuffer().put(new byte[] {0x01, 0x02, 0x03, (byte) 0xFF, 0x10, 0x20, 0x30, 0x00});
            BufferedImage image = PageImage.image(pixels, 2, 1);
            assertEquals(BufferedImage.TYPE_INT_RGB, image.getType());
            assertEquals(0x030201, image.getRGB(0, 0) & 0xFFFFFF);
            assertEquals(0x302010, image.getRGB(1, 0) & 0xFFFFFF);
        }
    }

    @Test
    public void turboJpegGivesThePixelsOfImageIO() throws Exception {
        PageImage.TurboJpeg turboJpeg = PageImage.TurboJpeg.load(TURBO_JPEG);
        assumeTrue("libjpeg-turbo with the TurboJPEG 3 API is not available", turboJpeg != null);
        Path imageIO = tmp.getRoot().toPath().resolve("imageio.jpg");
        Path turbo = tmp.getRoot().toPath().resolve("turbo.jpg");
        try (PDDocument document = textAndPhotoPage()) {
            BufferedImage page = new PDFRenderer(document).renderImageWithDPI(0, PageImage.DPI, ImageType.RGB);
            PageImage.writeWithImageIO(page, imageIO);
            turboJpeg.write(page, turbo);
        }
        assertEquals(density(imageIO), density(turbo));
        BufferedImage a = ImageIO.read(imageIO.toFile());
        BufferedImage b = ImageIO.read(turbo.toFile());
        assertEquals(a.getWidth(), b.getWidth());
        assertEquals(a.getHeight(), b.getHeight());
        assertArrayEquals(a.getRGB(0, 0, a.getWidth(), a.getHeight(), null, 0, a.getWidth()),
                b.getRGB(0, 0, b.getWidth(), b.getHeight(), null, 0, b.getWidth()));
    }

    @Test
    public void imagesMadeAtTheSameTimeAreTheImagesMadeOneByOne() throws Exception {
        // The threads of the pool write page images at the same time. Each one has its own encoder.
        int count = 8;
        List<Path> pdfs = new ArrayList<>();
        List<byte[]> oneByOne = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Path pdf = tmp.getRoot().toPath().resolve("page" + i + ".pdf");
            try (PDDocument document = boxesPage(i)) {
                document.save(pdf.toFile());
            }
            pdfs.add(pdf);
            oneByOne.add(write(pdf, tmp.getRoot().toPath().resolve("single" + i + ".jpg")));
        }
        ExecutorService threads = Executors.newFixedThreadPool(4);
        try {
            List<Future<byte[]>> together = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                Path pdf = pdfs.get(i);
                Path img = tmp.getRoot().toPath().resolve("together" + i + ".jpg");
                together.add(threads.submit(() -> write(pdf, img)));
            }
            for (int i = 0; i < count; i++) {
                assertArrayEquals("page " + i, oneByOne.get(i), together.get(i).get(60, TimeUnit.SECONDS));
            }
        } finally {
            threads.shutdownNow();
        }
    }

    // Writes the image of the test page with the renderer and gives the JPG file
    private Path writeBoxesPage(Renderer renderer) throws Exception {
        Path pdf = tmp.getRoot().toPath().resolve(renderer + ".pdf");
        Path img = tmp.getRoot().toPath().resolve(renderer + ".jpg");
        try (PDDocument document = boxesPage(0)) {
            document.save(pdf.toFile());
            PageImage.write(document, pdf, renderer, img);
        }
        return img;
    }

    // The image has the size of the crop box at 300 DPI, 300 DPI in its header, and each box at its pixels
    private static BufferedImage assertShowsTheBoxes(Path img) throws Exception {
        BufferedImage image = ImageIO.read(img.toFile());
        assertEquals(ElementBox.pixels(CROP.getWidth()), image.getWidth());
        assertEquals(ElementBox.pixels(CROP.getHeight()), image.getHeight());
        assertEquals(List.of("1", "300", "300"), density(img));
        assertTrue("white", near(Color.WHITE, image.getRGB(10, 10), 8));
        for (Box box : BOXES) {
            int row = box.row() + box.height() / 2;
            int col = box.col() + box.width() / 2;
            assertTrue(box + ": " + new Color(image.getRGB(col, row)), near(box.color(), image.getRGB(col, row), 8));
            // The box has its place in pixels, as the XML zones have it
            assertEquals(box + " left", box.col(), firstOf(box.color(), image, row, true, 0, 1));
            assertEquals(box + " right", box.col() + box.width() - 1,
                    firstOf(box.color(), image, row, true, image.getWidth() - 1, -1));
            assertEquals(box + " top", box.row(), firstOf(box.color(), image, col, false, 0, 1));
            assertEquals(box + " bottom", box.row() + box.height() - 1,
                    firstOf(box.color(), image, col, false, image.getHeight() - 1, -1));
        }
        return image;
    }

    // Writes the page image of a PDF file and gives the bytes of the JPG
    private static byte[] write(Path pdf, Path img) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
            PageImage.write(document, pdf, Renderer.PDFBOX, img);
        }
        return Files.readAllBytes(img);
    }

    // An A4 page with the crop box CROP and the boxes. The shift moves the boxes to the right, thus each page is other.
    private static PDDocument boxesPage(int shift) throws Exception {
        PDDocument document = new PDDocument();
        PDPage page = new PDPage(PDRectangle.A4);
        page.setCropBox(CROP);
        document.addPage(page);
        float points = 72f / PageImage.DPI;
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            for (Box box : BOXES) {
                stream.setNonStrokingColor(box.color());
                stream.addRect(CROP.getLowerLeftX() + (box.col() + shift) * points,
                        CROP.getUpperRightY() - (box.row() + box.height()) * points,
                        box.width() * points, box.height() * points);
                stream.fill();
            }
        }
        return document;
    }

    // An A4 page with colored text and an image of random colors, which give the encoders many kinds of 8 x 8 blocks
    private static PDDocument textAndPhotoPage() throws Exception {
        PDDocument document = new PDDocument();
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        Random random = new Random(1);
        BufferedImage photo = new BufferedImage(200, 150, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < photo.getHeight(); y++) {
            for (int x = 0; x < photo.getWidth(); x++) {
                photo.setRGB(x, y, (x + random.nextInt(40)) << 16 | (y + random.nextInt(40)) << 8 | random.nextInt(256));
            }
        }
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            stream.drawImage(LosslessFactory.createFromImage(document, photo), 300, 500, 250, 180);
            stream.beginText();
            stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
            stream.newLineAtOffset(50, 780);
            for (Color color : List.of(Color.BLACK, Color.RED, Color.BLUE, Color.DARK_GRAY)) {
                stream.setNonStrokingColor(color);
                stream.showText("Invoice 1234, total 567.89 AED, VAT 5 %, IBAN AE07 0331 2345 6789 0123 456");
                stream.newLineAtOffset(0, -16);
            }
            stream.endText();
        }
        return document;
    }

    // The first pixel of the color in a row (or a column), from start in the direction step
    private static int firstOf(Color color, BufferedImage image, int line, boolean inRow, int start, int step) {
        for (int i = start; i >= 0 && i < (inRow ? image.getWidth() : image.getHeight()); i += step) {
            if (near(color, inRow ? image.getRGB(i, line) : image.getRGB(line, i), 64)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean near(Color expected, int rgb, int tolerance) {
        Color c = new Color(rgb);
        return Math.abs(c.getRed() - expected.getRed()) <= tolerance
                && Math.abs(c.getGreen() - expected.getGreen()) <= tolerance
                && Math.abs(c.getBlue() - expected.getBlue()) <= tolerance;
    }

    // The JFIF density of the JPG: the unit (1 = pixels for each inch) and the horizontal and vertical density
    private static List<String> density(Path img) throws Exception {
        try (ImageInputStream in = ImageIO.createImageInputStream(img.toFile())) {
            ImageReader reader = ImageIO.getImageReaders(in).next();
            try {
                reader.setInput(in);
                Element tree = (Element) reader.getImageMetadata(0).getAsTree("javax_imageio_jpeg_image_1.0");
                Element jfif = (Element) tree.getElementsByTagName("app0JFIF").item(0);
                assertNotNull(jfif);
                return List.of(jfif.getAttribute("resUnits"), jfif.getAttribute("Xdensity"),
                        jfif.getAttribute("Ydensity"));
            } finally {
                reader.dispose();
            }
        }
    }
}
