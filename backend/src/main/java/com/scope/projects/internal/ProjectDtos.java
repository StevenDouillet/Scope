package com.scope.projects.internal;

import com.scope.workitems.ItemTag;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Contrats JSON de l'API des projets. */
final class ProjectDtos {

    /** Limite de sous-tâches par projet, pour borner la taille d'une requête. */
    static final int MAX_SUBTASKS = 200;

    /** Images matricielles seulement : un SVG peut contenir du script. */
    static final String LOGO_PATTERN = "data:image/(png|jpeg|webp);base64,[A-Za-z0-9+/]+={0,2}";

    private ProjectDtos() {
    }

    @Schema(description = "Nouveau projet")
    record CreateProjectRequest(
            @NotBlank @Size(max = Project.MAX_TITLE_LENGTH) String title,
            @Schema(description = "Colonne de départ, « Idée » par défaut") @Nullable ProjectStatus status) {
    }

    @Schema(description = "Sous-tâche d'un projet")
    record SubtaskPayload(
            @Schema(description = "Identifiant d'une sous-tâche existante ; absent pour en créer une") @Nullable UUID id,
            @NotBlank @Size(max = Project.MAX_TITLE_LENGTH) String title,
            @Schema(description = "Colonne du kanban du projet") @NotNull SubtaskStatus status) {
    }

    @Schema(description = "État complet d'un projet après modification")
    record UpdateProjectRequest(
            @NotBlank @Size(max = Project.MAX_TITLE_LENGTH) String title,
            @NotNull ProjectStatus status,
            @Schema(description = "Échéance AAAA-MM-JJ ; null pour la retirer") @Nullable LocalDate deadline,
            @Schema(description = "Sous-tâches dans l'ordre d'affichage")
            @NotNull @Size(max = MAX_SUBTASKS) List<@Valid @NotNull SubtaskPayload> subtasks) {

        List<SubtaskDraft> subtaskDrafts() {
            return subtasks.stream().map(s -> new SubtaskDraft(s.id(), s.title(), s.status())).toList();
        }
    }

    @Schema(description = "Nouveau logo d'un projet")
    record UpdateLogoRequest(
            @Schema(description = "Image PNG, JPEG ou WebP en « data URL », réduite par le client",
                    example = "data:image/png;base64,iVBORw0KGgo=")
            @NotNull @Size(max = Project.MAX_LOGO_LENGTH) @Pattern(regexp = LOGO_PATTERN) String logo) {
    }

    @Schema(description = "Sous-tâche")
    record SubtaskResponse(UUID id, String title, SubtaskStatus status) {
    }

    @Schema(description = "Avancement d'après les sous-tâches")
    record ProgressResponse(int done, int total, double percent) {
    }

    @Schema(description = "Projet")
    record ProjectResponse(
            UUID id,
            String title,
            ProjectStatus status,
            @Nullable LocalDate deadline,
            @Schema(description = "Logo en « data URL » ; null pour afficher les initiales") @Nullable String logo,
            @Schema(description = "Vrai si le projet est fini") boolean closed,
            @Schema(description = "Rang dans la colonne ; 0 = pas placée, en tête") int position,
            List<SubtaskResponse> subtasks,
            ProgressResponse progress,
            @Schema(description = "Étiquettes automatiques du titre") List<ItemTag> tags,
            Instant createdAt,
            Instant updatedAt) {
    }
}
