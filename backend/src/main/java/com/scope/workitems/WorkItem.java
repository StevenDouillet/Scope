package com.scope.workitems;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Contrat commun d'un élément de travail (tâche, projet ou candidature).
 *
 * <p>Ne porte que ce qui a la même signification métier pour les trois types.
 * Le statut reste propre à chaque type ; seule la notion d'élément « clos »
 * est commune.</p>
 */
public interface WorkItem {

    UUID getId();

    /** Utilisateur propriétaire (ADR 0001). */
    UUID getOwnerId();

    WorkItemType getType();

    /**
     * Libellé affiché partout (cartes, deadlines, étiquettes).
     * Pour une candidature, il est dérivé : « Entreprise · Poste ».
     */
    String getTitle();

    /** Échéance facultative, sans heure (date locale de l'utilisateur). */
    Optional<LocalDate> getDeadline();

    /** Vrai si l'élément est terminé (tâche, projet) ou refusé (candidature). */
    boolean isClosed();

    /** Statut propre au type, sous forme de code (ex. {@code DOING}). */
    String getStatusCode();

    Instant getCreatedAt();

    Instant getUpdatedAt();
}
