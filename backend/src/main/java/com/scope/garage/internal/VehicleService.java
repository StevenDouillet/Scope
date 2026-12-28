package com.scope.garage.internal;

import com.scope.files.StoredFile;
import com.scope.garage.internal.VehicleViews.Consumable;
import com.scope.garage.internal.VehicleViews.Paperwork;
import com.scope.garage.internal.VehicleViews.VehicleCard;
import com.scope.garage.internal.VehicleViews.VehicleDetails;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cas d'usage des véhicules : cartes, fiche, kilométrage, photo, archivage et suppression. */
@Service
class VehicleService {

    /** Anticipation d'un document sans rappel, pour l'affichage de sa situation. */
    private static final int DEFAULT_PAPERWORK_LEAD_DAYS = 30;

    private final VehicleRepository vehicles;
    private final MeterReadingRepository readings;
    private final MaintenanceRecordRepository maintenance;
    private final MaintenanceScheduleRepository schedules;
    private final VehicleDocumentRepository documents;
    private final AttachmentService attachments;
    private final DueService due;
    private final ExpenseService expenses;
    private final Clock clock;

    VehicleService(VehicleRepository vehicles, MeterReadingRepository readings,
            MaintenanceRecordRepository maintenance, MaintenanceScheduleRepository schedules,
            VehicleDocumentRepository documents, AttachmentService attachments, DueService due,
            ExpenseService expenses, Clock clock) {
        this.vehicles = vehicles;
        this.readings = readings;
        this.maintenance = maintenance;
        this.schedules = schedules;
        this.documents = documents;
        this.attachments = attachments;
        this.due = due;
        this.expenses = expenses;
        this.clock = clock;
    }

    /** Cartes de tous les véhicules, dans l'ordre d'ajout ; vendus puis archivés à la fin. */
    @Transactional(readOnly = true)
    List<VehicleCard> list(UUID ownerId, LocalDate today) {
        return cards(ownerId, vehicles.findByOwnerId(ownerId), today);
    }

    /** Fiche complète d'un véhicule. */
    @Transactional(readOnly = true)
    VehicleDetails details(UUID ownerId, UUID id, LocalDate today) {
        var vehicle = vehicles.require(ownerId, id);
        var dueItems = due.dueItems(ownerId, List.of(vehicle), today).getOrDefault(id, List.of());
        return new VehicleDetails(
                cards(ownerId, List.of(vehicle), today).getFirst(),
                vehicle.getIdentity(), vehicle.getSpecs(), vehicle.getFinance(), vehicle.getNotes(),
                attachments.filesOf(ownerId, AttachmentTarget.VEHICLE, List.of(id)).getOrDefault(id, List.of()).stream()
                        .findFirst().orElse(null),
                dueItems, consumables(ownerId, vehicle), paperwork(ownerId, vehicle, today));
    }

    /** Ajoute un véhicule ; son kilométrage saisi devient le premier relevé. */
    @Transactional
    UUID create(UUID ownerId, VehicleSheet sheet, LocalDate today) {
        var vehicle = vehicles.saveAndFlush(new Vehicle(ownerId, sheet, clock.instant()));
        readMileage(vehicle, sheet.mileageKm(), today);
        return vehicle.getId();
    }

    /** Remplace la fiche ; un kilométrage modifié ajoute un relevé du jour. */
    @Transactional
    void update(UUID ownerId, UUID id, VehicleSheet sheet, LocalDate today) {
        var vehicle = vehicles.require(ownerId, id);
        vehicle.update(sheet, clock.instant());
        readMileage(vehicle, sheet.mileageKm(), today);
    }

    /** Enregistre un relevé. Les échéances suivent d'elles-mêmes : elles sont calculées à la lecture. */
    @Transactional
    void updateMileage(UUID ownerId, UUID id, int mileageKm, LocalDate readOn) {
        readMileage(vehicles.require(ownerId, id), mileageKm, readOn);
    }

    @Transactional
    void setArchived(UUID ownerId, UUID id, boolean archived) {
        vehicles.require(ownerId, id).setArchived(archived, clock.instant());
    }

    /** Change la photo du bandeau ; l'ancienne est supprimée. Sans fichier, la photo est retirée. */
    @Transactional
    void setPhoto(UUID ownerId, UUID id, @Nullable UUID fileId) {
        attachments.replace(vehicles.require(ownerId, id), AttachmentTarget.VEHICLE, id,
                fileId == null ? List.of() : List.of(fileId));
    }

    /** Supprime définitivement un véhicule, son historique et tous ses fichiers. */
    @Transactional
    void delete(UUID ownerId, UUID id) {
        var vehicle = vehicles.require(ownerId, id);
        attachments.deleteForVehicle(ownerId, id);
        vehicles.delete(vehicle);
    }

    /** Cartes de véhicules, calculées en une fois pour éviter une requête par véhicule. */
    List<VehicleCard> cards(UUID ownerId, Collection<Vehicle> selected, LocalDate today) {
        var ids = selected.stream().map(Vehicle::getId).toList();
        var dueItems = due.dueItems(ownerId, selected, today);
        var photos = attachments.filesOf(ownerId, AttachmentTarget.VEHICLE, ids);
        var startOfYear = today.withDayOfYear(1);
        var endOfYear = startOfYear.plusYears(1).minusDays(1);
        Map<UUID, List<LedgerEntry>> spent = expenses.ledger(ownerId, selected).stream()
                .filter(entry -> ExpenseService.isWithin(entry.spentOn(), startOfYear, endOfYear))
                .collect(Collectors.groupingBy(LedgerEntry::vehicleId));
        return selected.stream()
                .sorted(Comparator.comparing(Vehicle::isArchived).thenComparing(Vehicle::isSold)
                        .thenComparing(Vehicle::getCreatedAt))
                .map(vehicle -> card(vehicle, dueItems.getOrDefault(vehicle.getId(), List.of()),
                        photos.getOrDefault(vehicle.getId(), List.of()),
                        ExpenseService.runningCost(spent.getOrDefault(vehicle.getId(), List.of()))))
                .toList();
    }

