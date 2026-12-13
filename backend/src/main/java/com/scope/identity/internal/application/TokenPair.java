package com.scope.identity.internal.application;

import java.time.Instant;

/**
 * Jetons remis au client après une connexion ou un renouvellement.
 *
 * @param accessToken JWT signé à envoyer dans {@code Authorization: Bearer}
 * @param accessTokenExpiresAt expiration du jeton d'accès
 * @param refreshToken valeur opaque à usage unique, à conserver par le client
 * @param refreshTokenExpiresAt expiration du refresh token
 */
public record TokenPair(
        String accessToken, Instant accessTokenExpiresAt, String refreshToken, Instant refreshTokenExpiresAt) {
}
