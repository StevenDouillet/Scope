package com.scope.files.internal;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Types acceptés, reconnus à leurs premiers octets : le type annoncé par le client n'est pas
 * fiable. Aucun format à contenu actif (HTML, SVG) n'est accepté.
 */
enum FileType {
    PDF("application/pdf", "%PDF-", 0),
    PNG("image/png", "\u0089PNG\r\n\u001a\n", 0),
    JPEG("image/jpeg", "\u00ff\u00d8\u00ff", 0),
    WEBP("image/webp", "WEBP", 8);

    private final String contentType;
    private final byte[] signature;
    private final int offset;

    FileType(String contentType, String signature, int offset) {
        this.contentType = contentType;
        this.signature = signature.getBytes(StandardCharsets.ISO_8859_1);
        this.offset = offset;
    }

    String contentType() {
        return contentType;
    }

    /** Type d'un contenu, absent s'il n'est pas accepté. */
    static Optional<FileType> detect(byte[] content) {
        return Stream.of(values()).filter(type -> type.matches(content)).findFirst();
    }

    private boolean matches(byte[] content) {
        if (content.length < offset + signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (content[offset + i] != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
