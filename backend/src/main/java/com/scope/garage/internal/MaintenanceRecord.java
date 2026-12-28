package com.scope.garage.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Entretien réalisé. Son coût total est lu directement par le suivi des dépenses. */
@Entity
@Table(name = "garage_maintenance")
class MaintenanceRecord {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "vehicle_id", nullable = false, updatable = false)
    private UUID vehicleId;

    @Column(name = "schedule_id", updatable = false)
    private @Nullable UUID scheduleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private MaintenanceType type;

    @Column(name = "title")
    private @Nullable String title;

    @Column(name = "description")
    private @Nullable String description;

    @Column(name = "done_on", nullable = false)
    private LocalDate doneOn;

    @Column(name = "mileage_km")
    private @Nullable Integer mileageKm;

    @Column(name = "self_made", nullable = false)
    private boolean selfMade;

    @Column(name = "provider")
    private @Nullable String provider;

    @Column(name = "parts")
    private @Nullable String parts;

    @Column(name = "parts_cost")
    private @Nullable BigDecimal partsCost;

    @Column(name = "labor_cost")
    private @Nullable BigDecimal laborCost;

    @Column(name = "total_cost")
    private @Nullable BigDecimal totalCost;

    @Column(name = "notes")
    private @Nullable String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** Réservé à JPA. */
    protected MaintenanceRecord() {
    }

    /**
     * @param vehicle véhicule entretenu
     * @param scheduleId échéance réalisée, s'il y en a une
     */
    MaintenanceRecord(Vehicle vehicle, @Nullable UUID scheduleId, MaintenanceDraft draft, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = vehicle.getOwnerId();
        this.vehicleId = vehicle.getId();
        this.scheduleId = scheduleId;
        this.createdAt = now;
        update(draft);
    }

    void update(MaintenanceDraft draft) {
        this.type = draft.type();
        this.title = Texts.clean(draft.title());
        this.description = Texts.clean(draft.description());
        this.doneOn = draft.doneOn();
        this.mileageKm = draft.mileageKm();
        this.selfMade = draft.selfMade();
        this.provider = Texts.clean(draft.provider());
        this.parts = Texts.clean(draft.parts());
        this.partsCost = draft.partsCost();
        this.laborCost = draft.laborCost();
        this.totalCost = draft.totalCost() != null ? draft.totalCost() : sum(draft.partsCost(), draft.laborCost());
        this.notes = Texts.clean(draft.notes());
    }

    /** Pièces + main-d'œuvre quand le total n'est pas saisi. */
    private static @Nullable BigDecimal sum(@Nullable BigDecimal parts, @Nullable BigDecimal labor) {
        if (parts == null) {
            return labor;
        }
        return labor == null ? parts : parts.add(labor);
    }

    UUID getId() {
        return id;
    }

    UUID getVehicleId() {
        return vehicleId;
    }

    @Nullable UUID getScheduleId() {
        return scheduleId;
    }

    MaintenanceType getType() {
        return type;
    }

    @Nullable String getTitle() {
        return title;
    }

    @Nullable String getDescription() {
        return description;
    }

    LocalDate getDoneOn() {
        return doneOn;
    }

    @Nullable Integer getMileageKm() {
        return mileageKm;
    }

    boolean isSelfMade() {
        return selfMade;
    }

    @Nullable String getProvider() {
        return provider;
    }

    @Nullable String getParts() {
        return parts;
    }

    @Nullable BigDecimal getPartsCost() {
        return partsCost;
    }

    @Nullable BigDecimal getLaborCost() {
        return laborCost;
    }

    @Nullable BigDecimal getTotalCost() {
        return totalCost;
    }

    @Nullable String getNotes() {
        return notes;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
