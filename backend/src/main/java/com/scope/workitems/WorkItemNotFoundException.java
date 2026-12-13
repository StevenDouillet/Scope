package com.scope.workitems;

import java.util.UUID;

/**
 * Élément introuvable <strong>pour cet utilisateur</strong> (HTTP 404).
 *
 * <p>Un élément appartenant à un autre utilisateur produit la même erreur :
 * on ne révèle pas son existence (pas de 403).</p>
 */
public class WorkItemNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final WorkItemType type;

    /**
     * @param type type recherché
     * @param id identifiant recherché
     */
    public WorkItemNotFoundException(WorkItemType type, UUID id) {
        super(type + " introuvable : " + id);
        this.type = type;
    }

    public WorkItemType getType() {
        return type;
    }
}
