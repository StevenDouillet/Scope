package com.scope.calendar.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Persistable;

/** Calendrier externe suivi par un utilisateur. Son adresse est un secret : elle ne sort pas du module. */
@Entity
@Table(name = "calendar_sources")
class CalendarSource implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "name", nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "color", nullable = false)
    private CalendarColor color;

    @Column(name = "visible", nullable = false)
    private boolean visible;

    @Column(name = "url", nullable = false, updatable = false)
    private String url;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "synced_at", nullable = false)
    private Instant syncedAt;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "failure")
    private @Nullable FeedFailure failure;

    @Transient
    private boolean stored;

    /** Réservé à JPA. */
    protected CalendarSource() {
    }

    CalendarSource(UUID ownerId, String name, CalendarColor color, URI url, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.name = name.strip();
        this.color = color;
        this.visible = true;
        this.url = url.toString();
        this.createdAt = now;
        this.syncedAt = now;
        this.attemptedAt = now;
    }

    void update(String newName, CalendarColor newColor, boolean nowVisible) {
        this.name = newName.strip();
        this.color = newColor;
        this.visible = nowVisible;
    }

    void succeeded(Instant now) {
        this.syncedAt = now;
        this.attemptedAt = now;
        this.failure = null;
    }

    /** Lecture ratée : les derniers événements connus restent affichés. */
    void failed(FeedFailure reason, Instant now) {
        this.attemptedAt = now;
        this.failure = reason;
    }

    @PostLoad
    @PostPersist
    void markStored() {
        this.stored = true;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return !stored;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    String getName() {
        return name;
    }

    CalendarColor getColor() {
        return color;
    }

    boolean isVisible() {
        return visible;
    }

    URI getUrl() {
        return URI.create(url);
    }

    Instant getSyncedAt() {
        return syncedAt;
    }

    Instant getAttemptedAt() {
        return attemptedAt;
    }

    @Nullable FeedFailure getFailure() {
        return failure;
    }
}
