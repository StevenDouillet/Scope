package com.scope.workitems;

import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Vue commune et immuable d'un élément de travail, renvoyée par les handlers.
 *
 * @param id identifiant
 * @param type type de l'élément
 * @param title libellé affiché
 * @param deadline échéance, absente si non renseignée
 * @param closed élément terminé ou refusé
 * @param status code du statut propre au type
 */
public record WorkItemSnapshot(
        UUID id, WorkItemType type, String title, @Nullable LocalDate deadline, boolean closed, String status) {

    /**
     * @param item élément de travail
     * @return sa vue commune
     */
    public static WorkItemSnapshot of(WorkItem item) {
        return new WorkItemSnapshot(item.getId(), item.getType(), item.getTitle(),
                item.getDeadline().orElse(null), item.isClosed(), item.getStatusCode());
    }
}
