package org.fundacionsiervos.management.sale.receipt;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/** The kinds of receipt accepted, recognised by the first bytes of the file and not by what the browser says. */
enum ReceiptType {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp"),
    PDF("application/pdf", "pdf");

    private static final byte[] JPEG_START = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_START = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] PDF_START = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WEBP_MARK = "WEBP".getBytes(StandardCharsets.US_ASCII);
    /** "WEBP" comes after "RIFF" and four bytes with the size. */
    private static final int WEBP_MARK_OFFSET = 8;

    private final String mime;
    private final String extension;

    ReceiptType(String mime, String extension) {
        this.mime = mime;
        this.extension = extension;
    }

    String mime() {
        return mime;
    }

    String extension() {
        return extension;
    }

    static Optional<ReceiptType> of(byte[] content) {
        if (startsWith(content, 0, JPEG_START)) {
            return Optional.of(JPEG);
        }
        if (startsWith(content, 0, PNG_START)) {
            return Optional.of(PNG);
        }
        if (startsWith(content, 0, PDF_START)) {
            return Optional.of(PDF);
        }
        if (startsWith(content, 0, RIFF) && startsWith(content, WEBP_MARK_OFFSET, WEBP_MARK)) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    private static boolean startsWith(byte[] content, int offset, byte[] mark) {
        return content.length >= offset + mark.length
                && Arrays.equals(content, offset, offset + mark.length, mark, 0, mark.length);
    }
}
