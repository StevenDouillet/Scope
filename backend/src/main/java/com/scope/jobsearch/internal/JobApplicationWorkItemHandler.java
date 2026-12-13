package com.scope.jobsearch.internal;

import com.scope.workitems.RepositoryWorkItemHandler;
import com.scope.workitems.WorkItemType;
import java.time.Clock;
import org.springframework.stereotype.Component;

/** Opérations communes appliquées aux candidatures. */
@Component
class JobApplicationWorkItemHandler extends RepositoryWorkItemHandler<JobApplication> {

    JobApplicationWorkItemHandler(JobApplicationRepository repository, Clock clock) {
        super(WorkItemType.JOB_APPLICATION, JobApplicationStatus.values(), repository, clock);
    }
}
