package com.scope.garage.internal;

import com.scope.garage.internal.UpgradeService.UpgradeBoard;
import com.scope.garage.internal.VehicleViews.Created;
import com.scope.identity.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API des améliorations. */
@RestController
@RequestMapping("/api/v1/garage")
@Tag(name = "Garage")
class UpgradeController {

    private final UpgradeService service;
    private final CurrentUser currentUser;

    UpgradeController(UpgradeService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/vehicles/{vehicleId}/upgrades")
    @Operation(summary = "Lister les améliorations d'un véhicule", description = "Avec leur budget.")
    UpgradeBoard board(@PathVariable UUID vehicleId) {
        return service.board(currentUser.id(), vehicleId);
    }

    @PostMapping("/vehicles/{vehicleId}/upgrades")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une amélioration")
    Created create(@PathVariable UUID vehicleId, @Valid @RequestBody UpgradeDraft draft) {
        return new Created(service.create(currentUser.id(), vehicleId, draft));
    }

    @PutMapping("/upgrades/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Modifier une amélioration")
    void update(@PathVariable UUID id, @Valid @RequestBody UpgradeDraft draft) {
        service.update(currentUser.id(), id, draft);
    }

    @PutMapping("/upgrades/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Changer une amélioration de colonne")
    void changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        service.changeStatus(currentUser.id(), id, request.status());
    }

    @PutMapping("/upgrades/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Ordonner une colonne du kanban")
    void reorder(@Valid @RequestBody OrderRequest request) {
        service.reorder(currentUser.id(), request.ids());
    }

    @DeleteMapping("/upgrades/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une amélioration et ses photos")
    void delete(@PathVariable UUID id) {
        service.delete(currentUser.id(), id);
    }

    /** Nouvelle colonne. */
    record StatusRequest(@NotNull UpgradeStatus status) {
    }

    /** Cartes d'une colonne, de haut en bas. */
    record OrderRequest(@NotNull @Size(max = 5000) List<@NotNull UUID> ids) {
    }
}
