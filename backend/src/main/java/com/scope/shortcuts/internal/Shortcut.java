package com.scope.shortcuts.internal;

import com.scope.shared.WebUrls;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** Raccourci vers un site, à une position donnée dans la liste de l'utilisateur. */
@Entity
@Table(name = "shortcuts")
class Shortcut {

    static final int MAX_NAME_LENGTH = 100;
    static final int MAX_URL_LENGTH = 2048;

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "url", nullable = false)
    private String url;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** Réservé à JPA. */
    protected Shortcut() {
    }

    private Shortcut(UUID ownerId, String name, String url, int position, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.name = name;
        this.url = url;
        this.position = position;
        this.createdAt = now;
    }

    /**
     * Crée un raccourci.
     *
     * @param ownerId propriétaire
     * @param name nom affiché, obligatoire
     * @param url adresse, complétée en {@code https://} si besoin ; http(s) seulement
     * @param position place dans la liste
     * @param now instant de création
     * @return le raccourci
     * @throws IllegalArgumentException si le nom est vide ou l'adresse invalide
     */
    static Shortcut create(UUID ownerId, String name, String url, int position, Instant now) {
        var trimmedName = name.strip();
        if (trimmedName.isEmpty() || trimmedName.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Nom vide ou trop long");
        }
        var normalizedUrl = WebUrls.normalize(url);
        if (normalizedUrl.isEmpty() || normalizedUrl.length() > MAX_URL_LENGTH) {
            throw new IllegalArgumentException("Adresse vide ou trop longue");
        }
        return new Shortcut(ownerId, trimmedName, normalizedUrl, position, now);
    }

    UUID getId() {
        return id;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    String getName() {
        return name;
    }

    String getUrl() {
        return url;
    }

    int getPosition() {
        return position;
    }

    void moveTo(int newPosition) {
        this.position = newPosition;
    }
}
