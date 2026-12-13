package com.scope.workitems;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Étiquettes automatiques d'un utilisateur.
 *
 * <p>Comme dans l'application existante, l'index est calculé sur les libellés des
 * <strong>tâches et des projets</strong> ({@link #TAGGED_TYPES}) : une étiquette
 * « TT » relie les deux pages. Les candidatures n'en font pas partie.</p>
 */
public interface TagIndexService {

    /** Types dont les libellés alimentent l'index. */
    Set<WorkItemType> TAGGED_TYPES = Set.of(WorkItemType.TASK, WorkItemType.PROJECT);

    /**
     * @param ownerId utilisateur
     * @return l'index calculé à partir de ses tâches et projets
     */
    TagIndex indexFor(UUID ownerId);

    /**
     * Étiquettes présentes, triées par nombre d'éléments décroissant puis par clé.
     *
     * @param ownerId utilisateur
     * @return les étiquettes et leur nombre d'éléments
     */
    List<TagCount> countTags(UUID ownerId);
}
