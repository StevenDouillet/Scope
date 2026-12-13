package com.scope.identity.internal.application;

/**
 * Identité extraite d'un ID token Google vérifié.
 *
 * @param subject identifiant stable du compte Google (claim {@code sub})
 * @param email adresse e-mail, vérifiée par Google
 * @param givenName prénom, éventuellement {@code null}
 */
public record GoogleIdentity(String subject, String email, String givenName) {
}
