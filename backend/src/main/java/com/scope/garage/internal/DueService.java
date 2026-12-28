package com.scope.garage.internal;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Calcule l'état des échéances et des documents qui expirent.
 *
 * <p>Rien n'est enregistré : l'état dépend de la date et du kilométrage du moment. Il est donc
 * toujours à jour après un relevé, un entretien ou la réactivation du module.</p>
 */
@Service
class DueService {

    private final MaintenanceScheduleRepository schedules;
    private final VehicleDocumentRepository documents;

    DueService(MaintenanceScheduleRepository schedules, VehicleDocumentRepository documents) {
        this.schedules = schedules;
        this.documents = documents;
    }

    /**
     * Échéances surveillées de chaque véhicule, de la plus urgente à la plus lointaine. Un
     * véhicule vendu ou archivé n'en a aucune.
     *
     * @param ownerId propriétaire
     * @param vehicles véhicules concernés
     * @param today date du jour de l'utilisateur
     * @return échéances par véhicule ; un véhicule sans échéance a une liste vide
     */
    @Transactional(readOnly = true)
    Map<UUID, List<DueItem>> dueItems(UUID ownerId, Collection<Vehicle> vehicles, LocalDate today) {
        var inUse = vehicles.stream().filter(Vehicle::isInUse)
                .collect(Collectors.toMap(Vehicle::getId, Function.identity()));
        Map<UUID, List<DueItem>> result = vehicles.stream()
                .collect(Collectors.toMap(Vehicle::getId, vehicle -> new ArrayList<>()));
        if (inUse.isEmpty()) {
            return result;
        }
        schedules.findByOwnerId(ownerId).stream()
                .filter(schedule -> schedule.isWatched() && inUse.containsKey(schedule.getVehicleId()))
                .flatMap(schedule -> stateOf(schedule, inUse.get(schedule.getVehicleId()), today).stream())
                .forEach(item -> result.get(item.vehicleId()).add(item));
        currentDocuments(documents.findByOwnerId(ownerId)).stream()
                .filter(document -> inUse.containsKey(document.getVehicleId()))
                .flatMap(document -> stateOf(document, inUse.get(document.getVehicleId()), today).stream())
                .forEach(item -> result.get(item.vehicleId()).add(item));
        result.values().forEach(items -> items.sort(DueItem.BY_URGENCY));
        return result;
    }

    /**
     * État d'une échéance, tous critères confondus : le plus urgent l'emporte.
     *
     * @return absent si aucun de ses critères n'est suivi sur ce véhicule
     */
    static Optional<DueItem> stateOf(MaintenanceSchedule schedule, Vehicle vehicle, LocalDate today) {
        if (schedule.getType() == MaintenanceType.INSPECTION && !vehicle.tracks(VehicleFeature.INSPECTION)) {
            return Optional.empty();
        }
        var dueKm = vehicle.tracks(VehicleFeature.MILEAGE) ? schedule.getDueKm() : null;
        var dueOn = schedule.getDueOn();
        if (dueOn == null && dueKm == null) {
            return Optional.empty();
        }
        var currentKm = vehicle.getMileageKm();
        var remainingKm = dueKm == null || currentKm == null ? dueKm : Integer.valueOf(dueKm - currentKm);
        var days = daysUntil(dueOn, today);
        var level = levelOf(days, schedule.getLeadDays(), remainingKm, schedule.getLeadKm());
        return Optional.of(new DueItem(DueItem.Source.SCHEDULE, schedule.getId(), vehicle.getId(),
                vehicle.getIdentity().displayName(), schedule.getType().name(), schedule.getTitle(), level, dueOn,
                days, dueKm, remainingKm, schedule.isRecurring(), activeSnooze(schedule.getSnoozedUntil(), today)));
    }

    /** État d'un document ; absent sans expiration, sans rappel, ou si son suivi est désactivé. */
    static Optional<DueItem> stateOf(VehicleDocument document, Vehicle vehicle, LocalDate today) {
        var tracked = document.getKind().feature().map(vehicle::tracks).orElse(true);
        var reminder = document.getReminderDays();
        var days = daysUntil(document.getExpiresOn(), today);
        if (days == null || reminder == null || !tracked) {
            return Optional.empty();
        }
        return Optional.of(new DueItem(DueItem.Source.DOCUMENT, document.getId(), vehicle.getId(),
                vehicle.getIdentity().displayName(), document.getKind().name(), document.getTitle(),
                levelOf(days, reminder, null, 0), document.getExpiresOn(), days, null, null, false,
                activeSnooze(document.getSnoozedUntil(), today)));
    }

    /**
     * Documents en vigueur : pour chaque suivi administratif d'un véhicule, seul celui qui
     * expire le plus tard compte. Les autres documents comptent tous.
     */
    static List<VehicleDocument> currentDocuments(Collection<VehicleDocument> all) {
        List<VehicleDocument> current = new ArrayList<>();
        Map<UUID, Map<DocumentKind, VehicleDocument>> latest = new HashMap<>();
        for (var document : all) {
            if (document.getExpiresOn() == null) {
                continue;
            }
            if (document.getKind().feature().isEmpty()) {
                current.add(document);
                continue;
            }
            latest.computeIfAbsent(document.getVehicleId(), id -> new EnumMap<>(DocumentKind.class))
                    .merge(document.getKind(), document, DueService::latest);
        }
        latest.values().forEach(byKind -> current.addAll(byKind.values()));
        return current;
    }

    private static VehicleDocument latest(VehicleDocument a, VehicleDocument b) {
        return Comparator.comparing(VehicleDocument::getExpiresOn, Comparator.nullsFirst(Comparator.naturalOrder()))
                .compare(a, b) >= 0 ? a : b;
    }

    private static AlertLevel levelOf(@Nullable Long days, int leadDays, @Nullable Integer remainingKm,
            int leadKm) {
        if ((days != null && days < 0) || (remainingKm != null && remainingKm < 0)) {
            return AlertLevel.OVERDUE;
        }
        if ((days != null && days <= leadDays) || (remainingKm != null && remainingKm <= leadKm)) {
            return AlertLevel.DUE_SOON;
        }
        return AlertLevel.OK;
    }

    private static @Nullable Long daysUntil(@Nullable LocalDate date, LocalDate today) {
        return date == null ? null : ChronoUnit.DAYS.between(today, date);
    }

    /** Fin du report s'il court encore, {@code null} sinon. */
    private static @Nullable LocalDate activeSnooze(@Nullable LocalDate until, LocalDate today) {
        return until != null && until.isAfter(today) ? until : null;
    }
}
