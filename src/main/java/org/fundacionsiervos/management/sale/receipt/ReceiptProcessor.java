package org.fundacionsiervos.management.sale.receipt;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.sale.exception.SaleRuleException;
import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

/** Checks that an upload is an image or a PDF, and makes big photos smaller while keeping them readable. */
@Slf4j
@Component
public class ReceiptProcessor {
    private static final String INVALID_MESSAGE = "El comprobante debe ser una imagen (JPG, PNG o WEBP) o un PDF";
    private static final String DAMAGED_MESSAGE = "La imagen del comprobante está dañada. Tome otra foto";
    /** Longest side of a stored photo: the numbers of a bank slip are still clear. */
    static final int MAX_SIDE = 1600;
    private static final int SMALL_ENOUGH_BYTES = 300 * 1024;
    private static final float JPEG_QUALITY = 0.8f;
    /** Bigger images are stored untouched: opening them would need too much memory. */
    private static final long MAX_PIXELS_TO_DECODE = 60_000_000L;
    private static final int NORMAL_ORIENTATION = 1;

    static {
        // Finds the WEBP reader also when the application runs from a packaged jar.
        ImageIO.scanForPlugins();
    }

    public ReceiptContent process(byte[] content) {
        ReceiptType type = ReceiptType.of(content).orElseThrow(() -> new SaleRuleException(INVALID_MESSAGE));
        ReceiptContent original = new ReceiptContent(content, type.mime(), type.extension());
        return type == ReceiptType.PDF ? original : shrink(original);
    }

    private ReceiptContent shrink(ReceiptContent original) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(original.bytes()))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new SaleRuleException(DAMAGED_MESSAGE);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                boolean small = Math.max(width, height) <= MAX_SIDE && original.bytes().length <= SMALL_ENOUGH_BYTES;
                if (small || (long) width * height > MAX_PIXELS_TO_DECODE) {
                    return original;
                }
                return smaller(original, reader, Math.max(width, height));
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new SaleRuleException(DAMAGED_MESSAGE);
        }
    }

    /** The original is kept when it cannot be decoded (some printing formats) or would not get smaller. */
    private ReceiptContent smaller(ReceiptContent original, ImageReader reader, int longestSide) {
        try {
            ImageReadParam param = reader.getDefaultReadParam();
            // Skipping pixels while reading keeps the memory low for very large photos.
            int step = Math.max(1, longestSide / (MAX_SIDE * 2));
            param.setSourceSubsampling(step, step, 0, 0);
            byte[] jpeg = jpeg(upright(reader.read(0, param), orientation(original.bytes())));
            return jpeg.length < original.bytes().length
                    ? new ReceiptContent(jpeg, ReceiptType.JPEG.mime(), ReceiptType.JPEG.extension())
                    : original;
        } catch (IOException | RuntimeException e) {
            log.warn("Receipt photo kept as uploaded, it could not be made smaller: {}", e.getMessage());
            return original;
        }
    }

    /** Phones save photos sideways and note it apart (EXIF); that note is lost when saving again. */
    private int orientation(byte[] content) {
        try {
            Metadata metadata = ImageMetadataReader.readMetadata(new ByteArrayInputStream(content));
            ExifIFD0Directory exif = metadata.getFirstDirectoryOfType(ExifIFD0Directory.class);
            Integer value = exif == null ? null : exif.getInteger(ExifIFD0Directory.TAG_ORIENTATION);
            return value == null ? NORMAL_ORIENTATION : value;
        } catch (Exception e) {
            return NORMAL_ORIENTATION;
        }
    }

    /** Draws the photo at its final size, turned as it was taken, over white. */
    private BufferedImage upright(BufferedImage source, int orientation) {
        double scale = Math.min(1d, (double) MAX_SIDE / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        boolean turned = orientation >= 5 && orientation <= 8;
        BufferedImage target = new BufferedImage(turned ? height : width, turned ? width : height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, target.getWidth(), target.getHeight());
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        AffineTransform transform = switch (orientation) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, width, 0);
            case 3 -> new AffineTransform(-1, 0, 0, -1, width, height);
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, height);
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
            case 6 -> new AffineTransform(0, 1, -1, 0, height, 0);
            case 7 -> new AffineTransform(0, -1, -1, 0, height, width);
            case 8 -> new AffineTransform(0, -1, 1, 0, 0, width);
            default -> new AffineTransform();
        };
        transform.scale(scale, scale);
        graphics.drawImage(source, transform, null);
        graphics.dispose();
        return target;
    }

    private byte[] jpeg(BufferedImage image) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             ImageOutputStream output = ImageIO.createImageOutputStream(out)) {
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(JPEG_QUALITY);
            writer.setOutput(output);
            writer.write(null, new IIOImage(image, null, null), param);
            output.flush();
            return out.toByteArray();
        } finally {
            writer.dispose();
        }
    }
}
