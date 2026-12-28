package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Chronologie d'un véhicule, reconstituée à partir de ses opérations : modifier ou supprimer
 * une opération met l'historique à jour sans rien à synchroniser.
 */
@Service
class HistoryService {

    private final VehicleRepository vehicles;
    private final MeterReadingRepository readings;
    private final MaintenanceRecordRepository maintenance;
    private final UpgradeRepository upgrades;
    private final ExpenseRepository expenses;
    private final VehicleDocumentRepository documents;

    HistoryService(VehicleRepository vehicles, MeterReadingRepository readings,
            MaintenanceRecordRepository maintenance, UpgradeRepository upgrades, ExpenseRepository expenses,
            VehicleDocumentRepository documents) {
        this.vehicles = vehicles;
        this.readings = readings;
        this.maintenance = maintenance;
        this.upgrades = upgrades;
        this.expenses = expenses;
        this.documents = documents;
    }

    /** Nature d'un événement. */
    enum EventType {
        PURCHASE,
        MILEAGE,
        MAINTENANCE,
        REPAIR,
        UPGRADE,
        EXPENSE,
        DOCUMENT,
        SALE
    }

    /**
     * Événement de la vie d'un véhicule.
     *
     * @param id élément d'origine, à ouvrir depuis la chronologie
     * @param kind type d'entretien, nature de document ou catégorie de dépense
     * @param amount montant de l'opération
     */
    @Schema(description = "Événement de l'historique d'un véhicule")
    record HistoryEvent(EventType type, UUID id, LocalDate date, @Nullable String kind, @Nullable String title,
            @Nullable String detail, @Nullable Integer mileageKm, @Nullable BigDecimal amount) {
    }

    /**
     * Événements du plus récent au plus ancien.
     *
     * @param type ne garder que cette nature d'événement
     */
    @Transactional(readOnly = true)
    List<HistoryEvent> history(UUID ownerId, UUID vehicleId, @Nullable EventType type) {
        var vehicle = vehicles.require(ownerId, vehicleId);
        var finance = vehicle.getFinance();
        List<HistoryEvent> events = new ArrayList<>();
        if (finance.purchasedOn() != null) {
            events.add(new HistoryEvent(EventType.PURCHASE, vehicleId, finance.purchasedOn(), null, null, null,
                    finance.purchaseMileageKm(), finance.purchasePrice()));
        }
        readings.findByOwnerIdAndVehicleId(ownerId, vehicleId).forEach(r -> events.add(new HistoryEvent(
                EventType.MILEAGE, r.getId(), r.getReadOn(), null, null, null, r.getMileageKm(), null)));
        maintenance.findByOwnerIdAndVehicleId(ownerId, vehicleId).forEach(m -> events.add(new HistoryEvent(
                m.getType() == MaintenanceType.REPAIR ? EventType.REPAIR : EventType.MAINTENANCE, m.getId(),
                m.getDoneOn(), m.getType().name(), m.getTitle(), m.getProvider(), m.getMileageKm(), m.getTotalCost())));
        upgrades.findByOwnerIdAndVehicleId(ownerId, vehicleId).forEach(u -> {
            if (u.getDoneOn() != null) {
                events.add(new HistoryEvent(EventType.UPGRADE, u.getId(), u.getDoneOn(), u.getCategory().name(),
                        u.getTitle(), u.getSupplier(), null, u.getActualCost()));
            }
        });
        expenses.findByOwnerIdAndVehicleId(ownerId, vehicleId).forEach(e -> events.add(new HistoryEvent(
                EventType.EXPENSE, e.getId(), e.getSpentOn(), e.getCategory().name(), e.getTitle(), e.getSupplier(),
                null, e.getAmount())));
        documents.findByOwnerIdAndVehicleId(ownerId, vehicleId).forEach(d -> events.add(new HistoryEvent(
                EventType.DOCUMENT, d.getId(), LocalDate.ofInstant(d.getCreatedAt(), ZoneOffset.UTC),
                d.getKind().name(), d.getTitle(), null, null, null)));
        if (finance.soldOn() != null) {
            events.add(new HistoryEvent(EventType.SALE, vehicleId, finance.soldOn(), null, null, null, null,
                    finance.salePrice()));
        }
        return events.stream()
                .filter(event -> type == null || event.type() == type)
                .sorted(Comparator.comparing(HistoryEvent::date).thenComparing(HistoryEvent::type).reversed())
                .toList();
    }
}
