package com.scope.tasks.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Contrats JSON de l'API des tâches. */
final class TaskDtos {

    private TaskDtos() {
    }

    @Schema(description = "Nouvelle tâche")
    record CreateTaskRequest(
            @NotBlank @Size(max = Task.MAX_TITLE_LENGTH) String title,
            @Schema(description = "Tâche prioritaire, faux par défaut") @Nullable Boolean priority,
            @Schema(description = "Colonne de départ, « À faire » par défaut") @Nullable TaskStatus status) {

        boolean isPriority() {
            return Boolean.TRUE.equals(priority);
        }
    }

    @Schema(description = "État complet d'une tâche après modification")
    record UpdateTaskRequest(
            @NotBlank @Size(max = Task.MAX_TITLE_LENGTH) String title,
            @NotNull TaskStatus status,
            @NotNull Boolean priority,
            @Schema(description = "Échéance AAAA-MM-JJ ; null pour la retirer") @Nullable LocalDate deadline) {
    }

    @Schema(description = "Étiquette d'un élément")
    record TagResponse(@Schema(description = "Clé normalisée, sert au filtre") String key, String label) {
    }

    @Schema(description = "Tâche")
    record TaskResponse(
            UUID id,
            String title,
            TaskStatus status,
            boolean priority,
            @Nullable LocalDate deadline,
            @Schema(description = "Vrai si la tâche est terminée") boolean closed,
            @Schema(description = "Étiquettes automatiques du titre") List<TagResponse> tags,
            Instant createdAt,
            Instant updatedAt) {
    }
}
