package com.scope.workitems;

/**
 * Étiquette présente chez l'utilisateur, pour la barre de filtre.
 *
 * @param key clé normalisée (minuscules, sans accents), utilisée pour filtrer
 * @param label libellé affiché (casse la plus fréquente)
 * @param count nombre d'éléments qui la portent
 */
public record TagCount(String key, String label, int count) {
}
