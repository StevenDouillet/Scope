package com.scope.projects.internal;

import com.scope.workitems.WorkItemRepository;

/** Accès aux projets, toujours filtré par propriétaire. */
interface ProjectRepository extends WorkItemRepository<Project> {
}
