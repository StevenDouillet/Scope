package com.scope.jobsearch.internal;

import com.scope.identity.CurrentUser;
import com.scope.jobsearch.internal.JobApplicationDtos.CreateJobApplicationRequest;
import com.scope.jobsearch.internal.JobApplicationDtos.JobApplicationResponse;
import com.scope.jobsearch.internal.JobApplicationDtos.UpdateJobApplicationRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API de la page Recherche d'emploi. */
@RestController
@RequestMapping("/api/v1/job-applications")
@Tag(name = "Recherche d'emploi", description = "Candidatures et relances")
class JobApplicationController {

    private final JobApplicationService service;
    private final CurrentUser currentUser;

    JobApplicationController(JobApplicationService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Lister mes candidatures",
            description = "Offres, entretiens, postulées, à postuler, refusées ; puis dans l'ordre choisi sur le kanban.")
    List<JobApplicationResponse> list() {
        return service.list(currentUser.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une candidature")
    JobApplicationResponse create(@Valid @RequestBody CreateJobApplicationRequest request) {
        return service.create(currentUser.id(), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une candidature",
            description = "Remplace entreprise, poste, lien, notes, étape et échéance. "
                    + "404 si la candidature n'existe pas pour l'utilisateur.")
    JobApplicationResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateJobApplicationRequest request) {
        return service.update(currentUser.id(), id, request);
    }

    @PostMapping("/{id}/follow-ups")
    @Operation(summary = "Noter une relance", description = "« J'ai relancé » : compte comme un mouvement.")
    JobApplicationResponse recordFollowUp(@PathVariable UUID id) {
        return service.recordFollowUp(currentUser.id(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une candidature")
    void delete(@PathVariable UUID id) {
        service.delete(currentUser.id(), id);
    }
}
