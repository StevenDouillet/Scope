package com.scope.identity.internal.security;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Paramètres d'authentification (préfixe {@code scope.auth}, ADR 0004, 0006 et 0010).
 *
 * <p>L'inscription est ouverte à tous : il n'y a plus de liste d'adresses autorisées.</p>
 *
 * @param googleClientIds client IDs OAuth Google acceptés comme audience des ID tokens
 *        ({@code GOOGLE_CLIENT_IDS}) ; vide = connexion Google impossible
 * @param issuer émetteur placé dans les jetons d'accès de Scope et vérifié à la lecture
 * @param accessTokenTtl durée de vie d'un jeton d'accès
 * @param refreshTokenTtl durée de vie d'un refresh token
 * @param jwt clés de signature des jetons d'accès
 */
@ConfigurationProperties("scope.auth")
public record AuthProperties(
        List<String> googleClientIds,
        @DefaultValue("scope") String issuer,
        @DefaultValue("15m") Duration accessTokenTtl,
        @DefaultValue("30d") Duration refreshTokenTtl,
        @DefaultValue Jwt jwt) {

    public AuthProperties {
        googleClientIds = googleClientIds == null
                ? List.of()
                : googleClientIds.stream().map(String::trim).filter(v -> !v.isEmpty()).toList();
    }

    /**
     * Clés RSA des jetons d'accès, au format PEM (les {@code \n} littéraux sont acceptés
     * pour tenir sur une ligne de fichier {@code .env}).
     *
     * @param privateKey clé privée PKCS#8 ({@code JWT_PRIVATE_KEY})
     * @param publicKey clé publique X.509 ({@code JWT_PUBLIC_KEY})
     * @param allowEphemeralKeys si vrai et sans clés fournies, une paire est générée au
     *        démarrage (profil {@code dev} uniquement : les jetons ne survivent pas à un redémarrage)
     */
    public record Jwt(String privateKey, String publicKey, @DefaultValue("false") boolean allowEphemeralKeys) {
    }
}
