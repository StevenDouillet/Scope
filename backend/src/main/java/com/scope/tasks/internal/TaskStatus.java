package com.scope.tasks.internal;

/** Colonne du kanban des tâches. */
enum TaskStatus {
    TODO, DOING, WAITING, DONE;

    /** Cycle du badge de statut : À faire → En cours → En attente → À faire. */
    TaskStatus next() {
        return switch (this) {
            case TODO -> DOING;
            case DOING -> WAITING;
            case WAITING, DONE -> TODO;
        };
    }
}
