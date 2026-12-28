package com.scope.garage.internal;

import com.scope.shared.WebUrls;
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

/** Amélioration, de la simple idée au projet réalisé. Réalisée, son coût réel compte dans les dépenses. */
@Entity
@Table(name = "garage_upgrades")
class Upgrade {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "vehicle_id", nullable = false, updatable = false)
    private UUID vehicleId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description")
    private @Nullable String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private UpgradeCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false)
    private UpgradePriority priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UpgradeStatus status;

    @Column(name = "estimated_cost")
    private @Nullable BigDecimal estimatedCost;

    @Column(name = "actual_cost")
    private @Nullable BigDecimal actualCost;

    @Column(name = "supplier")
    private @Nullable String supplier;

    @Column(name = "part_reference")
    private @Nullable String partReference;

    @Column(name = "product_url")
    private @Nullable String productUrl;

    @Column(name = "notes")
    private @Nullable String notes;

    @Column(name = "done_on")
    private @Nullable LocalDate doneOn;

    /** Rang dans la colonne du kanban, à partir de 1 ; 0 = pas encore placée, en tête. */
    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** Réservé à JPA. */
    protected Upgrade() {
    }

    Upgrade(Vehicle vehicle, UpgradeDraft draft, LocalDate today, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = vehicle.getOwnerId();
        this.vehicleId = vehicle.getId();
        this.createdAt = now;
        update(draft, today);
    }

    /**
     * Remplace le contenu.
     *
     * @param today date de réalisation retenue si l'amélioration est réalisée sans date
     */
    void update(UpgradeDraft draft, LocalDate today) {
        this.title = Texts.require(draft.title());
        this.description = Texts.clean(draft.description());
        this.category = draft.category() == null ? UpgradeCategory.OTHER : draft.category();
        this.priority = draft.priority() == null ? UpgradePriority.MEDIUM : draft.priority();
        this.estimatedCost = draft.estimatedCost();
        this.actualCost = draft.actualCost();
        this.supplier = Texts.clean(draft.supplier());
        this.partReference = Texts.clean(draft.partReference());
        var url = Texts.clean(draft.productUrl());
        this.productUrl = url == null ? null : WebUrls.normalize(url);
        this.notes = Texts.clean(draft.notes());
        this.doneOn = draft.doneOn();
        changeStatus(draft.status(), today);
    }

    /** Change de colonne ; la date de réalisation n'existe que pour une amélioration réalisée. */
    void changeStatus(UpgradeStatus newStatus, LocalDate today) {
        if (newStatus != status) {
            this.position = 0;
        }
        this.status = newStatus;
        if (newStatus != UpgradeStatus.DONE) {
            this.doneOn = null;
        } else if (doneOn == null) {
            this.doneOn = today;
        }
    }

    void placeAt(int newPosition) {
        this.position = newPosition;
    }

    UUID getId() {
        return id;
    }

    UUID getVehicleId() {
        return vehicleId;
    }

    String getTitle() {
        return title;
    }

    @Nullable String getDescription() {
        return description;
    }

    UpgradeCategory getCategory() {
        return category;
    }

    UpgradePriority getPriority() {
        return priority;
    }

    UpgradeStatus getStatus() {
        return status;
    }

    @Nullable BigDecimal getEstimatedCost() {
        return estimatedCost;
    }

    @Nullable BigDecimal getActualCost() {
        return actualCost;
    }

    @Nullable String getSupplier() {
        return supplier;
    }

    @Nullable String getPartReference() {
        return partReference;
    }

    @Nullable String getProductUrl() {
        return productUrl;
    }

    @Nullable String getNotes() {
        return notes;
    }

    @Nullable LocalDate getDoneOn() {
        return doneOn;
    }

    int getPosition() {
        return position;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
