package com.scope.garage.internal;

import com.scope.garage.internal.MaintenanceViews.MaintenanceView;
import com.scope.garage.internal.MaintenanceViews.ScheduleView;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Entretiens réalisés et échéances.
 *
 * <p>Enregistrer un entretien suffit : il entre dans l'historique et les dépenses (calculés),
 * fait avancer le kilométrage, clôt l'échéance et prépare la suivante.</p>
 */
@Service
class MaintenanceService {

    private final MaintenanceRecordRepository records;
    private final MaintenanceScheduleRepository schedules;
    private final VehicleRepository vehicles;
    private final AttachmentService attachments;
    private final Clock clock;

    MaintenanceService(MaintenanceRecordRepository records, MaintenanceScheduleRepository schedules,
            VehicleRepository vehicles, AttachmentService attachments, Clock clock) {
        this.records = records;
        this.schedules = schedules;
        this.vehicles = vehicles;
        this.attachments = attachments;
        this.clock = clock;
    }

    /** Entretiens d'un véhicule, des plus récents aux plus anciens. */
    @Transactional(readOnly = true)
    List<MaintenanceView> list(UUID ownerId, UUID vehicleId) {
        vehicles.require(ownerId, vehicleId);
        var done = records.findByOwnerIdAndVehicleId(ownerId, vehicleId);
        var files = attachments.filesOf(ownerId, AttachmentTarget.MAINTENANCE,
                done.stream().map(MaintenanceRecord::getId).toList());
        return done.stream()
                .sorted(LATEST_LAST.reversed())
                .map(m -> new MaintenanceView(m.getId(), m.getVehicleId(), m.getScheduleId(), m.getType(),
                        m.getTitle(), m.getDescription(), m.getDoneOn(), m.getMileageKm(), m.isSelfMade(),
                        m.getProvider(), m.getParts(), m.getPartsCost(), m.getLaborCost(), m.getTotalCost(),
                        m.getNotes(), files.getOrDefault(m.getId(), List.of())))
                .toList();
    }

    /**
     * Enregistre un entretien réalisé.
     *
     * @param scheduleId échéance que cet entretien réalise, s'il y en a une
     */
    @Transactional
    UUID create(UUID ownerId, UUID vehicleId, @Nullable UUID scheduleId, MaintenanceDraft draft) {
        var vehicle = vehicles.require(ownerId, vehicleId);
        if (scheduleId != null) {
            requireSchedule(ownerId, vehicleId, scheduleId);
        }
        var saved = records.saveAndFlush(new MaintenanceRecord(vehicle, scheduleId, draft, clock.instant()));
        attachments.replace(vehicle, AttachmentTarget.MAINTENANCE, saved.getId(), draft.fileIds());
        vehicle.raiseMileage(saved.getMileageKm(), clock.instant());
        refreshSchedule(ownerId, vehicle, scheduleId);
        return saved.getId();
    }

    /** Modifie un entretien ; l'échéance liée est recalculée si la date ou le kilométrage change. */
    @Transactional
    void update(UUID ownerId, UUID id, MaintenanceDraft draft) {
        var existing = records.require(ownerId, id);
        var vehicle = vehicles.require(ownerId, existing.getVehicleId());
        var moved = !existing.getDoneOn().equals(draft.doneOn())
                || !Objects.equals(existing.getMileageKm(), draft.mileageKm());
        existing.update(draft);
        attachments.replace(vehicle, AttachmentTarget.MAINTENANCE, id, draft.fileIds());
        if (moved) {
            vehicle.raiseMileage(existing.getMileageKm(), clock.instant());
            records.flush();
            refreshSchedule(ownerId, vehicle, existing.getScheduleId());
        }
    }

    /** Supprime un entretien et ses fichiers ; son échéance revient à la réalisation précédente. */
    @Transactional
    void delete(UUID ownerId, UUID id) {
        var existing = records.require(ownerId, id);
        var vehicle = vehicles.require(ownerId, existing.getVehicleId());
        attachments.deleteFor(ownerId, AttachmentTarget.MAINTENANCE, id);
        records.delete(existing);
        records.flush();
        refreshSchedule(ownerId, vehicle, existing.getScheduleId());
    }

