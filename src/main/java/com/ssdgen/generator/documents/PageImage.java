package com.ssdgen.generator.documents;

import com.ssdgen.generator.documents.element.ElementBox;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.tools.imageio.ImageIOUtil;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.NoSuchElementException;
import java.util.logging.Level;
import java.util.logging.Logger;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_FLOAT;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

/**
 * Writes the page image of a document: the first page at 300 DPI, as a JPG. The image has the size of the crop box in
 * pixels, as ElementBox.pixels gives it for the XML page.
 * <p>
 * The job chooses the renderer. PDFBox, the default, renders the document. PDFium renders the saved PDF file through
 * the Java FFM API when the computer has libpdfium.so. The Docker image has it. PDFium renders a page in less time,
 * but only one thread at a time can use it, and its images can look different (README, "Speed and memory").
 * <p>
 * libjpeg-turbo encodes the JPG of both renderers through the Java FFM API when the computer has libturbojpeg.so.0
 * with the TurboJPEG 3 API. The Docker image has it. Else ImageIO encodes the JPG, for example on macOS or in the Maven
 * image of the tests. Both encoders use quality 100, 4:2:0 chroma subsampling and 300 DPI, and give the same pixels.
 * libjpeg-turbo is about 6 times faster. The log tells which renderers and which encoder the app can use.
 */
public final class PageImage {

    /** The library that renders the page. The job parameter "renderer" has the name in lower case. */
    public enum Renderer {
        PDFBOX,
        PDFIUM
    }

    private static final Logger LOGGER = Logger.getLogger(PageImage.class.getName());

    static final int DPI = 300;

    /**
     * The pixel format of PDFium and of the libjpeg-turbo input: 4 bytes for each pixel (blue, green, red, and a byte
     * that is not used). A pixel of a TYPE_INT_RGB image (0x00RRGGBB) in little-endian byte order has this format.
     */
    private static final ValueLayout.OfInt BGRX = JAVA_INT.withOrder(ByteOrder.LITTLE_ENDIAN);

    /** libjpeg-turbo, or null when it is not available. */
    private static final TurboJpeg TURBO_JPEG = TurboJpeg.load("libturbojpeg.so.0");

    /** PDFium, or null when it is not available. */
    private static final Pdfium PDFIUM = Pdfium.load(System.mapLibraryName("pdfium"));

    private PageImage() {
    }

    /** True when PDFium can render the page images. Else only PDFBox can. */
    public static boolean pdfiumAvailable() {
        return PDFIUM != null;
    }

    /**
     * Writes the image of the first page of the document to the JPG file img. The document must be saved in the file
     * pdf, because PDFium renders that file.
     */
    public static void write(PDDocument document, Path pdf, Renderer renderer, Path img) throws IOException {
        if (renderer == Renderer.PDFIUM) {
            PDRectangle crop = document.getPage(0).getCropBox();
            PDFIUM.write(pdf, ElementBox.pixels(crop.getWidth()), ElementBox.pixels(crop.getHeight()), img);
            return;
        }
        BufferedImage image = new PDFRenderer(document).renderImageWithDPI(0, DPI, ImageType.RGB);
        if (TURBO_JPEG == null) {
            writeWithImageIO(image, img);
        } else {
            TURBO_JPEG.write(image, img);
        }
    }

    static void writeWithImageIO(BufferedImage image, Path img) throws IOException {
        if (!ImageIOUtil.writeImage(image, img.toString(), DPI)) {
            throw new IOException("ImageIO did not write the image " + img);
        }
    }

    /** The pixels (BGRX, without padding) as a TYPE_INT_RGB image. ImageIO encodes this image. */
    static BufferedImage image(MemorySegment pixels, int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int[] rgb = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        MemorySegment.copy(pixels, BGRX, 0, rgb, 0, rgb.length);
        return image;
    }

    private static MethodHandle bind(SymbolLookup library, String function, FunctionDescriptor descriptor) {
        return Linker.nativeLinker().downcallHandle(library.findOrThrow(function), descriptor);
    }

    /** libjpeg-turbo through the FFM API. The values of the constants are from turbojpeg.h (TurboJPEG 3 API). */
    static final class TurboJpeg {

