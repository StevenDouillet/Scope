package com.scope.workitems;

import java.util.UUID;

/**
 * Index d'étiquettes d'un utilisateur, calculé sur les libellés de ses trois
 * types d'éléments (une étiquette « TT » relie tâches, projets et candidatures).
 */
public interface TagIndexService {

    /**
     * @param ownerId utilisateur
     * @return l'index calculé à partir de tous ses éléments
     */
    TagIndex indexFor(UUID ownerId);
}
