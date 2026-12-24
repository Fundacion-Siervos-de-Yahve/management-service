package org.fundacionsiervos.management.sale.receipt;

import org.fundacionsiervos.management.sale.exception.SaleRuleException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class ReceiptProcessorTest {
    private static final int SIDEWAYS_CLOCKWISE = 6;

    private final ReceiptProcessor processor = new ReceiptProcessor();

    /** A noisy picture, as heavy as a photo, with a red left half. */
    private static byte[] photo(int width, int height, String format) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Random random = new Random(1);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                image.setRGB(x, y, x < width / 2 ? 0xC00000 + random.nextInt(0x30) : random.nextInt(0x40) << 8);
            }
        }
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.drawString("Comprobante 123456", 10, 20);
        graphics.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, format, out);
        return out.toByteArray();
    }

    /** Adds the note a phone writes to say how the photo has to be turned. */
    private static byte[] withOrientation(byte[] jpeg, int orientation) {
        ByteBuffer exif = ByteBuffer.allocate(36);
        exif.put((byte) 0xFF).put((byte) 0xE1).putShort((short) 34).put(new byte[]{'E', 'x', 'i', 'f', 0, 0});
        exif.put(new byte[]{'M', 'M'}).putShort((short) 42).putInt(8).putShort((short) 1);
        exif.putShort((short) 0x0112).putShort((short) 3).putInt(1).putShort((short) orientation).putShort((short) 0).putInt(0);
        ByteBuffer result = ByteBuffer.allocate(jpeg.length + exif.capacity());
        result.put(jpeg, 0, 2).put(exif.array()).put(jpeg, 2, jpeg.length - 2);
        return result.array();
    }

    private static BufferedImage open(ReceiptContent content) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(content.bytes()));
    }

    @Test
    void aBigPhotoBecomesASmallerJpeg() throws IOException {
        byte[] original = photo(3000, 2000, "png");

        ReceiptContent stored = processor.process(original);

        assertEquals("image/jpeg", stored.type());
        assertEquals("jpg", stored.extension());
        assertEquals(ReceiptProcessor.MAX_SIDE, open(stored).getWidth());
        assertTrue(stored.bytes().length < original.length);
    }

    @Test
    void aSidewaysPhonePhotoIsStoredUpright() throws IOException {
        ReceiptContent stored = processor.process(withOrientation(photo(3000, 2000, "jpeg"), SIDEWAYS_CLOCKWISE));

        BufferedImage image = open(stored);
        assertEquals(ReceiptProcessor.MAX_SIDE, image.getHeight());
        assertTrue(image.getWidth() < image.getHeight());
        // Turning clockwise takes the red left half to the top.
        assertTrue(new Color(image.getRGB(image.getWidth() / 2, 100)).getRed() > 150);
        assertTrue(new Color(image.getRGB(image.getWidth() / 2, image.getHeight() - 100)).getRed() < 80);
    }

    @Test
    void aSmallImageAndAPdfAreKeptAsUploaded() throws IOException {
        byte[] small = photo(200, 100, "png");
        byte[] pdf = "%PDF-1.7 content".getBytes();

        assertArrayEquals(small, processor.process(small).bytes());
        assertArrayEquals(pdf, processor.process(pdf).bytes());
        assertEquals("application/pdf", processor.process(pdf).type());
    }

    @Test
    void anythingElseIsRejectedWhateverItsName() {
        assertThrows(SaleRuleException.class, () -> processor.process("<html></html>".getBytes()));
        assertThrows(SaleRuleException.class, () -> processor.process(new byte[0]));
        // Starts like a PNG but there is no image inside.
        assertThrows(SaleRuleException.class, () -> processor.process(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1}));
    }
}
