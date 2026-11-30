package com.ssdgen.generator.documents;

import org.apache.pdfbox.pdmodel.PDDocument;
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
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

/**
 * Writes the page image of a document (PERF-1). PDFBox renders the first page at 300 DPI. The image has the size of the
 * crop box in pixels, as ElementBox.pixels gives it for the XML page.
 * <p>
 * libjpeg-turbo encodes the JPG through the Java FFM API when the computer has libturbojpeg.so.0 with the TurboJPEG 3
 * API. The Docker image has it. Else ImageIO encodes the JPG, for example on macOS or in the Maven image of the tests.
 * Both encoders use quality 100, 4:2:0 chroma subsampling and 300 DPI, and give the same pixels. libjpeg-turbo is
 * about 6 times faster. The log tells which encoder the app uses.
 */
public final class PageImage {

    private static final Logger LOGGER = Logger.getLogger(PageImage.class.getName());

    static final int DPI = 300;

    /** libjpeg-turbo, or null when it is not available. */
    private static final TurboJpeg TURBO_JPEG = TurboJpeg.load("libturbojpeg.so.0");

    private PageImage() {
    }

    /** Writes the image of the first page of the document to the JPG file img. */
    public static void write(PDDocument document, Path img) throws IOException {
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

    /** libjpeg-turbo through the FFM API. The values of the constants are from turbojpeg.h (TurboJPEG 3 API). */
    static final class TurboJpeg {

        private static final int TJINIT_COMPRESS = 0;
        private static final int TJPARAM_QUALITY = 3;
        private static final int TJPARAM_SUBSAMP = 4;
        private static final int TJPARAM_XDENSITY = 20;
        private static final int TJPARAM_YDENSITY = 21;
        private static final int TJPARAM_DENSITYUNITS = 22;
        private static final int TJSAMP_420 = 2;
        /** 4 bytes for each pixel: blue, green, red, and a byte that the encoder does not use. */
        private static final int TJPF_BGRX = 3;
        /** A pixel of a TYPE_INT_RGB image (0x00RRGGBB) in little-endian byte order is a TJPF_BGRX pixel. */
        private static final ValueLayout.OfInt BGRX = JAVA_INT.withOrder(ByteOrder.LITTLE_ENDIAN);

        private final MethodHandle tjInit;
        private final MethodHandle tjSet;
        private final MethodHandle tjCompress;
        private final MethodHandle tjFree;
        private final MethodHandle tjDestroy;
        private final MethodHandle tjGetErrorStr;

        private TurboJpeg(String library) {
            SymbolLookup lookup = SymbolLookup.libraryLookup(library, Arena.global());
            Linker linker = Linker.nativeLinker();
            tjInit = linker.downcallHandle(lookup.findOrThrow("tj3Init"), FunctionDescriptor.of(ADDRESS, JAVA_INT));
            tjSet = linker.downcallHandle(lookup.findOrThrow("tj3Set"),
                    FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, JAVA_INT));
            tjCompress = linker.downcallHandle(lookup.findOrThrow("tj3Compress8"), FunctionDescriptor.of(JAVA_INT,
                    ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS, ADDRESS));
            tjFree = linker.downcallHandle(lookup.findOrThrow("tj3Free"), FunctionDescriptor.ofVoid(ADDRESS));
            tjDestroy = linker.downcallHandle(lookup.findOrThrow("tj3Destroy"), FunctionDescriptor.ofVoid(ADDRESS));
            tjGetErrorStr = linker.downcallHandle(lookup.findOrThrow("tj3GetErrorStr"),
                    FunctionDescriptor.of(ADDRESS, ADDRESS));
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

        /**
         * Writes the image to the JPG file img. The image is a TYPE_INT_RGB image of PDFRenderer. Each call has its own
         * encoder handle, thus the threads of the pool can encode at the same time.
         */
        void write(BufferedImage image, Path img) throws IOException {
            int width = image.getWidth();
            int height = image.getHeight();
            int[] rgb = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
            try (Arena arena = Arena.ofConfined()) {
                MemorySegment pixels = arena.allocate(BGRX, rgb.length);
                MemorySegment.copy(rgb, 0, pixels, BGRX, 0, rgb.length);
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
}
