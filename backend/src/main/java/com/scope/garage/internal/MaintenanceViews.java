package com.scope.garage.internal;

import com.scope.files.StoredFile;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Vues JSON des entretiens et des échéances. */
final class MaintenanceViews {

    private MaintenanceViews() {
    }

    /**
     * Entretien réalisé.
     */
    @Schema(description = "Entretien réalisé")
    record MaintenanceView(
            UUID id,
            UUID vehicleId,
            @Nullable UUID scheduleId,
            MaintenanceType type,
            @Nullable String title,
            @Nullable String description,
            LocalDate doneOn,
            @Nullable Integer mileageKm,
            boolean selfMade,
            @Nullable String provider,
            @Nullable String parts,
            @Nullable BigDecimal partsCost,
            @Nullable BigDecimal laborCost,
            @Nullable BigDecimal totalCost,
            @Nullable String notes,
            List<StoredFile> files) {
    }

    /**
     * Échéance et son état du jour.
     *
     * @param state état calculé ; absent si elle est désactivée ou si ses critères ne sont pas suivis
     */
    @Schema(description = "Échéance : règle, dernière réalisation et état du jour")
    record ScheduleView(
            UUID id,
            UUID vehicleId,
            MaintenanceType type,
            @Nullable String title,
            @Nullable String description,
            @Nullable Integer intervalMonths,
            @Nullable Integer intervalKm,
            @Nullable LocalDate lastOn,
            @Nullable Integer lastKm,
            @Nullable LocalDate dueOn,
            @Nullable Integer dueKm,
            int leadDays,
            int leadKm,
            boolean recurring,
            boolean active,
            @Nullable DueItem state) {
    }
}
