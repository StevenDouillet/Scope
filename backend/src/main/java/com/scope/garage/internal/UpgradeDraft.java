package com.scope.garage.internal;

import com.scope.shared.WebUrl;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Amélioration saisie ; seuls le titre et le statut sont obligatoires. */
@Schema(description = "Amélioration : idée, pièce à acheter ou projet complet")
record UpgradeDraft(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 10_000) @Nullable String description,
        @Nullable UpgradeCategory category,
        @Nullable UpgradePriority priority,
        @NotNull UpgradeStatus status,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) @Nullable BigDecimal estimatedCost,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) @Nullable BigDecimal actualCost,
        @Size(max = 200) @Nullable String supplier,
        @Size(max = 200) @Nullable String partReference,
        @Size(max = 2000) @WebUrl @Nullable String productUrl,
        @Size(max = 10_000) @Nullable String notes,
        @Nullable LocalDate doneOn,
        @Size(max = AttachmentService.MAX_FILES) @Nullable List<@NotNull UUID> fileIds) {
}
