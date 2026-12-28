package com.scope.garage.internal;

import com.scope.garage.internal.GarageSummaryService.GarageSummary;
import com.scope.garage.internal.VehicleViews.UsageProfile;
import com.scope.identity.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Vues sur tout le garage. {@code today} est la date du jour de l'utilisateur (AAAA-MM-JJ). */
@RestController
@RequestMapping("/api/v1/garage")
@Tag(name = "Garage", description = "Véhicules, entretiens, dépenses, améliorations et documents")
class GarageController {

    private final GarageSummaryService service;
    private final CurrentUser currentUser;

    GarageController(GarageSummaryService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/summary")
    @Operation(summary = "Synthèse du parc", description = "Nombre de véhicules, alertes et prochaines échéances.")
    GarageSummary summary(@RequestParam LocalDate today) {
        return service.summary(currentUser.id(), today);
    }

    @GetMapping("/alerts")
    @Operation(summary = "Alertes",
            description = "Échéances proches ou dépassées, de la plus urgente à la moins urgente.")
    List<DueItem> alerts(@RequestParam LocalDate today) {
        return service.alerts(currentUser.id(), today);
    }

    @GetMapping("/usages")
    @Operation(summary = "Usages", description = "Suivis proposés pour chaque usage de véhicule.")
    List<UsageProfile> usages() {
        return Stream.of(VehicleUsage.values()).map(u -> new UsageProfile(u, u.defaultFeatures())).toList();
    }
}
