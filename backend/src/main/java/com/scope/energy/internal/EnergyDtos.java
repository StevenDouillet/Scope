package com.scope.energy.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

/** Contrats JSON du compteur. */
final class EnergyDtos {

    private EnergyDtos() {
    }

    /** Jeton obtenu sur conso.boris.sh ; il contient le numéro du compteur. */
    @Schema(description = "Compteur à relier")
    record Connection(@NotBlank @Size(max = 4000) String token) {
    }

    /** État du module ; {@code meter} est absent tant qu'aucun compteur n'est relié. */
    @Schema(description = "Compteur relié, s'il y en a un")
    record Status(@Nullable MeterView meter) {
    }

    /**
     * Compteur relié, sans son jeton, qui est un secret.
     *
     * @param pointId numéro du compteur, réduit à ses quatre derniers chiffres
     * @param accessUntil fin de l'autorisation donnée à Enedis
     * @param firstDay plus ancien jour connu
     * @param lastDay dernier jour connu
     * @param lastLoadDay dernier jour dont la courbe de charge est connue
     * @param problem message si la dernière lecture a échoué
     */
    @Schema(description = "Compteur relié")
    record MeterView(String pointId, Instant accessUntil, @Nullable LocalDate firstDay, @Nullable LocalDate lastDay,
            @Nullable LocalDate lastLoadDay, @Nullable Tariff tariff, @Nullable String problem) {
    }
}
