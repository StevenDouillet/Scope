package com.scope.garage.internal;

import com.scope.files.StoredFile;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Améliorations d'un véhicule. */
@Service
class UpgradeService {

    private final UpgradeRepository upgrades;
    private final VehicleRepository vehicles;
    private final AttachmentService attachments;
    private final Clock clock;

    UpgradeService(UpgradeRepository upgrades, VehicleRepository vehicles, AttachmentService attachments,
            Clock clock) {
        this.upgrades = upgrades;
        this.vehicles = vehicles;
        this.attachments = attachments;
        this.clock = clock;
    }

    /** Amélioration et ses photos. */
    @Schema(description = "Amélioration d'un véhicule")
    record UpgradeView(
            UUID id,
            UUID vehicleId,
            String title,
            @Nullable String description,
            UpgradeCategory category,
            UpgradePriority priority,
            UpgradeStatus status,
            @Nullable BigDecimal estimatedCost,
            @Nullable BigDecimal actualCost,
            @Nullable String supplier,
            @Nullable String partReference,
            @Nullable String productUrl,
            @Nullable String notes,
            @Nullable LocalDate doneOn,
            int position,
            List<StoredFile> files) {
    }

    /**
     * Améliorations dans l'ordre du kanban, avec leur budget.
     *
     * @param plannedBudget budget estimé des améliorations ni réalisées ni abandonnées
     * @param spent coût réel des améliorations réalisées
     */
    @Schema(description = "Améliorations et budget")
    record UpgradeBoard(List<UpgradeView> upgrades, BigDecimal plannedBudget, BigDecimal spent) {
    }

    @Transactional(readOnly = true)
    UpgradeBoard board(UUID ownerId, UUID vehicleId) {
        vehicles.require(ownerId, vehicleId);
        var selected = upgrades.findByOwnerIdAndVehicleId(ownerId, vehicleId).stream()
                .sorted(Comparator.comparing(Upgrade::getStatus)
                        .thenComparing(Upgrade::getPosition)
                        .thenComparing(Upgrade::getPriority)
                        .thenComparing(Upgrade::getCreatedAt, Comparator.reverseOrder()))
                .toList();
        var files = attachments.filesOf(ownerId, AttachmentTarget.UPGRADE,
                selected.stream().map(Upgrade::getId).toList());
        var views = selected.stream()
                .map(u -> new UpgradeView(u.getId(), u.getVehicleId(), u.getTitle(), u.getDescription(),
                        u.getCategory(), u.getPriority(), u.getStatus(), u.getEstimatedCost(), u.getActualCost(),
                        u.getSupplier(), u.getPartReference(), u.getProductUrl(), u.getNotes(), u.getDoneOn(),
                        u.getPosition(), files.getOrDefault(u.getId(), List.of())))
                .toList();
        return new UpgradeBoard(views, sum(selected, u -> u.getStatus().isOpen(), Upgrade::getEstimatedCost),
                sum(selected, u -> u.getStatus() == UpgradeStatus.DONE, Upgrade::getActualCost));
    }

    @Transactional
    UUID create(UUID ownerId, UUID vehicleId, UpgradeDraft draft) {
        var vehicle = vehicles.require(ownerId, vehicleId);
        var saved = upgrades.saveAndFlush(new Upgrade(vehicle, draft, LocalDate.now(clock), clock.instant()));
        attachments.replace(vehicle, AttachmentTarget.UPGRADE, saved.getId(), draft.fileIds());
        return saved.getId();
    }

    @Transactional
    void update(UUID ownerId, UUID id, UpgradeDraft draft) {
        var upgrade = upgrades.require(ownerId, id);
        upgrade.update(draft, LocalDate.now(clock));
        attachments.replace(vehicles.require(ownerId, upgrade.getVehicleId()), AttachmentTarget.UPGRADE, id,
                draft.fileIds());
    }

    /** Change de colonne dans le kanban. */
    @Transactional
    void changeStatus(UUID ownerId, UUID id, UpgradeStatus status) {
        upgrades.require(ownerId, id).changeStatus(status, LocalDate.now(clock));
    }

    /** Range une colonne du kanban, de haut en bas ; un identifiant inconnu est ignoré. */
    @Transactional
    void reorder(UUID ownerId, List<UUID> ids) {
        var ranks = new HashMap<UUID, Integer>();
        ids.forEach(id -> ranks.putIfAbsent(id, ranks.size() + 1));
        for (var upgrade : upgrades.findByOwnerId(ownerId)) {
            var rank = ranks.get(upgrade.getId());
            if (rank != null) {
                upgrade.placeAt(rank);
            }
        }
    }

    /** Supprime une amélioration et ses photos. */
    @Transactional
    void delete(UUID ownerId, UUID id) {
        var upgrade = upgrades.require(ownerId, id);
        attachments.deleteFor(ownerId, AttachmentTarget.UPGRADE, id);
        upgrades.delete(upgrade);
    }

    private static BigDecimal sum(Collection<Upgrade> all, Predicate<Upgrade> filter,
            Function<Upgrade, @Nullable BigDecimal> amount) {
        return all.stream().filter(filter).map(amount).filter(Objects::nonNull).reduce(BigDecimal.ZERO,
                BigDecimal::add);
    }
}
