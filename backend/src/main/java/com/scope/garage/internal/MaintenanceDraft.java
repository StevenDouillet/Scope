package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Entretien réalisé, tel que saisi.
 *
 * @param mileageKm kilométrage à la réalisation ; celui du véhicule avance s'il est plus élevé
 * @param selfMade fait maison plutôt que par un professionnel
 * @param parts pièces utilisées et références
 * @param totalCost total ; à défaut, pièces + main-d'œuvre
 * @param fileIds factures et photos déjà envoyées, dans l'ordre
 */
@Schema(description = "Entretien réalisé")
record MaintenanceDraft(
        @NotNull MaintenanceType type,
        @Size(max = 200) @Nullable String title,
        @Size(max = 10_000) @Nullable String description,
        @NotNull LocalDate doneOn,
        @PositiveOrZero @Max(VehicleSheet.MAX_MILEAGE_KM) @Nullable Integer mileageKm,
        boolean selfMade,
        @Size(max = 200) @Nullable String provider,
        @Size(max = 10_000) @Nullable String parts,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) @Nullable BigDecimal partsCost,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) @Nullable BigDecimal laborCost,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) @Nullable BigDecimal totalCost,
        @Size(max = 10_000) @Nullable String notes,
        @Size(max = AttachmentService.MAX_FILES) @Nullable List<@NotNull UUID> fileIds) {
}
