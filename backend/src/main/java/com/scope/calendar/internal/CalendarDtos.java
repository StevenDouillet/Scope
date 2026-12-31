package com.scope.calendar.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Contrats JSON des calendriers suivis. */
final class CalendarDtos {

    private CalendarDtos() {
    }

    /** Ajout d'un calendrier par son lien ({@code https://} ou {@code webcal://}). */
    @Schema(description = "Calendrier à suivre")
    record NewSource(@NotBlank @Size(max = 100) String name, @NotNull CalendarColor color,
            @NotBlank @Size(max = 2000) String url) {
    }

    /** Présentation d'un calendrier ; son lien ne se modifie pas, il se remplace. */
    @Schema(description = "Présentation d'un calendrier")
    record SourceChanges(@NotBlank @Size(max = 100) String name, @NotNull CalendarColor color,
            @NotNull Boolean visible) {
    }

    /**
     * Calendrier suivi, sans son lien, qui est un secret.
     *
     * @param host site qui fournit le calendrier
     * @param syncedAt dernière lecture réussie
     * @param problem message si la dernière lecture a échoué
     */
    @Schema(description = "Calendrier suivi")
    record SourceView(UUID id, String name, CalendarColor color, boolean visible, String host, Instant syncedAt,
            @Nullable String problem) {

        static SourceView of(CalendarSource source) {
            var failure = source.getFailure();
            return new SourceView(source.getId(), source.getName(), source.getColor(), source.isVisible(),
                    source.getUrl().getHost(), source.getSyncedAt(), failure == null ? null : failure.message());
        }
    }
}
