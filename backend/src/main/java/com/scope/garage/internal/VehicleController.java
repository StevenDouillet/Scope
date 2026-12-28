package com.scope.garage.internal;

import com.scope.garage.internal.HistoryService.EventType;
import com.scope.garage.internal.HistoryService.HistoryEvent;
import com.scope.garage.internal.VehicleViews.Created;
import com.scope.garage.internal.VehicleViews.VehicleCard;
import com.scope.garage.internal.VehicleViews.VehicleDetails;
import com.scope.identity.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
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

/** API des véhicules. */
@RestController
@RequestMapping("/api/v1/garage/vehicles")
@Tag(name = "Garage")
class VehicleController {

    private final VehicleService service;
    private final HistoryService history;
    private final CurrentUser currentUser;

    VehicleController(VehicleService service, HistoryService history, CurrentUser currentUser) {
        this.service = service;
        this.history = history;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Lister mes véhicules", description = "Tous, y compris vendus puis archivés, à la fin.")
    List<VehicleCard> list(@RequestParam LocalDate today) {
        return service.list(currentUser.id(), today);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lire la fiche d'un véhicule")
    VehicleDetails details(@PathVariable UUID id, @RequestParam LocalDate today) {
        return service.details(currentUser.id(), id, today);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un véhicule", description = "Marque, modèle et usage suffisent.")
    Created create(@Valid @RequestBody VehicleSheet sheet, @RequestParam LocalDate today) {
        return new Created(service.create(currentUser.id(), sheet, today));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Modifier la fiche d'un véhicule")
    void update(@PathVariable UUID id, @Valid @RequestBody VehicleSheet sheet, @RequestParam LocalDate today) {
        service.update(currentUser.id(), id, sheet, today);
    }

    @PutMapping("/{id}/mileage")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Relever le kilométrage", description = "Un second relevé le même jour corrige le premier.")
    void updateMileage(@PathVariable UUID id, @Valid @RequestBody MileageRequest request) {
        service.updateMileage(currentUser.id(), id, request.mileageKm(), request.readOn());
    }

    @PutMapping("/{id}/photo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Changer la photo",
            description = "L'ancienne est supprimée ; sans fichier, la photo est retirée.")
    void setPhoto(@PathVariable UUID id, @Valid @RequestBody PhotoRequest request) {
        service.setPhoto(currentUser.id(), id, request.fileId());
    }

    @PutMapping("/{id}/archived")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Archiver ou désarchiver un véhicule",
            description = "Archivé, il ne produit plus d'alerte.")
    void setArchived(@PathVariable UUID id, @Valid @RequestBody ArchivedRequest request) {
        service.setArchived(currentUser.id(), id, request.archived());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un véhicule", description = "Supprime aussi son historique et ses fichiers.")
    void delete(@PathVariable UUID id) {
        service.delete(currentUser.id(), id);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Lire l'historique d'un véhicule", description = "Du plus récent au plus ancien.")
    List<HistoryEvent> history(@PathVariable UUID id, @RequestParam(required = false) @Nullable EventType type) {
        return history.history(currentUser.id(), id, type);
    }

    /** Relevé de kilométrage. */
    record MileageRequest(@NotNull LocalDate readOn,
            @NotNull @PositiveOrZero @Max(VehicleSheet.MAX_MILEAGE_KM) Integer mileageKm) {
    }

    /** Nouvelle photo ; sans fichier, la photo est retirée. */
    record PhotoRequest(@Nullable UUID fileId) {
    }

    /** Archivage. */
    record ArchivedRequest(@NotNull Boolean archived) {
    }
}
