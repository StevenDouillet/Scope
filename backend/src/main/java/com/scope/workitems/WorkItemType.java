package com.scope.workitems;

import com.scope.modules.AppModule;

/** Types d'éléments de travail, un par module métier. */
public enum WorkItemType {
    /** Tâche du quotidien (module {@code tasks}). */
    TASK(AppModule.TASKS),
    /** Projet ou idée, avec sous-tâches (module {@code projects}). */
    PROJECT(AppModule.PROJECTS),
    /** Candidature à une offre d'emploi (module {@code jobsearch}). */
    JOB_APPLICATION(AppModule.JOB_SEARCH);

    private final AppModule module;

    WorkItemType(AppModule module) {
        this.module = module;
    }

    /** Module désactivable qui affiche ce type : désactivé, le type disparaît des vues transverses. */
    public AppModule module() {
        return module;
    }
}
