package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

/**
 * Échéance saisie. Avec une périodicité, la prochaine date est calculée depuis la dernière
 * réalisation ; sans, elle est donnée par {@code dueOn} et {@code dueKm}.
 *
 * @param lastOn dernière réalisation, aujourd'hui par défaut
 * @param lastKm kilométrage à ce moment, celui du véhicule par défaut
 * @param leadDays anticipation de l'alerte en jours
 * @param leadKm anticipation de l'alerte en kilomètres
 */
@Schema(description = "Entretien prévu, récurrent ou rappel")
record ScheduleDraft(
        @NotNull MaintenanceType type,
        @Size(max = 200) @Nullable String title,
        @Size(max = 10_000) @Nullable String description,
        @Positive @Max(600) @Nullable Integer intervalMonths,
        @Positive @Max(VehicleSheet.MAX_MILEAGE_KM) @Nullable Integer intervalKm,
        @Nullable LocalDate lastOn,
        @PositiveOrZero @Max(VehicleSheet.MAX_MILEAGE_KM) @Nullable Integer lastKm,
        @Nullable LocalDate dueOn,
        @PositiveOrZero @Max(VehicleSheet.MAX_MILEAGE_KM) @Nullable Integer dueKm,
        @PositiveOrZero @Max(3650) @Nullable Integer leadDays,
        @PositiveOrZero @Max(VehicleSheet.MAX_MILEAGE_KM) @Nullable Integer leadKm) {

    static final int DEFAULT_LEAD_DAYS = 30;
    static final int DEFAULT_LEAD_KM = 1000;
}
