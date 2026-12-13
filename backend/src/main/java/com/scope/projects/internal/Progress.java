package com.scope.projects.internal;

/**
 * Avancement d'un projet d'après ses sous-tâches.
 *
 * @param done sous-tâches cochées
 * @param total nombre de sous-tâches
 * @param percent pourcentage, 0 sans sous-tâche
 */
record Progress(int done, int total, double percent) {

    static Progress of(int done, int total) {
        return new Progress(done, total, total == 0 ? 0 : done * 100.0 / total);
    }
}
