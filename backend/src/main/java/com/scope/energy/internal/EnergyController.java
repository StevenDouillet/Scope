package com.scope.energy.internal;

import com.scope.energy.internal.EnergyDtos.Connection;
import com.scope.energy.internal.EnergyDtos.Status;
import com.scope.identity.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API de la page Énergie. */
@RestController
@RequestMapping("/api/v1/energy")
@Tag(name = "Énergie", description = "Consommation électrique du compteur Linky")
class EnergyController {

    private final EnergyService service;
    private final CurrentUser currentUser;

    EnergyController(EnergyService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/meter")
    @Operation(summary = "Lire l'état du compteur", description = "Son jeton, secret, n'est jamais renvoyé.")
    Status status() {
        return service.status(currentUser.id());
    }

    @PutMapping("/meter")
    @Operation(summary = "Relier un compteur ou remplacer son jeton",
            description = "Importe aussitôt l'historique, ce qui prend quelques secondes.")
    Status connect(@Valid @RequestBody Connection connection) {
        return service.connect(currentUser.id(), connection.token());
    }

    @DeleteMapping("/meter")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Oublier le compteur et ses mesures")
    void disconnect() {
        service.disconnect(currentUser.id());
    }

    @PutMapping("/tariff")
    @Operation(summary = "Changer le tarif", description = "Sert à estimer le coût, même passé.")
    Status changeTariff(@Valid @RequestBody Tariff tariff) {
        return service.changeTariff(currentUser.id(), tariff);
    }

    @PostMapping("/sync")
    @Operation(summary = "Lire les nouvelles mesures",
            description = "Sans effet si elles sont déjà lues : Enedis publie la veille une fois par jour, vers 8 h.")
    Status sync() {
        return service.sync(currentUser.id());
    }

    @GetMapping("/report")
    @Operation(summary = "Lire la consommation d'une période",
            description = "Période contenant `date` ; par défaut, celle du dernier jour connu.")
    EnergyReport report(@RequestParam Period period, @RequestParam(required = false) @Nullable LocalDate date) {
        return service.report(currentUser.id(), period, date);
    }
}
