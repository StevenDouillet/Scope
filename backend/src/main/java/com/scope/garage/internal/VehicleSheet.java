package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Fiche d'un véhicule, telle que saisie dans le formulaire.
 *
 * @param condition état actuel, « roulant » par défaut
 * @param features suivis activés ; absents, ceux proposés par l'usage
 * @param mileageKm kilométrage lu aujourd'hui ; ajoute un relevé s'il a changé
 */
@Schema(description = "Fiche complète d'un véhicule")
record VehicleSheet(
        @NotNull @Valid VehicleIdentity identity,
        @Valid @Nullable VehicleSpecs specs,
        @Valid @Nullable VehicleFinance finance,
        @NotNull VehicleUsage usage,
        @Nullable VehicleCondition condition,
        @Nullable Set<@NotNull VehicleFeature> features,
        @PositiveOrZero @Max(MAX_MILEAGE_KM) @Nullable Integer mileageKm,
        @Size(max = 10_000) @Nullable String notes) {

    static final int MAX_MILEAGE_KM = 9_999_999;
}
