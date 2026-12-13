package com.scope.projects.internal;

import com.scope.workitems.RepositoryWorkItemHandler;
import com.scope.workitems.WorkItemType;
import java.time.Clock;
import org.springframework.stereotype.Component;

/** Opérations communes appliquées aux projets. */
@Component
class ProjectWorkItemHandler extends RepositoryWorkItemHandler<Project> {

    ProjectWorkItemHandler(ProjectRepository repository, Clock clock) {
        super(WorkItemType.PROJECT, ProjectStatus.values(), repository, clock);
    }
}
