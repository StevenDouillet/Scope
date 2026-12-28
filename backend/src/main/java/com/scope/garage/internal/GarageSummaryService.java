package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Synthèse du parc et alertes de tous les véhicules. */
@Service
class GarageSummaryService {

    /** Échéances affichées au minimum, s'il y en a autant. */
    private static final int NEXT_DUE_SHOWN = 8;

    private final VehicleRepository vehicles;
    private final DueService due;

    GarageSummaryService(VehicleRepository vehicles, DueService due) {
        this.vehicles = vehicles;
        this.due = due;
    }

    /**
     * Synthèse du garage.
     *
     * @param vehicleCount véhicules en ma possession, archivés exclus
     * @param dueSoon alertes à prévoir
     * @param overdue alertes en retard
     * @param nextDue toutes les alertes, complétées par les prochaines échéances jusqu'à huit
     */
    @Schema(description = "Synthèse du parc automobile")
    record GarageSummary(long vehicleCount, long dueSoon, long overdue, List<DueItem> nextDue) {
    }

    @Transactional(readOnly = true)
    GarageSummary summary(UUID ownerId, LocalDate today) {
        var owned = vehicles.findByOwnerId(ownerId);
        var dueItems = dueItems(ownerId, owned, today);
        var alerts = dueItems.stream().filter(DueItem::isAlert).toList();
        return new GarageSummary(owned.stream().filter(Vehicle::isInUse).count(),
                alerts.stream().filter(alert -> alert.level() == AlertLevel.DUE_SOON).count(),
                alerts.stream().filter(alert -> alert.level() == AlertLevel.OVERDUE).count(),
                dueItems.stream().limit(Math.max(alerts.size(), NEXT_DUE_SHOWN)).toList());
    }

    /** Échéances proches ou dépassées de tous les véhicules, hors reports. */
    @Transactional(readOnly = true)
    List<DueItem> alerts(UUID ownerId, LocalDate today) {
        return dueItems(ownerId, vehicles.findByOwnerId(ownerId), today).stream().filter(DueItem::isAlert).toList();
    }

    /** Échéances de tous les véhicules, hors reports, de la plus urgente à la plus lointaine. */
    private List<DueItem> dueItems(UUID ownerId, List<Vehicle> owned, LocalDate today) {
        return due.dueItems(ownerId, owned, today).values().stream()
                .flatMap(Collection::stream)
                .filter(item -> item.snoozedUntil() == null)
                .sorted(DueItem.BY_URGENCY)
                .toList();
    }
}
