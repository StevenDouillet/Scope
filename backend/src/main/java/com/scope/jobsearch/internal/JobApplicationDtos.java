package com.scope.jobsearch.internal;

import com.scope.shared.WebUrl;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Contrats JSON de l'API des candidatures. */
final class JobApplicationDtos {

    private JobApplicationDtos() {
    }

    @Schema(description = "Nouvelle candidature")
    record CreateJobApplicationRequest(
            @NotBlank @Size(max = JobApplication.MAX_NAME_LENGTH) String company,
            @Schema(description = "Poste, facultatif") @Nullable @Size(max = JobApplication.MAX_NAME_LENGTH) String role,
            @Schema(description = "Lien de l'offre, complété en https:// si besoin")
            @Nullable @Size(max = JobApplication.MAX_URL_LENGTH) @WebUrl String url,
            @Schema(description = "Étape de départ, « Postulé » par défaut") @Nullable JobApplicationStatus status) {
    }

    @Schema(description = "État complet d'une candidature après modification")
    record UpdateJobApplicationRequest(
            @NotBlank @Size(max = JobApplication.MAX_NAME_LENGTH) String company,
            @NotNull @Size(max = JobApplication.MAX_NAME_LENGTH) String role,
            @NotNull @Size(max = JobApplication.MAX_URL_LENGTH) @WebUrl String url,
            @NotNull @Size(max = JobApplication.MAX_NOTES_LENGTH) String notes,
            @Schema(description = "Un changement d'étape compte comme un mouvement") @NotNull JobApplicationStatus status,
            @Schema(description = "Échéance AAAA-MM-JJ ; null pour la retirer") @Nullable LocalDate deadline) {
    }

    @Schema(description = "Candidature")
    record JobApplicationResponse(
            UUID id,
            String company,
            String role,
            String url,
            String notes,
            JobApplicationStatus status,
            @Schema(description = "Date du premier envoi, absente tant qu'on n'a pas postulé") @Nullable Instant appliedAt,
            @Schema(description = "Dernier mouvement : candidature, relance ou changement d'étape") Instant lastActivityAt,
            @Nullable LocalDate deadline,
            @Schema(description = "Vrai si la candidature est refusée") boolean closed,
            @Schema(description = "Rang dans la colonne ; 0 = pas placée, en tête") int position,
            Instant createdAt,
            Instant updatedAt) {
    }
}
