package com.scope.workitems;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Ligne de la carte « Deadlines du mois ».
 *
 * @param type type de l'élément (pour ouvrir la bonne modale d'édition)
 * @param id identifiant de l'élément
 * @param title libellé affiché
 * @param deadline échéance
 * @param days jours restants : 0 = aujourd'hui, négatif = en retard
 */
public record UpcomingDeadline(WorkItemType type, UUID id, String title, LocalDate deadline, long days) {
}