    /** Échéances en cours d'un véhicule, des plus urgentes aux plus lointaines, désactivées à la fin. */
    @Transactional(readOnly = true)
    List<ScheduleView> schedules(UUID ownerId, UUID vehicleId, LocalDate today) {
        var vehicle = vehicles.require(ownerId, vehicleId);
        return schedules.findByOwnerIdAndVehicleId(ownerId, vehicleId).stream()
                .filter(schedule -> !schedule.isCompleted())
                .map(schedule -> toView(schedule, vehicle, today))
                .sorted(Comparator.comparing(ScheduleView::state, Comparator.nullsLast(DueItem.BY_URGENCY)))
                .toList();
    }

    @Transactional
    UUID createSchedule(UUID ownerId, UUID vehicleId, ScheduleDraft draft) {
        var vehicle = vehicles.require(ownerId, vehicleId);
        return schedules.save(new MaintenanceSchedule(vehicle, draft, LocalDate.now(clock), clock.instant())).getId();
    }

    @Transactional
    void updateSchedule(UUID ownerId, UUID id, ScheduleDraft draft) {
        var schedule = schedules.require(ownerId, id);
        schedule.update(vehicles.require(ownerId, schedule.getVehicleId()), draft, LocalDate.now(clock));
    }

    /** Supprime une échéance ; les entretiens déjà réalisés restent. */
    @Transactional
    void deleteSchedule(UUID ownerId, UUID id) {
        schedules.delete(schedules.require(ownerId, id));
    }

    /**
     * Reporte l'alerte.
     *
     * @param until date de retour de l'alerte, {@code null} pour lever le report
     */
    @Transactional
    void snoozeSchedule(UUID ownerId, UUID id, @Nullable LocalDate until) {
        schedules.require(ownerId, id).snooze(until);
    }

    @Transactional
    void setScheduleActive(UUID ownerId, UUID id, boolean active) {
        schedules.require(ownerId, id).setActive(active);
    }

    /** Termine un rappel sans créer d'entretien ; récurrent, il repart pour un tour. */
    @Transactional
    void completeSchedule(UUID ownerId, UUID id, LocalDate doneOn) {
        var schedule = schedules.require(ownerId, id);
        schedule.complete(doneOn, vehicles.require(ownerId, schedule.getVehicleId()).getMileageKm());
    }

    private static final Comparator<MaintenanceRecord> LATEST_LAST =
            Comparator.comparing(MaintenanceRecord::getDoneOn).thenComparing(MaintenanceRecord::getCreatedAt);

    /** Recale une échéance sur son dernier entretien, ou rouvre une échéance unique qui n'en a plus. */
    private void refreshSchedule(UUID ownerId, Vehicle vehicle, @Nullable UUID scheduleId) {
        if (scheduleId == null) {
            return;
        }
        schedules.findByIdAndOwnerId(scheduleId, ownerId).ifPresent(schedule ->
                records.findByOwnerIdAndScheduleId(ownerId, scheduleId).stream().max(LATEST_LAST).ifPresentOrElse(
                        latest -> schedule.complete(latest.getDoneOn(),
                                latest.getMileageKm() == null ? vehicle.getMileageKm() : latest.getMileageKm()),
                        schedule::reopen));
    }

    private void requireSchedule(UUID ownerId, UUID vehicleId, UUID scheduleId) {
        if (!Objects.equals(schedules.require(ownerId, scheduleId).getVehicleId(), vehicleId)) {
            throw new GarageItemNotFoundException(scheduleId);
        }
    }

    private static ScheduleView toView(MaintenanceSchedule s, Vehicle vehicle, LocalDate today) {
        var state = s.isWatched() ? DueService.stateOf(s, vehicle, today).orElse(null) : null;
        return new ScheduleView(s.getId(), s.getVehicleId(), s.getType(), s.getTitle(), s.getDescription(),
                s.getIntervalMonths(), s.getIntervalKm(), s.getLastOn(), s.getLastKm(), s.getDueOn(), s.getDueKm(),
                s.getLeadDays(), s.getLeadKm(), s.isRecurring(), s.isActive(), state);
    }
}
