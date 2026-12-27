package com.scope.projects.internal;

import com.scope.identity.CurrentUser;
import com.scope.projects.internal.ProjectDtos.CreateProjectRequest;
import com.scope.projects.internal.ProjectDtos.ProjectResponse;
import com.scope.projects.internal.ProjectDtos.UpdateLogoRequest;
import com.scope.projects.internal.ProjectDtos.UpdateProjectRequest;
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

/** API de la page Projets. */
@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Projets", description = "Kanban des projets et idées, avec sous-tâches")
class ProjectController {

    private final ProjectService projectService;
    private final CurrentUser currentUser;

    ProjectController(ProjectService projectService, CurrentUser currentUser) {
        this.projectService = projectService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Lister mes projets",
            description = "En cours, idées, en pause, finis ; puis dans l'ordre choisi sur le kanban.")
    List<ProjectResponse> list() {
        return projectService.list(currentUser.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un projet")
    ProjectResponse create(@Valid @RequestBody CreateProjectRequest request) {
        return projectService.create(currentUser.id(), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un projet",
            description = "Remplace titre, statut, échéance et sous-tâches (dans l'ordre envoyé). "
                    + "404 si le projet n'existe pas pour l'utilisateur.")
    ProjectResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateProjectRequest request) {
        return projectService.update(currentUser.id(), id, request);
    }

    @PutMapping("/{id}/logo")
    @Operation(summary = "Changer le logo d'un projet",
            description = "Image PNG, JPEG ou WebP en « data URL », 100 000 caractères au plus.")
    ProjectResponse updateLogo(@PathVariable UUID id, @Valid @RequestBody UpdateLogoRequest request) {
        return projectService.changeLogo(currentUser.id(), id, request.logo());
    }

    @DeleteMapping("/{id}/logo")
    @Operation(summary = "Retirer le logo d'un projet", description = "Le projet affiche alors ses initiales.")
    ProjectResponse removeLogo(@PathVariable UUID id) {
        return projectService.changeLogo(currentUser.id(), id, null);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un projet et ses sous-tâches")
    void delete(@PathVariable UUID id) {
        projectService.delete(currentUser.id(), id);
    }
}
