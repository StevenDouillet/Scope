package com.scope.modules;

/**
 * Modules désactivables, dans l'ordre d'affichage des Réglages.
 *
 * <p>Seule déclaration côté serveur : un nouveau module s'ajoute ici et il est activé par
 * défaut pour tout le monde. La vue d'ensemble et les Réglages n'y figurent pas, car ils
 * restent toujours accessibles. Le nom est stocké en base : ne pas le renommer.</p>
 */
public enum AppModule {
    WEATHER,
    CALENDAR,
    TASKS,
    PROJECTS,
    JOB_SEARCH,
    GARAGE,
    ENERGY,
    SHORTCUTS
}
