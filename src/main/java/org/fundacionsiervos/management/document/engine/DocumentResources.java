package org.fundacionsiervos.management.document.engine;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Objects;

/** Files bundled with the application for the documents. */
final class DocumentResources {
    private static final String ROOT = "/documents/";

    private DocumentResources() {}

    static InputStream open(String name) {
        return Objects.requireNonNull(DocumentResources.class.getResourceAsStream(ROOT + name), "Missing resource " + name);
    }

    static byte[] logo() {
        try (InputStream in = open("logo.png")) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
