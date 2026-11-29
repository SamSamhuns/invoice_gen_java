package com.ssdgen.generator.documents.data.helper;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.ssdgen.generator.documents.data.model.InvoiceNumber;
import org.junit.Test;

import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * Makes the EAN-13 check digit (InvoiceNumber), draws the barcodes with HelperImage and reads them with ZXing.
 */
public class HelperImageBarcodeTest {

    // 12 random digits, and the 13 digits with the check digit. The model, the barcode and the annotations use the
    // 13 digits (ANN-6). There is one code for each first digit, because the first digit sets the bar pattern of the
    // left half.
    private static final String[][] CODES = {
            {"000000000000", "0000000000000"},
            {"123456789012", "1234567890128"},
            {"252601815908", "2526018159083"},
            {"330166131860", "3301661318600"},
            {"400638133393", "4006381333931"},
            {"590123412345", "5901234123457"},
            {"691390996030", "6913909960303"},
            {"782462819482", "7824628194827"},
            {"819935181909", "8199351819095"},
            {"999999999999", "9999999999994"},
    };

    @Test
    public void checkDigitIsTheEan13CheckDigit() {
        for (String[] code : CODES) {
            assertEquals(code[0], code[1], InvoiceNumber.withEan13CheckDigit(code[0]));
        }
    }

    @Test
    public void barcodeReadsAsTheThirteenDigits() throws Exception {
        for (String[] code : CODES) {
            assertEquals(code[1], decode(HelperImage.generateEAN13BarcodeImage(code[1])));
        }
    }

    @Test
    public void imageHasTheSizeThatTheLayoutsExpect() {
        // The layouts use the pixel size of the image to set the size and position of the barcode.
        // For example, AmazonLayout makes it 72 px shorter.
        BufferedImage image = HelperImage.generateEAN13BarcodeImage("4006381333931");
        assertEquals(238, image.getWidth());
        assertEquals(112, image.getHeight());
        assertEquals(BufferedImage.TYPE_BYTE_BINARY, image.getType());
    }

    private static String decode(BufferedImage image) throws Exception {
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.EAN_13));
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
        Result result = new MultiFormatReader().decode(bitmap, hints);
        assertEquals(BarcodeFormat.EAN_13, result.getBarcodeFormat());
        return result.getText();
    }
}
