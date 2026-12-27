package com.scope.projects.internal;

import com.scope.projects.internal.ProjectDtos.CreateProjectRequest;
import com.scope.projects.internal.ProjectDtos.ProgressResponse;
import com.scope.projects.internal.ProjectDtos.ProjectResponse;
import com.scope.projects.internal.ProjectDtos.SubtaskResponse;
import com.scope.projects.internal.ProjectDtos.UpdateProjectRequest;
import com.scope.workitems.TagIndex;
import com.scope.workitems.TagIndexService;
import com.scope.workitems.WorkItemNotFoundException;
import com.scope.workitems.WorkItemType;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cas d'usage de la page Projets. Toutes les opérations portent sur les projets
 * de l'utilisateur connecté : un projet d'autrui est « introuvable ».
 */
@Service
class ProjectService {

    /** En cours, idées, en pause, finis (ordre de {@code sortProjects}). */
    private static final List<ProjectStatus> STATUS_ORDER =
            List.of(ProjectStatus.ACTIVE, ProjectStatus.IDEA, ProjectStatus.PAUSED, ProjectStatus.DONE);

    /** Statut, puis ordre choisi ; les projets pas encore placés : les plus récents d'abord. */
    static final Comparator<Project> DISPLAY_ORDER = Comparator
            .comparingInt((Project project) -> STATUS_ORDER.indexOf(project.getStatus()))
            .thenComparingInt(Project::getPosition)
            .thenComparing(Project::getCreatedAt, Comparator.reverseOrder());

    private final ProjectRepository projects;
    private final TagIndexService tagIndexService;
    private final Clock clock;

    ProjectService(ProjectRepository projects, TagIndexService tagIndexService, Clock clock) {
        this.projects = projects;
        this.tagIndexService = tagIndexService;
        this.clock = clock;
    }

    /** Projets de l'utilisateur dans l'ordre d'affichage, avec sous-tâches et étiquettes. */
    @Transactional(readOnly = true)
    List<ProjectResponse> list(UUID ownerId) {
        var index = tagIndexService.indexFor(ownerId);
        return projects.findByOwnerId(ownerId).stream()
                .sorted(DISPLAY_ORDER)
                .map(project -> toResponse(project, index))
                .toList();
    }

    @Transactional
    ProjectResponse create(UUID ownerId, CreateProjectRequest request) {
        var status = request.status() != null ? request.status() : ProjectStatus.IDEA;
        var project = projects.save(Project.create(ownerId, request.title(), status, clock.instant()));
        return toResponse(project, tagIndexService.indexFor(ownerId));
    }

    /** Applique l'état envoyé par la carte ou la fenêtre d'édition, sous-tâches comprises. */
    @Transactional
    ProjectResponse update(UUID ownerId, UUID id, UpdateProjectRequest request) {
        var project = load(ownerId, id);
        var now = clock.instant();
        project.rename(request.title(), now);
        project.changeStatus(request.status(), now);
        project.changeDeadline(request.deadline(), now);
        project.replaceSubtasks(request.subtaskDrafts(), now);
        projects.flush();
        return toResponse(project, tagIndexService.indexFor(ownerId));
    }

    /**
     * Remplace ou retire le logo d'un projet. Séparé de {@link #update} pour ne pas
     * renvoyer l'image à chaque étape cochée.
     *
     * @param logo image en « data URL », {@code null} pour revenir aux initiales
     */
    @Transactional
    ProjectResponse changeLogo(UUID ownerId, UUID id, @Nullable String logo) {
        var project = load(ownerId, id);
        project.changeLogo(logo, clock.instant());
        projects.flush();
        return toResponse(project, tagIndexService.indexFor(ownerId));
    }

    /** Supprime le projet et ses sous-tâches. */
    @Transactional
    void delete(UUID ownerId, UUID id) {
        projects.delete(load(ownerId, id));
    }

    private Project load(UUID ownerId, UUID id) {
        return projects.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new WorkItemNotFoundException(WorkItemType.PROJECT, id));
    }

    private static ProjectResponse toResponse(Project project, TagIndex index) {
        var subtasks = project.getSubtasks().stream()
                .map(s -> new SubtaskResponse(s.getId(), s.getTitle(), s.getStatus()))
                .toList();
        var progress = project.progress();
        return new ProjectResponse(project.getId(), project.getTitle(), project.getStatus(),
                project.getDeadline().orElse(null), project.getLogo().orElse(null), project.isClosed(), project.getPosition(), subtasks,
                new ProgressResponse(progress.done(), progress.total(), progress.percent()),
                index.labelledTagsOf(project.getTitle()), project.getCreatedAt(), project.getUpdatedAt());
    }
}
