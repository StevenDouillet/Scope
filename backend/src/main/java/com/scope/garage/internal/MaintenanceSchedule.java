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

/**
 * Échéance d'un véhicule : entretien prévu une fois, règle de récurrence ou rappel.
 *
 * <p>Récurrente, elle se recalcule à chaque réalisation : dernière fois + périodicité. Avec
 * plusieurs critères, le premier atteint déclenche l'échéance.</p>
 */
@Entity
@Table(name = "garage_schedules")
class MaintenanceSchedule {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "vehicle_id", nullable = false, updatable = false)
    private UUID vehicleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private MaintenanceType type;

    @Column(name = "title")
    private @Nullable String title;

    @Column(name = "description")
    private @Nullable String description;

    @Column(name = "interval_months")
    private @Nullable Integer intervalMonths;

    @Column(name = "interval_km")
    private @Nullable Integer intervalKm;

    @Column(name = "last_on")
    private @Nullable LocalDate lastOn;

    @Column(name = "last_km")
    private @Nullable Integer lastKm;

    @Column(name = "due_on")
    private @Nullable LocalDate dueOn;

    @Column(name = "due_km")
    private @Nullable Integer dueKm;

    @Column(name = "lead_days", nullable = false)
    private int leadDays;

    @Column(name = "lead_km", nullable = false)
    private int leadKm;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "completed", nullable = false)
    private boolean completed;

    @Column(name = "snoozed_until")
    private @Nullable LocalDate snoozedUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** Réservé à JPA. */
    protected MaintenanceSchedule() {
    }

    /**
     * @param vehicle véhicule concerné
     * @param draft échéance saisie
     * @param today date de départ d'une récurrence sans « dernière fois »
     * @param now instant de création
     */
    MaintenanceSchedule(Vehicle vehicle, ScheduleDraft draft, LocalDate today, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = vehicle.getOwnerId();
        this.vehicleId = vehicle.getId();
        this.active = true;
        this.createdAt = now;
        update(vehicle, draft, today);
    }

    /**
     * Remplace le contenu de l'échéance et recalcule sa prochaine date.
     *
     * @throws IllegalArgumentException si aucun critère n'est renseigné
     */
    void update(Vehicle vehicle, ScheduleDraft draft, LocalDate today) {
        var recurring = draft.intervalMonths() != null || draft.intervalKm() != null;
        if (!recurring && draft.dueOn() == null && draft.dueKm() == null) {
            throw new IllegalArgumentException("Une échéance a besoin d'au moins un critère");
        }
        this.type = draft.type();
        this.title = Texts.clean(draft.title());
        this.description = Texts.clean(draft.description());
        this.intervalMonths = draft.intervalMonths();
        this.intervalKm = draft.intervalKm();
        this.leadDays = draft.leadDays() == null ? ScheduleDraft.DEFAULT_LEAD_DAYS : draft.leadDays();
        this.leadKm = draft.leadKm() == null ? ScheduleDraft.DEFAULT_LEAD_KM : draft.leadKm();
        this.snoozedUntil = null;
        if (recurring) {
            this.lastOn = draft.lastOn() == null ? today : draft.lastOn();
            this.lastKm = draft.lastKm() == null ? vehicle.getMileageKm() : draft.lastKm();
            computeNextDue();
        } else {
            this.lastOn = null;
            this.lastKm = null;
            this.dueOn = draft.dueOn();
            this.dueKm = draft.dueKm();
        }
    }

    /**
     * Enregistre une réalisation : l'échéance repart pour un tour, ou se termine si elle
     * n'est pas récurrente. Un report en cours est levé.
     *
     * @param doneOn date de réalisation
     * @param atKm kilométrage à ce moment, ou à défaut celui du véhicule
     */
    void complete(LocalDate doneOn, @Nullable Integer atKm) {
        this.snoozedUntil = null;
        if (isRecurring()) {
            this.lastOn = doneOn;
            this.lastKm = atKm;
            computeNextDue();
        } else {
            this.completed = true;
        }
    }

    /** Rouvre une échéance unique dont l'entretien a été supprimé. */
    void reopen() {
        this.completed = false;
    }

    private void computeNextDue() {
        this.dueOn = intervalMonths == null || lastOn == null ? null : lastOn.plusMonths(intervalMonths);
        this.dueKm = intervalKm == null ? null : intervalKm + (lastKm == null ? 0 : lastKm);
    }

    void snooze(@Nullable LocalDate until) {
        this.snoozedUntil = until;
    }

    void setActive(boolean nowActive) {
        this.active = nowActive;
    }

    boolean isRecurring() {
        return intervalMonths != null || intervalKm != null;
    }

    /** Vrai si l'échéance est encore à surveiller. */
    boolean isWatched() {
        return active && !completed;
    }

    UUID getId() {
        return id;
    }

    UUID getVehicleId() {
        return vehicleId;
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

    @Nullable Integer getIntervalMonths() {
        return intervalMonths;
    }

    @Nullable Integer getIntervalKm() {
        return intervalKm;
    }

    @Nullable LocalDate getLastOn() {
        return lastOn;
    }

    @Nullable Integer getLastKm() {
        return lastKm;
    }

    @Nullable LocalDate getDueOn() {
        return dueOn;
    }

    @Nullable Integer getDueKm() {
        return dueKm;
    }

    int getLeadDays() {
        return leadDays;
    }

    int getLeadKm() {
        return leadKm;
    }

    boolean isActive() {
        return active;
    }

    boolean isCompleted() {
        return completed;
    }

    @Nullable LocalDate getSnoozedUntil() {
        return snoozedUntil;
    }
}
