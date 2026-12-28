package com.scope.garage.internal;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Véhicule du garage, avec son kilométrage actuel et les suivis activés. */
@Entity
@Table(name = "garage_vehicles")
class Vehicle {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Embedded
    private VehicleIdentity identity;

    @Embedded
    private @Nullable VehicleSpecs specs;

    @Embedded
    private @Nullable VehicleFinance finance;

    /** Kilométrage actuel : dernier relevé, ou valeur plus élevée lue lors d'un entretien. */
    @Column(name = "mileage_km")
    private @Nullable Integer mileageKm;

    @Enumerated(EnumType.STRING)
    @Column(name = "usage_profile", nullable = false)
    private VehicleUsage usage;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_condition", nullable = false)
    private VehicleCondition condition;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "garage_vehicle_features", joinColumns = @JoinColumn(name = "vehicle_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "feature", nullable = false)
    private Set<VehicleFeature> features = EnumSet.noneOf(VehicleFeature.class);

    @Column(name = "notes")
    private @Nullable String notes;

    @Column(name = "archived", nullable = false)
    private boolean archived;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** Réservé à JPA. */
    protected Vehicle() {
    }

    /**
     * @param ownerId propriétaire, tiré du jeton
     * @param sheet fiche saisie
     * @param now instant de création
     */
    Vehicle(UUID ownerId, VehicleSheet sheet, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.createdAt = now;
        update(sheet, now);
    }

    /**
     * Remplace la fiche. Le kilométrage n'en fait pas partie : il passe par
     * {@link #setMileage} ou {@link #raiseMileage}.
     */
    void update(VehicleSheet sheet, Instant now) {
        this.identity = sheet.identity().cleaned();
        this.specs = sheet.specs();
        this.finance = sheet.finance();
        this.usage = sheet.usage();
        this.condition = sheet.condition() == null ? VehicleCondition.RUNNING : sheet.condition();
        var wanted = sheet.features() == null ? usage.defaultFeatures() : sheet.features();
        this.features.retainAll(wanted);
        this.features.addAll(wanted);
        this.notes = Texts.clean(sheet.notes());
        this.updatedAt = now;
    }

    /** Relevé explicite : remplace le kilométrage, même par une valeur plus basse (correction). */
    void setMileage(int readKm, Instant now) {
        this.mileageKm = readKm;
        this.updatedAt = now;
    }

    /** Kilométrage lu lors d'un entretien : il ne fait qu'avancer. */
    void raiseMileage(@Nullable Integer readKm, Instant now) {
        if (readKm != null && (mileageKm == null || readKm > mileageKm)) {
            setMileage(readKm, now);
        }
    }

    void setArchived(boolean nowArchived, Instant now) {
        this.archived = nowArchived;
        this.updatedAt = now;
    }

    UUID getId() {
        return id;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    VehicleIdentity getIdentity() {
        return identity;
    }

    VehicleSpecs getSpecs() {
        return specs == null ? VehicleSpecs.NONE : specs;
    }

    VehicleFinance getFinance() {
        return finance == null ? VehicleFinance.NONE : finance;
    }

    @Nullable Integer getMileageKm() {
        return mileageKm;
    }

    /** Kilométrage, seulement si ce suivi est activé. */
    @Nullable Integer trackedMileageKm() {
        return tracks(VehicleFeature.MILEAGE) ? mileageKm : null;
    }

    VehicleUsage getUsage() {
        return usage;
    }

    VehicleCondition getCondition() {
        return condition;
    }

    Set<VehicleFeature> getFeatures() {
        return Set.copyOf(features);
    }

    boolean tracks(VehicleFeature feature) {
        return features.contains(feature);
    }

    @Nullable String getNotes() {
        return notes;
    }

    boolean isArchived() {
        return archived;
    }

    boolean isSold() {
        return getFinance().soldOn() != null;
    }

    /** Vrai si le véhicule peut produire des alertes : ni vendu, ni archivé. */
    boolean isInUse() {
        return !archived && !isSold();
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
