package com.scope.workitems.internal;

import com.scope.workitems.WorkItemType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * Nouvel ordre des cartes d'une colonne de kanban.
 *
 * @param type type des éléments de la colonne
 * @param ids cartes de la colonne, de haut en bas
 */
@Schema(description = "Ordre des cartes d'une colonne de kanban")
record ReorderRequest(
        @NotNull WorkItemType type,
        @Schema(description = "Cartes de la colonne, de haut en bas")
        @NotNull @Size(max = MAX_ITEMS) List<@NotNull UUID> ids) {

    /** Borne la taille d'une requête. */
    static final int MAX_ITEMS = 5000;
}
