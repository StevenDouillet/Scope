package com.scope.garage.internal;

import com.scope.garage.internal.MaintenanceViews.MaintenanceView;
import com.scope.garage.internal.MaintenanceViews.ScheduleView;
import com.scope.garage.internal.VehicleViews.Created;
import com.scope.identity.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API des entretiens réalisés et des échéances. */
@RestController
@RequestMapping("/api/v1/garage")
@Tag(name = "Garage")
class MaintenanceController {

    private final MaintenanceService service;
    private final CurrentUser currentUser;

    MaintenanceController(MaintenanceService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/vehicles/{vehicleId}/maintenance")
    @Operation(summary = "Lister les entretiens réalisés d'un véhicule")
    List<MaintenanceView> list(@PathVariable UUID vehicleId) {
        return service.list(currentUser.id(), vehicleId);
    }

    @PostMapping("/vehicles/{vehicleId}/maintenance")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Enregistrer un entretien réalisé",
            description = "Avec scheduleId, clôt l'échéance et calcule la suivante.")
    Created create(@PathVariable UUID vehicleId, @RequestParam(required = false) @Nullable UUID scheduleId,
            @Valid @RequestBody MaintenanceDraft draft) {
        return new Created(service.create(currentUser.id(), vehicleId, scheduleId, draft));
    }

    @PutMapping("/maintenance/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Modifier un entretien")
    void update(@PathVariable UUID id, @Valid @RequestBody MaintenanceDraft draft) {
        service.update(currentUser.id(), id, draft);
    }

    @DeleteMapping("/maintenance/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un entretien",
            description = "Son échéance revient à la réalisation précédente.")
    void delete(@PathVariable UUID id) {
        service.delete(currentUser.id(), id);
    }

    @GetMapping("/vehicles/{vehicleId}/schedules")
    @Operation(summary = "Lister les échéances d'un véhicule",
            description = "De la plus urgente à la plus lointaine.")
    List<ScheduleView> schedules(@PathVariable UUID vehicleId, @RequestParam LocalDate today) {
        return service.schedules(currentUser.id(), vehicleId, today);
    }

    @PostMapping("/vehicles/{vehicleId}/schedules")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Planifier un entretien ou créer un rappel",
            description = "Une fois, ou selon une périodicité ; le premier critère atteint déclenche l'alerte.")
    Created createSchedule(@PathVariable UUID vehicleId, @Valid @RequestBody ScheduleDraft draft) {
        return new Created(service.createSchedule(currentUser.id(), vehicleId, draft));
    }

    @PutMapping("/schedules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Modifier une échéance")
    void updateSchedule(@PathVariable UUID id, @Valid @RequestBody ScheduleDraft draft) {
        service.updateSchedule(currentUser.id(), id, draft);
    }

    @DeleteMapping("/schedules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une échéance", description = "Les entretiens déjà réalisés sont conservés.")
    void deleteSchedule(@PathVariable UUID id) {
        service.deleteSchedule(currentUser.id(), id);
    }

    @PutMapping("/schedules/{id}/snoozed")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Reporter une alerte", description = "Sans date, lève le report.")
    void snooze(@PathVariable UUID id, @Valid @RequestBody SnoozeRequest request) {
        service.snoozeSchedule(currentUser.id(), id, request.until());
    }

    @PutMapping("/schedules/{id}/active")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Activer ou désactiver une échéance")
    void setActive(@PathVariable UUID id, @Valid @RequestBody ActiveRequest request) {
        service.setScheduleActive(currentUser.id(), id, request.active());
    }

    @PostMapping("/schedules/{id}/completions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Terminer un rappel", description = "Sans créer d'entretien.")
    void complete(@PathVariable UUID id, @Valid @RequestBody CompletionRequest request) {
        service.completeSchedule(currentUser.id(), id, request.doneOn());
    }

    /** Report d'une alerte ; sans date, le report est levé. */
    record SnoozeRequest(@Nullable LocalDate until) {
    }

    /** Activation d'une échéance. */
    record ActiveRequest(@NotNull Boolean active) {
    }

    /** Date à laquelle un rappel a été traité. */
    record CompletionRequest(@NotNull LocalDate doneOn) {
    }
}
