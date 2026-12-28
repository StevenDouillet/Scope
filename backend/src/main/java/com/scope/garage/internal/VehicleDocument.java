package com.scope.garage.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Document d'un véhicule, avec une expiration et un rappel facultatifs. */
@Entity
@Table(name = "garage_documents")
class VehicleDocument {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "vehicle_id", nullable = false, updatable = false)
    private UUID vehicleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false)
    private DocumentKind kind;

    @Column(name = "title")
    private @Nullable String title;

    @Column(name = "description")
    private @Nullable String description;

    @Column(name = "issued_on")
    private @Nullable LocalDate issuedOn;

    @Column(name = "expires_on")
    private @Nullable LocalDate expiresOn;

    @Column(name = "reminder_days")
    private @Nullable Integer reminderDays;

    @Column(name = "snoozed_until")
    private @Nullable LocalDate snoozedUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** Réservé à JPA. */
    protected VehicleDocument() {
    }

    VehicleDocument(Vehicle vehicle, DocumentDraft draft, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = vehicle.getOwnerId();
        this.vehicleId = vehicle.getId();
        this.createdAt = now;
        update(draft);
    }

    void update(DocumentDraft draft) {
        this.kind = draft.kind();
        this.title = Texts.clean(draft.title());
        this.description = Texts.clean(draft.description());
        this.issuedOn = draft.issuedOn();
        this.expiresOn = draft.expiresOn();
        this.reminderDays = draft.reminderDays();
        this.snoozedUntil = null;
    }

    void snooze(@Nullable LocalDate until) {
        this.snoozedUntil = until;
    }

    UUID getId() {
        return id;
    }

    UUID getVehicleId() {
        return vehicleId;
    }

    DocumentKind getKind() {
        return kind;
    }

    @Nullable String getTitle() {
        return title;
    }

    @Nullable String getDescription() {
        return description;
    }

    @Nullable LocalDate getIssuedOn() {
        return issuedOn;
    }

    @Nullable LocalDate getExpiresOn() {
        return expiresOn;
    }

    @Nullable Integer getReminderDays() {
        return reminderDays;
    }

    @Nullable LocalDate getSnoozedUntil() {
        return snoozedUntil;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
