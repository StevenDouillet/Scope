package com.scope.tasks.internal;

import com.scope.workitems.RepositoryWorkItemHandler;
import com.scope.workitems.WorkItemType;
import java.time.Clock;
import org.springframework.stereotype.Component;

/** Opérations communes appliquées aux tâches. */
@Component
class TaskWorkItemHandler extends RepositoryWorkItemHandler<Task> {

    TaskWorkItemHandler(TaskRepository repository, Clock clock) {
        super(WorkItemType.TASK, TaskStatus.values(), repository, clock);
    }
}
