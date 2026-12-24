package org.fundacionsiervos.management.sale.receipt;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps receipt files in a folder, one subfolder per year. Names are generated, so nothing a person types
 * reaches the file system, and files are never overwritten or deleted.
 */
@Slf4j
@Component
public class ReceiptStorage {
    private final Path root;
    private final Clock clock;

    public ReceiptStorage(@Value("${app.receipts.dir}") String directory, Clock clock) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
        this.clock = clock;
        try {
            Files.createDirectories(root);
            if (!Files.isWritable(root)) {
                log.error("The receipts folder cannot be written: {}", root);
            }
        } catch (IOException e) {
            log.error("The receipts folder cannot be created: {}", root, e);
        }
        log.info("Receipts folder: {}", root);
    }

    /** Saves the file and returns its name inside the folder. */
    public String save(ReceiptContent content) {
        String name = LocalDate.now(clock).getYear() + "/" + UUID.randomUUID() + "." + content.extension();
        Path target = resolve(name);
        // Written aside and then moved, so a backup never copies a half written file.
        Path partial = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.createDirectories(target.getParent());
            try (FileChannel channel = FileChannel.open(partial, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                ByteBuffer buffer = ByteBuffer.wrap(content.bytes());
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
                channel.force(true);
            }
            Files.move(partial, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the receipt in " + root, e);
        }
        return name;
    }

    public Optional<byte[]> read(String name) {
        try {
            return Optional.of(Files.readAllBytes(resolve(name)));
        } catch (NoSuchFileException e) {
            log.error("Receipt file is missing: {}", name);
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path resolve(String name) {
        Path path = root.resolve(name).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Receipt outside its folder: " + name);
        }
        return path;
    }
}
