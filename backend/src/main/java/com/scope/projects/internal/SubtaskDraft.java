package com.scope.projects.internal;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * État voulu d'une sous-tâche lors d'une modification de projet.
 *
 * @param id identifiant d'une sous-tâche existante, {@code null} pour en créer une
 * @param title libellé
 * @param status colonne du kanban
 */
record SubtaskDraft(@Nullable UUID id, String title, SubtaskStatus status) {
}