    private static VehicleCard card(Vehicle vehicle, List<DueItem> dueItems, List<StoredFile> photos,
            BigDecimal spentThisYear) {
        var identity = vehicle.getIdentity();
        return new VehicleCard(vehicle.getId(), identity.displayName(), identity.make(), identity.model(),
                identity.modelYear(), identity.licensePlate(), vehicle.getSpecs().powerHp(),
                vehicle.getUsage(), vehicle.getCondition(), vehicle.getFeatures(),
                vehicle.trackedMileageKm(), photos.isEmpty() ? null : photos.getFirst().id(),
                statusOf(vehicle, dueItems), dueItems.isEmpty() ? null : dueItems.getFirst(), spentThisYear,
                vehicle.isArchived());
    }

    private static VehicleStatus statusOf(Vehicle vehicle, List<DueItem> dueItems) {
        if (vehicle.isSold()) {
            return VehicleStatus.SOLD;
        }
        return switch (dueItems.stream().map(DueItem::effectiveLevel).max(Comparator.naturalOrder())
                .orElse(AlertLevel.OK)) {
            case OK -> VehicleStatus.UP_TO_DATE;
            case DUE_SOON -> VehicleStatus.DUE_SOON;
            case OVERDUE -> VehicleStatus.OVERDUE;
        };
    }

    private void readMileage(Vehicle vehicle, @Nullable Integer readKm, LocalDate readOn) {
        if (readKm == null || readKm.equals(vehicle.getMileageKm())) {
            return;
        }
        vehicle.setMileage(readKm, clock.instant());
        readings.findByVehicleIdAndReadOn(vehicle.getId(), readOn).ifPresentOrElse(
                reading -> reading.correct(readKm),
                () -> readings.save(new MeterReading(vehicle, readOn, readKm)));
    }

    private List<Consumable> consumables(UUID ownerId, Vehicle vehicle) {
        if (!vehicle.tracks(VehicleFeature.CONSUMABLES)) {
            return List.of();
        }
        Map<MaintenanceType, MaintenanceRecord> latest = maintenance
                .findByOwnerIdAndVehicleId(ownerId, vehicle.getId()).stream()
                .filter(done -> done.getType().isConsumable())
                .collect(Collectors.toMap(MaintenanceRecord::getType, done -> done,
                        (a, b) -> a.getDoneOn().isBefore(b.getDoneOn()) ? b : a));
        return Stream.of(MaintenanceType.values())
                .filter(latest::containsKey)
                .map(latest::get)
                .map(done -> new Consumable(done.getType(), done.getDoneOn(), since(vehicle, done)))
                .toList();
    }

    /** Kilomètres depuis un entretien ; inconnus si le kilométrage n'a pas été relevé ce jour-là. */
    private static @Nullable Integer since(Vehicle vehicle, MaintenanceRecord done) {
        var currentKm = vehicle.trackedMileageKm();
        var atKm = done.getMileageKm();
        return currentKm == null || atKm == null ? null : Integer.valueOf(currentKm - atKm);
    }

    /** Situation de chaque suivi administratif : document en vigueur, ou contrôle technique planifié. */
    private List<Paperwork> paperwork(UUID ownerId, Vehicle vehicle, LocalDate today) {
        var owned = documents.findByOwnerIdAndVehicleId(ownerId, vehicle.getId());
        var current = DueService.currentDocuments(owned);
        return Stream.of(VehicleFeature.REGISTRATION, VehicleFeature.INSURANCE, VehicleFeature.INSPECTION)
                .filter(vehicle::tracks)
                .map(feature -> {
                    var document = Stream.concat(current.stream(), owned.stream())
                            .filter(candidate -> candidate.getKind().feature().filter(feature::equals).isPresent())
                            .findFirst();
                    if (document.isPresent() || feature != VehicleFeature.INSPECTION) {
                        var expiresOn = document.map(VehicleDocument::getExpiresOn).orElse(null);
                        return new Paperwork(feature, expiresOn, levelOf(expiresOn, today),
                                document.map(VehicleDocument::getId).orElse(null));
                    }
                    var planned = nextInspection(ownerId, vehicle);
                    return new Paperwork(feature, planned, levelOf(planned, today), null);
                })
                .toList();
    }

    private @Nullable LocalDate nextInspection(UUID ownerId, Vehicle vehicle) {
        return schedules.findByOwnerIdAndVehicleId(ownerId, vehicle.getId()).stream()
                .filter(schedule -> schedule.getType() == MaintenanceType.INSPECTION && schedule.isWatched())
                .flatMap(schedule -> Stream.ofNullable(schedule.getDueOn()))
                .min(Comparator.naturalOrder())
                .orElse(null);
    }

    private static @Nullable AlertLevel levelOf(@Nullable LocalDate expiresOn, LocalDate today) {
        if (expiresOn == null) {
            return null;
        }
        if (expiresOn.isBefore(today)) {
            return AlertLevel.OVERDUE;
        }
        return expiresOn.isAfter(today.plusDays(DEFAULT_PAPERWORK_LEAD_DAYS)) ? AlertLevel.OK : AlertLevel.DUE_SOON;
    }
}
