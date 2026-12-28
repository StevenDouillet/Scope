package com.scope.files.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Contenu d'un fichier, lu seulement au téléchargement. Supprimé avec sa description. */
@Entity
@Table(name = "stored_file_contents")
class FileContent {

    @Id
    @Column(name = "file_id")
    private UUID fileId;

    @Column(name = "content", nullable = false, updatable = false)
    private byte[] content;

    /** Réservé à JPA. */
    protected FileContent() {
    }

    FileContent(UUID fileId, byte[] content) {
        this.fileId = fileId;
        this.content = content;
    }

    byte[] getContent() {
        return content;
    }
}
