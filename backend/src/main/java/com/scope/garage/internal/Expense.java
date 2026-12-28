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

/** Dépense saisie à la main (assurance, accessoire…). */
@Entity
@Table(name = "garage_expenses")
class Expense {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "vehicle_id", nullable = false, updatable = false)
    private UUID vehicleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private ExpenseCategory category;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Column(name = "spent_on", nullable = false)
    private LocalDate spentOn;

    @Column(name = "supplier")
    private @Nullable String supplier;

    @Column(name = "notes")
    private @Nullable String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** Réservé à JPA. */
    protected Expense() {
    }

    Expense(Vehicle vehicle, ExpenseDraft draft, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = vehicle.getOwnerId();
        this.vehicleId = vehicle.getId();
        this.createdAt = now;
        update(draft);
    }

    void update(ExpenseDraft draft) {
        this.category = draft.category();
        this.title = Texts.require(draft.title());
        this.amount = draft.amount();
        this.spentOn = draft.spentOn();
        this.supplier = Texts.clean(draft.supplier());
        this.notes = Texts.clean(draft.notes());
    }

    UUID getId() {
        return id;
    }

    UUID getVehicleId() {
        return vehicleId;
    }

    ExpenseCategory getCategory() {
        return category;
    }

    String getTitle() {
        return title;
    }

    BigDecimal getAmount() {
        return amount;
    }

    LocalDate getSpentOn() {
        return spentOn;
    }

    @Nullable String getSupplier() {
        return supplier;
    }

    @Nullable String getNotes() {
        return notes;
    }
}
