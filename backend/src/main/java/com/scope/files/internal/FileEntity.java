package com.scope.files.internal;

import com.scope.files.StoredFile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Description d'un fichier. Le contenu est dans {@link FileContent}, pour ne pas le charger avec les listes. */
@Entity
@Table(name = "stored_files")
class FileEntity {

    static final int MAX_NAME_LENGTH = 255;

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "name", nullable = false, updatable = false)
    private String name;

    @Column(name = "content_type", nullable = false, updatable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false, updatable = false)
    private long sizeBytes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Réservé à JPA. */
    protected FileEntity() {
    }

    FileEntity(UUID ownerId, String name, String contentType, long sizeBytes, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.name = name;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.createdAt = now;
    }

    UUID getId() {
        return id;
    }

    StoredFile describe() {
        return new StoredFile(id, name, contentType, sizeBytes);
    }
}
