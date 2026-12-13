package com.scope.tasks.internal;

import com.scope.tasks.internal.TaskDtos.CreateTaskRequest;
import com.scope.tasks.internal.TaskDtos.TagResponse;
import com.scope.tasks.internal.TaskDtos.TaskResponse;
import com.scope.tasks.internal.TaskDtos.UpdateTaskRequest;
import com.scope.workitems.TagIndex;
import com.scope.workitems.TagIndexService;
import com.scope.workitems.WorkItemNotFoundException;
import com.scope.workitems.WorkItemType;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cas d'usage de la page Tâches. Toutes les opérations portent sur les tâches
 * de l'utilisateur connecté : une tâche d'autrui est « introuvable ».
 */
@Service
class TaskService {

    /** En cours, à faire, en attente, terminées (ordre de {@code sortTasks}). */
    private static final List<TaskStatus> STATUS_ORDER =
            List.of(TaskStatus.DOING, TaskStatus.TODO, TaskStatus.WAITING, TaskStatus.DONE);

    /** Statut, puis prioritaires, puis les plus récentes. */
    static final Comparator<Task> DISPLAY_ORDER = Comparator
            .comparingInt((Task task) -> STATUS_ORDER.indexOf(task.getStatus()))
            .thenComparing(Task::isPriority, Comparator.reverseOrder())
            .thenComparing(Task::getCreatedAt, Comparator.reverseOrder());

    private final TaskRepository tasks;
    private final TagIndexService tagIndexService;
    private final Clock clock;

    TaskService(TaskRepository tasks, TagIndexService tagIndexService, Clock clock) {
        this.tasks = tasks;
        this.tagIndexService = tagIndexService;
        this.clock = clock;
    }

    /** Tâches de l'utilisateur dans l'ordre d'affichage, avec leurs étiquettes. */
    @Transactional(readOnly = true)
    List<TaskResponse> list(UUID ownerId) {
        var index = tagIndexService.indexFor(ownerId);
        return tasks.findByOwnerId(ownerId).stream()
                .sorted(DISPLAY_ORDER)
                .map(task -> toResponse(task, index))
                .toList();
    }

    @Transactional
    TaskResponse create(UUID ownerId, CreateTaskRequest request) {
        var status = request.status() != null ? request.status() : TaskStatus.TODO;
        var task = tasks.save(Task.create(ownerId, request.title(), status, request.isPriority(), clock.instant()));
        return toResponse(task, tagIndexService.indexFor(ownerId));
    }

    /** Applique l'état envoyé par la fenêtre d'édition ou par une action rapide de la carte. */
    @Transactional
    TaskResponse update(UUID ownerId, UUID id, UpdateTaskRequest request) {
        var task = load(ownerId, id);
        var now = clock.instant();
        task.rename(request.title(), now);
        task.changeStatus(request.status(), now);
        task.changePriority(request.priority(), now);
        task.changeDeadline(request.deadline(), now);
        tasks.flush();
        return toResponse(task, tagIndexService.indexFor(ownerId));
    }

    @Transactional
    void delete(UUID ownerId, UUID id) {
        tasks.delete(load(ownerId, id));
    }

    private Task load(UUID ownerId, UUID id) {
        return tasks.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new WorkItemNotFoundException(WorkItemType.TASK, id));
    }

    private static TaskResponse toResponse(Task task, TagIndex index) {
        var tags = index.tagsOf(task.getTitle()).stream()
                .map(key -> new TagResponse(key, index.labels().getOrDefault(key, key)))
                .toList();
        return new TaskResponse(task.getId(), task.getTitle(), task.getStatus(), task.isPriority(),
                task.getDeadline().orElse(null), task.isClosed(), tags, task.getCreatedAt(), task.getUpdatedAt());
    }
}
