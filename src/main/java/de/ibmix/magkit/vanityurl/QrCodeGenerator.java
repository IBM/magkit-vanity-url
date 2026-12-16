package de.ibmix.magkit.vanityurl;

/*-
 * #%L
 * magkit-vanity-url Magnolia Module
 * %%
 * Copyright (C) 2013 - 2024 IBM iX
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.io.IOException;
import java.io.OutputStream;
import java.util.EnumMap;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Generates QR codes as PNG or SVG images using ZXing (and Batik for SVG).
 *
 * @author IBM iX
 */
public final class QrCodeGenerator {
    private static final int QUIET_ZONE = 4;
    private static final String SVG_QR_CODE_FORMAT = """
        <?xml version="1.0" encoding="UTF-8"?>
        <svg xmlns="http://www.w3.org/2000/svg" version="1.1" viewBox="0 0 %d %d" width="150" height="150" shape-rendering="crispEdges">
            <rect width="%d" height="%d" fill="#ffffff" />
            <path fill="#000000" d="%s" />
        </svg>
        """;

    private QrCodeGenerator() {
    }

    /**
     * Writes the content as QR code PNG image.
     *
     * @param content the text to encode
     * @param size    width and height of the image in pixels
     * @param out     the target stream
     * @throws IOException if encoding or writing fails
     */
    public static void writePng(String content, int size, OutputStream out) throws IOException {
        BitMatrix matrix = encode(content, size, size);
        MatrixToImageWriter.writeToStream(matrix, "PNG", out);
    }

    /**
     * Writes the content as scalable QR code SVG image.
     *
     * @param content the text to encode
     * @param out     the target stream
     * @throws IOException if encoding or writing fails
     */
    public static void writeSvg(String content, OutputStream out) throws IOException {
        // width and height of 0 returns the smallest possible matrix (modules only) including the quiet zone
        BitMatrix matrix = encode(content, 0, 0);
        out.write(toSvg(matrix).getBytes(UTF_8));
    }

    private static String toSvg(BitMatrix matrix) {
        int width = matrix.getWidth();
        int height = matrix.getHeight();

        StringBuilder matrixPath = new StringBuilder();
        for (int y = 0; y < height; y++) {
            int x = 0;
            while (x < width) {
                if (matrix.get(x, y)) {
                    // merge horizontally adjacent dark modules into one rectangle
                    int start = x;
                    while (x < width && matrix.get(x, y)) {
                        x++;
                    }
                    int length = x - start;
                    matrixPath.append('M').append(start).append(' ').append(y).append('h').append(length).append("v1h-").append(length).append('z');
                } else {
                    x++;
                }
            }
        }

        return String.format(SVG_QR_CODE_FORMAT, width, height, width, height, matrixPath);
    }

    private static BitMatrix encode(String content, int width, int height) throws IOException {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, UTF_8.name());
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.L);
        hints.put(EncodeHintType.MARGIN, QrCodeGenerator.QUIET_ZONE);
        try {
            return new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, width, height, hints);
        } catch (WriterException e) {
            throw new IOException("Could not encode QR code.", e);
        }
    }
}
