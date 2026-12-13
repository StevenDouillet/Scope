package com.scope.tasks.internal;

import com.scope.identity.NewUserInitializer;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Tâches d'exemple créées à la première connexion (F-18), qui expliquent
 * comment utiliser le kanban. Mêmes libellés que l'application existante.
 */
@Component
class DefaultTasksInitializer implements NewUserInitializer {

    private final TaskRepository tasks;
    private final Clock clock;

    DefaultTasksInitializer(TaskRepository tasks, Clock clock) {
        this.tasks = tasks;
        this.clock = clock;
    }

    @Override
    public void initialize(UUID userId) {
        var now = clock.instant();
        // Créées à une milliseconde d'écart : la plus récente (prioritaire) s'affiche en premier.
        tasks.saveAll(List.of(
                Task.create(userId, "Double-clique sur une tâche pour la modifier", TaskStatus.TODO, false,
                        now.minusMillis(2)),
                Task.create(userId, "Clique sur le statut pour passer en cours ou en attente", TaskStatus.TODO, true,
                        now.minusMillis(1))));
    }
}
