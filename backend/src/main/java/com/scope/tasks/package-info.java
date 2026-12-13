/**
 * Tâches du quotidien : kanban À faire / En cours / En attente / Terminée,
 * priorité, échéance.
 *
 * <p>Implémente {@link com.scope.workitems.WorkItemHandler} pour le type
 * {@code TASK}, expose l'API {@code /api/v1/tasks} et crée les tâches d'exemple
 * d'un nouvel utilisateur ({@link com.scope.identity.NewUserInitializer}).</p>
 */
@ApplicationModule(displayName = "Tasks")
package com.scope.tasks;

import org.springframework.modulith.ApplicationModule;
