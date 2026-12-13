package com.scope.tasks.internal;

import com.scope.workitems.WorkItemRepository;

/** Accès aux tâches, toujours filtré par propriétaire. */
interface TaskRepository extends WorkItemRepository<Task> {
}
