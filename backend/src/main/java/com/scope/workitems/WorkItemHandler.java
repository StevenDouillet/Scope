package com.scope.workitems;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Stratégie implémentée par chaque module métier pour les opérations
 * réellement communes aux trois types d'éléments.
 *
 * <p>Le registre interne vérifie au démarrage qu'il existe exactement un handler
 * par {@link WorkItemType}.</p>
 */
public interface WorkItemHandler {

    /** Type d'élément pris en charge. */
    WorkItemType getSupportedType();

    /** Codes des statuts du type, dans l'ordre d'affichage (colonnes du kanban). */
    List<String> getStatuses();

    /** Tous les éléments de l'utilisateur (index d'étiquettes, statistiques). */
    List<WorkItemSnapshot> findAll(UUID ownerId);

    /** Éléments <strong>non clos</strong> dont l'échéance tombe au plus tard le {@code until}. */
    List<WorkItemSnapshot> findOpenWithDeadlineUntil(UUID ownerId, LocalDate until);

    /**
     * Pose ou retire l'échéance d'un élément de l'utilisateur.
     *
     * @throws WorkItemNotFoundException si l'élément n'existe pas pour cet utilisateur
     */
    void changeDeadline(UUID ownerId, UUID id, @Nullable LocalDate deadline);

    /**
     * Range les cartes d'une colonne du kanban dans l'ordre donné.
     *
     * <p>Un identifiant inconnu (carte supprimée entre-temps ou d'un autre utilisateur) est
     * ignoré. Une carte de la colonne absente de la liste garde son rang.</p>
     *
     * @param ids identifiants dans l'ordre voulu, de haut en bas
     */
    void reorder(UUID ownerId, List<UUID> ids);

    /**
     * Supprime un élément de l'utilisateur.
     *
     * @throws WorkItemNotFoundException si l'élément n'existe pas pour cet utilisateur
     */
    void delete(UUID ownerId, UUID id);
}
