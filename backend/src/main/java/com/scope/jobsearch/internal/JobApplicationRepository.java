package com.scope.jobsearch.internal;

import com.scope.workitems.WorkItemRepository;

/** Accès aux candidatures, toujours filtré par propriétaire. */
interface JobApplicationRepository extends WorkItemRepository<JobApplication> {
}
