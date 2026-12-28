package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Document saisi.
 *
 * @param reminderDays rappel avant expiration, en jours ; absent, aucune alerte
 * @param fileIds pages ou photos déjà envoyées, dans l'ordre
 */
@Schema(description = "Document d'un véhicule")
record DocumentDraft(
        @NotNull DocumentKind kind,
        @Size(max = 200) @Nullable String title,
        @Size(max = 10_000) @Nullable String description,
        @Nullable LocalDate issuedOn,
        @Nullable LocalDate expiresOn,
        @PositiveOrZero @Max(3650) @Nullable Integer reminderDays,
        @Size(max = AttachmentService.MAX_FILES) @Nullable List<@NotNull UUID> fileIds) {
}
