package com.scope.tasks.internal;

import com.scope.identity.CurrentUser;
import com.scope.tasks.internal.TaskDtos.CreateTaskRequest;
import com.scope.tasks.internal.TaskDtos.TaskResponse;
import com.scope.tasks.internal.TaskDtos.UpdateTaskRequest;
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

/** API de la page Tâches. */
@RestController
@RequestMapping("/api/v1/tasks")
@Tag(name = "Tâches", description = "Kanban des tâches du quotidien")
class TaskController {

    private final TaskService taskService;
    private final CurrentUser currentUser;

    TaskController(TaskService taskService, CurrentUser currentUser) {
        this.taskService = taskService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Lister mes tâches",
            description = "En cours, à faire, en attente, terminées ; puis prioritaires ; puis les plus récentes.")
    List<TaskResponse> list() {
        return taskService.list(currentUser.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer une tâche")
    TaskResponse create(@Valid @RequestBody CreateTaskRequest request) {
        return taskService.create(currentUser.id(), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une tâche",
            description = "Remplace titre, statut, priorité et échéance. 404 si la tâche n'existe pas pour l'utilisateur.")
    TaskResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateTaskRequest request) {
        return taskService.update(currentUser.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une tâche")
    void delete(@PathVariable UUID id) {
        taskService.delete(currentUser.id(), id);
    }
}
