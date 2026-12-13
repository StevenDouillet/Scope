package com.scope.workitems;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Étiquette affichée sur un élément.
 *
 * @param key clé normalisée, sert au filtre
 * @param label libellé affiché
 */
@Schema(description = "Étiquette d'un élément")
public record ItemTag(@Schema(description = "Clé normalisée, sert au filtre") String key, String label) {
}
