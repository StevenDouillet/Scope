package com.scope.workitems.internal;

import com.scope.workitems.WorkItemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

/**
 * Décompte des éléments d'un type, pour les indicateurs de la vue d'ensemble.
 *
 * @param type type d'élément
 * @param total nombre d'éléments
 * @param open éléments non clos (tâche non terminée, projet non fini, candidature non refusée)
 * @param byStatus nombre par statut, chaque statut du type présent (0 compris), dans l'ordre d'affichage
 */
@Schema(description = "Décompte des éléments d'un type")
record WorkItemStats(WorkItemType type, long total, long open, Map<String, Long> byStatus) {
}
