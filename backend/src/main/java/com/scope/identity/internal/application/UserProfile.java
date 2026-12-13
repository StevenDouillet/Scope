package com.scope.identity.internal.application;

import java.util.UUID;

/**
 * Profil de l'utilisateur connecté.
 *
 * @param id identifiant Scope
 * @param email adresse e-mail du compte Google
 * @param firstName prénom affiché dans le message d'accueil, éventuellement {@code null}
 */
public record UserProfile(UUID id, String email, String firstName) {
}
