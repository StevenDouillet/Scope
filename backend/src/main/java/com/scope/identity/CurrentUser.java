package com.scope.identity;

import java.util.UUID;

/**
 * Utilisateur authentifié de la requête en cours.
 *
 * <p>Contrat public du module {@code identity}, utilisé par les modules métier
 * (tâches, projets, recherche d'emploi…) pour rattacher et filtrer les données
 * par propriétaire (ADR 0001).</p>
 *
 * <p>L'identifiant provient toujours du jeton d'accès vérifié par Spring Security,
 * jamais d'un paramètre envoyé par le client.</p>
 */
public interface CurrentUser {

    /**
     * @return identifiant Scope de l'utilisateur connecté
     * @throws IllegalStateException si aucune requête authentifiée n'est en cours
     *         (appel hors d'une route protégée)
     */
    UUID id();
}
