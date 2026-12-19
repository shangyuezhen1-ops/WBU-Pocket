package io.github.wbupocket;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.util.Collections;

/** No I/O, no logging, no decoder that follows URLs. */
final class Decoder {
    private static String once(byte[] gray, int w, int h, boolean global) {
        PlanarYUVLuminanceSource src = new PlanarYUVLuminanceSource(gray,w,h,0,0,w,h,false);
        QRCodeReader reader = new QRCodeReader();
        try {
            return reader.decode(new BinaryBitmap(global ? new GlobalHistogramBinarizer(src)
                : new HybridBinarizer(src)), Collections.singletonMap(DecodeHintType.TRY_HARDER, true)).getText();
        } catch (ReaderException | IllegalArgumentException ignored) {
            return null;
        }
    }

    // Retry with a few aspect ratios for glossy, obliquely photographed labels.
    static String read(byte[] gray, int width, int height, boolean still) {
        if (width < 48 || height < 48 || (long)width * height > gray.length) return null;
        int limit = Math.max(width, height);
        int stride = Math.max(1, (limit + (still ? 1440 : 1280) - 1) / (still ? 1440 : 1280));
        int lastStride = still ? Math.max(stride + 2, Math.min(10, limit / 480)) : stride;
        for (int step = stride; step <= lastStride; step++) {
            for (int sy : (still ? new int[]{10,12,14,8,9,11,13} : new int[]{10,12,8})) {
                int w = width / step, h = height * sy / (step * 10);
                if (w < 48 || h < 48) continue;
                byte[] input = gray;
                if (step != 1 || sy != 10) {
                    input = new byte[w * h];
                    for (int y=0;y<h;y++) {
                        int row = (y * step * 10 / sy) * width;
                        for (int x=0;x<w;x++) input[y*w+x] = gray[row + x * step];
                    }
                }
                String result = once(input, w, h, false);
                if (result == null && (still || sy == 10)) result = once(input, w, h, true);
                if (result != null) return result;
                if (Thread.currentThread().isInterrupted()) return null;
            }
        }
        return null;
    }

    static byte luminance(int pixel) {
        return (byte)((((pixel >> 16) & 255) + 2 * ((pixel >> 8) & 255) + (pixel & 255)) >> 2);
    }
    private Decoder() {}
}
