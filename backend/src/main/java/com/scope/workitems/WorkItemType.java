package com.scope.workitems;

/** Types d'éléments de travail, un par module métier. */
public enum WorkItemType {
    /** Tâche du quotidien (module {@code tasks}). */
    TASK,
    /** Projet ou idée, avec sous-tâches (module {@code projects}). */
    PROJECT,
    /** Candidature à une offre d'emploi (module {@code jobsearch}). */
    JOB_APPLICATION
}
