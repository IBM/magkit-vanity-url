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

import com.google.zxing.BinaryBitmap;
import com.google.zxing.NotFoundException;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link QrCodeGenerator}.
 *
 * @author IBM iX
 */
class QrCodeGeneratorTest {
    private static final String URL = "https://www.example.com/vanity/url?param=äöü";

    @Test
    void pngIsDecodableAndHasRequestedSize() throws IOException, NotFoundException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        QrCodeGenerator.writePng(URL, 500, out);

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(500, image.getWidth());
        assertEquals(500, image.getHeight());
        assertEquals(URL, decode(image));
    }

    @Test
    void svgIsWellFormedAndDecodable() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        QrCodeGenerator.writeSvg(URL, out);

        Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(out.toByteArray()));
        assertEquals("svg", document.getDocumentElement().getNodeName());
        assertTrue(document.getElementsByTagName("path").getLength() > 0);

        // render the svg modules again and decode them to prove the content
        String[] viewBox = document.getDocumentElement().getAttribute("viewBox").split(" ");
        int size = Integer.parseInt(viewBox[2]);
        String path = document.getElementsByTagName("path").item(0).getAttributes().getNamedItem("d").getNodeValue();
        int scale = 8;
        BufferedImage image = new BufferedImage(size * scale, size * scale, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, size * scale, size * scale);
        graphics.setColor(Color.BLACK);
        Matcher rectangle = Pattern.compile("M(\\d+) (\\d+)h(\\d+)v1h-\\d+z").matcher(path);
        while (rectangle.find()) {
            graphics.fillRect(Integer.parseInt(rectangle.group(1)) * scale, Integer.parseInt(rectangle.group(2)) * scale, Integer.parseInt(rectangle.group(3)) * scale, scale);
        }
        graphics.dispose();

        assertEquals(URL, decode(image));
    }

    private static String decode(BufferedImage image) throws NotFoundException {
        try {
            return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)))).getText();
        } catch (com.google.zxing.ChecksumException | com.google.zxing.FormatException e) {
            throw new IllegalStateException(e);
        }
    }
}
