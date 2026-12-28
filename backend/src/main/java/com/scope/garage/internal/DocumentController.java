package com.scope.garage.internal;

import com.scope.garage.internal.DocumentService.DocumentView;
import com.scope.garage.internal.MaintenanceController.SnoozeRequest;
import com.scope.garage.internal.VehicleViews.Created;
import com.scope.identity.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API des documents d'un véhicule. */
@RestController
@RequestMapping("/api/v1/garage")
@Tag(name = "Garage")
class DocumentController {

    private final DocumentService service;
    private final CurrentUser currentUser;

    DocumentController(DocumentService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/vehicles/{vehicleId}/documents")
    @Operation(summary = "Lister les documents d'un véhicule")
    List<DocumentView> list(@PathVariable UUID vehicleId, @RequestParam LocalDate today) {
        return service.list(currentUser.id(), vehicleId, today);
    }

    @PostMapping("/vehicles/{vehicleId}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un document", description = "Les fichiers sont envoyés avant, par /files.")
    Created create(@PathVariable UUID vehicleId, @Valid @RequestBody DocumentDraft draft) {
        return new Created(service.create(currentUser.id(), vehicleId, draft));
    }

    @PutMapping("/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Modifier un document")
    void update(@PathVariable UUID id, @Valid @RequestBody DocumentDraft draft) {
        service.update(currentUser.id(), id, draft);
    }

    @DeleteMapping("/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un document et ses fichiers")
    void delete(@PathVariable UUID id) {
        service.delete(currentUser.id(), id);
    }

    @PutMapping("/documents/{id}/snoozed")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Reporter l'alerte d'expiration", description = "Sans date, lève le report.")
    void snooze(@PathVariable UUID id, @Valid @RequestBody SnoozeRequest request) {
        service.snooze(currentUser.id(), id, request.until());
    }
}