        private static final int TJINIT_COMPRESS = 0;
        private static final int TJPARAM_QUALITY = 3;
        private static final int TJPARAM_SUBSAMP = 4;
        private static final int TJPARAM_XDENSITY = 20;
        private static final int TJPARAM_YDENSITY = 21;
        private static final int TJPARAM_DENSITYUNITS = 22;
        private static final int TJSAMP_420 = 2;
        /** The BGRX format. */
        private static final int TJPF_BGRX = 3;

        private final MethodHandle tjInit;
        private final MethodHandle tjSet;
        private final MethodHandle tjCompress;
        private final MethodHandle tjFree;
        private final MethodHandle tjDestroy;
        private final MethodHandle tjGetErrorStr;

        private TurboJpeg(String library) {
            SymbolLookup lookup = SymbolLookup.libraryLookup(library, Arena.global());
            tjInit = bind(lookup, "tj3Init", FunctionDescriptor.of(ADDRESS, JAVA_INT));
            tjSet = bind(lookup, "tj3Set", FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, JAVA_INT));
            tjCompress = bind(lookup, "tj3Compress8", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, JAVA_INT,
                    JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS, ADDRESS));
            tjFree = bind(lookup, "tj3Free", FunctionDescriptor.ofVoid(ADDRESS));
            tjDestroy = bind(lookup, "tj3Destroy", FunctionDescriptor.ofVoid(ADDRESS));
            tjGetErrorStr = bind(lookup, "tj3GetErrorStr", FunctionDescriptor.of(ADDRESS, ADDRESS));
        }

        /** Gives libjpeg-turbo, or null when the library or one of its functions is not available. */
        static TurboJpeg load(String library) {
            try {
                TurboJpeg turboJpeg = new TurboJpeg(library);
                LOGGER.log(Level.INFO, "libjpeg-turbo encodes the page images");
                return turboJpeg;
            } catch (IllegalArgumentException | NoSuchElementException e) {
                // The computer does not have the library, or has an earlier version without the TurboJPEG 3 API
                LOGGER.log(Level.INFO, "ImageIO encodes the page images, because libjpeg-turbo with the TurboJPEG 3 "
                        + "API is not available: " + e.getMessage());
                return null;
            }
        }

        /** Writes the image to the JPG file img. The image is a TYPE_INT_RGB image of PDFRenderer. */
        void write(BufferedImage image, Path img) throws IOException {
            int[] rgb = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
            try (Arena arena = Arena.ofConfined()) {
                MemorySegment pixels = arena.allocate(BGRX, rgb.length);
                MemorySegment.copy(rgb, 0, pixels, BGRX, 0, rgb.length);
                write(pixels, image.getWidth(), image.getHeight(), img);
            }
        }

        /**
         * Writes the pixels (BGRX, without padding) to the JPG file img. Each call has its own encoder handle, thus
         * the threads of the pool can encode at the same time.
         */
        void write(MemorySegment pixels, int width, int height, Path img) throws IOException {
            try (Arena arena = Arena.ofConfined()) {
                MemorySegment handle = (MemorySegment) tjInit.invokeExact(TJINIT_COMPRESS);
                if (handle.equals(MemorySegment.NULL)) {
                    throw new IOException("libjpeg-turbo cannot start: " + errorText(MemorySegment.NULL));
                }
                MemorySegment jpegBuffer = arena.allocate(ADDRESS); // NULL: libjpeg-turbo allocates the buffer
                try {
                    set(handle, TJPARAM_QUALITY, 100);
                    set(handle, TJPARAM_SUBSAMP, TJSAMP_420);
                    set(handle, TJPARAM_DENSITYUNITS, 1); // pixels for each inch
                    set(handle, TJPARAM_XDENSITY, DPI);
                    set(handle, TJPARAM_YDENSITY, DPI);
                    MemorySegment jpegSize = arena.allocate(JAVA_LONG);
                    int result = (int) tjCompress.invokeExact(handle, pixels, width, 4 * width, height, TJPF_BGRX,
                            jpegBuffer, jpegSize);
                    if (result != 0) {
                        throw new IOException("libjpeg-turbo cannot encode " + img + ": " + errorText(handle));
                    }
                    ByteBuffer jpeg = jpegBuffer.get(ADDRESS, 0).reinterpret(jpegSize.get(JAVA_LONG, 0))
                            .asByteBuffer();
                    try (FileChannel out = FileChannel.open(img, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                            StandardOpenOption.TRUNCATE_EXISTING)) {
                        while (jpeg.hasRemaining()) {
                            out.write(jpeg);
                        }
                    }
                } finally {
                    tjFree.invokeExact(jpegBuffer.get(ADDRESS, 0)); // tj3Free(NULL) does nothing
                    tjDestroy.invokeExact(handle);
                }
            } catch (IOException | RuntimeException | Error e) {
                throw e;
            } catch (Throwable t) {
                throw new IllegalStateException(t); // invokeExact declares Throwable, but a downcall does not throw
            }
        }

        private void set(MemorySegment handle, int parameter, int value) throws Throwable {
            if ((int) tjSet.invokeExact(handle, parameter, value) != 0) {
                throw new IOException("libjpeg-turbo parameter " + parameter + ": " + errorText(handle));
            }
        }

        private String errorText(MemorySegment handle) throws Throwable {
            return ((MemorySegment) tjGetErrorStr.invokeExact(handle)).reinterpret(Long.MAX_VALUE).getString(0);
        }
    }

    /** PDFium through the FFM API. The values of the constants are from fpdfview.h. */
    static final class Pdfium {

        /** FPDFBitmap_BGRx: the BGRX format. */
        private static final int BITMAP_BGRX = 3;
        /**
         * FPDF_RENDER_NO_SMOOTHIMAGE: scale the images of the page without smoothing. Then the images are nearer to
         * the images of PDFBox. With smoothing, PDFium draws a thin frame around rotated stamps and blurs the bars of
         * the barcodes.
         */
        private static final int RENDER_NO_SMOOTHIMAGE = 0x2000;

        /**
         * PDFium is not thread-safe, also for different documents. Thus, each call into PDFium holds this lock. The
         * threads of the pool encode their JPGs at the same time.
         */
        private static final Object LOCK = new Object();

        private final MethodHandle loadMemDocument;
        private final MethodHandle getLastError;
        private final MethodHandle loadPage;
        private final MethodHandle createBitmap;
        private final MethodHandle renderPage;
        private final MethodHandle destroyBitmap;
        private final MethodHandle closePage;
        private final MethodHandle closeDocument;

        private Pdfium(String library) {
            SymbolLookup lookup = SymbolLookup.libraryLookup(library, Arena.global());
            loadMemDocument = bind(lookup, "FPDF_LoadMemDocument64", FunctionDescriptor.of(ADDRESS, ADDRESS,
                    JAVA_LONG, ADDRESS));
            getLastError = bind(lookup, "FPDF_GetLastError", FunctionDescriptor.of(JAVA_LONG));
            loadPage = bind(lookup, "FPDF_LoadPage", FunctionDescriptor.of(ADDRESS, ADDRESS, JAVA_INT));
            createBitmap = bind(lookup, "FPDFBitmap_CreateEx", FunctionDescriptor.of(ADDRESS, JAVA_INT, JAVA_INT,
                    JAVA_INT, ADDRESS, JAVA_INT));
            renderPage = bind(lookup, "FPDF_RenderPageBitmapWithMatrix", FunctionDescriptor.ofVoid(ADDRESS, ADDRESS,
                    ADDRESS, ADDRESS, JAVA_INT));
            destroyBitmap = bind(lookup, "FPDFBitmap_Destroy", FunctionDescriptor.ofVoid(ADDRESS));
            closePage = bind(lookup, "FPDF_ClosePage", FunctionDescriptor.ofVoid(ADDRESS));
            closeDocument = bind(lookup, "FPDF_CloseDocument", FunctionDescriptor.ofVoid(ADDRESS));
            // The one initialization of PDFium, after the lookup of all functions
            MethodHandle init = bind(lookup, "FPDF_InitLibraryWithConfig", FunctionDescriptor.ofVoid(ADDRESS));
            try {
                init.invokeExact(MemorySegment.NULL); // the default configuration
            } catch (Throwable t) {
                throw new IllegalStateException(t); // invokeExact declares Throwable, but a downcall does not throw
            }
        }

        /** Gives PDFium, or null when the library or one of its functions is not available. */
        static Pdfium load(String library) {
            try {
                Pdfium pdfium = new Pdfium(library);
                LOGGER.log(Level.INFO, "PDFBox and PDFium can render the page images");
                return pdfium;
            } catch (IllegalArgumentException | NoSuchElementException e) {
                // The computer does not have the library. Then the jobs cannot choose PDFium.
                LOGGER.log(Level.INFO, "Only PDFBox can render the page images, because PDFium is not available: "
                        + e.getMessage());
                return null;
            }
        }

        /**
         * Renders the first page of the PDF file into an image of width x height pixels, and writes the image to the
         * JPG file img. The image starts at the top left corner of the crop box and has the scale of PDFBox.
         */
        void write(Path pdf, int width, int height, Path img) throws IOException {
            int stride = 4 * width;
            try (Arena arena = Arena.ofConfined(); FileChannel file = FileChannel.open(pdf, StandardOpenOption.READ)) {
                MemorySegment data = file.map(FileChannel.MapMode.READ_ONLY, 0, file.size(), arena);
                MemorySegment pixels = arena.allocate((long) stride * height);
                pixels.fill((byte) 0xFF); // a white page
                // FS_MATRIX {a, b, c, d, e, f}: PDFium gives the points from the top left corner of the crop box. The
                // matrix scales them to pixels, as PDFBox and ElementBox do.
                MemorySegment matrix = arena.allocate(JAVA_FLOAT, 6);
                matrix.setAtIndex(JAVA_FLOAT, 0, DPI / 72f);
                matrix.setAtIndex(JAVA_FLOAT, 3, DPI / 72f);
                // FS_RECTF {left, top, right, bottom}: the image, in pixels
                MemorySegment clip = arena.allocate(JAVA_FLOAT, 4);
                clip.setAtIndex(JAVA_FLOAT, 2, width);
                clip.setAtIndex(JAVA_FLOAT, 3, height);
                synchronized (LOCK) {
                    render(data, pixels, width, height, stride, matrix, clip, pdf);
                }
                if (TURBO_JPEG == null) {
                    writeWithImageIO(image(pixels, width, height), img);
                } else {
                    TURBO_JPEG.write(pixels, width, height, img);
                }
            } catch (IOException | RuntimeException | Error e) {
                throw e;
            } catch (Throwable t) {
                throw new IllegalStateException(t); // invokeExact declares Throwable, but a downcall does not throw
            }
        }

        /** Draws the first page of the PDF data into the pixels. The caller holds the lock. */
        private void render(MemorySegment data, MemorySegment pixels, int width, int height, int stride,
                MemorySegment matrix, MemorySegment clip, Path pdf) throws Throwable {
            MemorySegment document = (MemorySegment) loadMemDocument.invokeExact(data, data.byteSize(),
                    MemorySegment.NULL);
            if (document.equals(MemorySegment.NULL)) {
                throw new IOException("PDFium cannot open " + pdf + ": error " + (long) getLastError.invokeExact());
            }
            try {
                MemorySegment page = (MemorySegment) loadPage.invokeExact(document, 0);
                if (page.equals(MemorySegment.NULL)) {
                    throw new IOException("PDFium cannot open the page of " + pdf);
                }
                try {
                    MemorySegment bitmap = (MemorySegment) createBitmap.invokeExact(width, height, BITMAP_BGRX,
                            pixels, stride);
                    if (bitmap.equals(MemorySegment.NULL)) {
                        throw new IOException("PDFium cannot make a bitmap of " + width + " x " + height + " pixels");
                    }
                    try {
                        renderPage.invokeExact(bitmap, page, matrix, clip, RENDER_NO_SMOOTHIMAGE);
                    } finally {
                        destroyBitmap.invokeExact(bitmap); // the pixels stay: the arena has them, not PDFium
                    }
                } finally {
                    closePage.invokeExact(page);
                }
            } finally {
                closeDocument.invokeExact(document);
            }
        }
    }
}
