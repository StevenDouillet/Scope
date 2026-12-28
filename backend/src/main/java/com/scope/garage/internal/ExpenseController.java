package com.scope.garage.internal;

import com.scope.garage.internal.VehicleViews.Created;
import com.scope.identity.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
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

/** API des dépenses. */
@RestController
@RequestMapping("/api/v1/garage")
@Tag(name = "Garage")
class ExpenseController {

    private final ExpenseService service;
    private final CurrentUser currentUser;

    ExpenseController(ExpenseService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/vehicles/{vehicleId}/expenses")
    @Operation(summary = "Lire les dépenses d'un véhicule et leurs statistiques",
            description = "Dépenses saisies, entretiens, améliorations réalisées et achat, filtrés.")
    ExpenseReport report(@PathVariable UUID vehicleId, @RequestParam LocalDate today,
            @RequestParam(required = false) @Nullable ExpenseCategory category,
            @RequestParam(required = false) @Nullable LocalDate from,
            @RequestParam(required = false) @Nullable LocalDate to) {
        return service.report(currentUser.id(), vehicleId, new ExpenseService.Filter(category, from, to), today);
    }

    @PostMapping("/vehicles/{vehicleId}/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une dépense",
            description = "Pas pour un entretien ou une amélioration : leur coût est déjà compté.")
    Created create(@PathVariable UUID vehicleId, @Valid @RequestBody ExpenseDraft draft) {
        return new Created(service.create(currentUser.id(), vehicleId, draft));
    }

    @PutMapping("/expenses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Modifier une dépense saisie à la main")
    void update(@PathVariable UUID id, @Valid @RequestBody ExpenseDraft draft) {
        service.update(currentUser.id(), id, draft);
    }

    @DeleteMapping("/expenses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une dépense saisie à la main")
    void delete(@PathVariable UUID id) {
        service.delete(currentUser.id(), id);
    }
}
