package com.scope.identity.internal.infrastructure;

import com.scope.identity.internal.application.GoogleIdentity;
import com.scope.identity.internal.application.InvalidGoogleTokenException;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Vérifie un ID token OpenID Connect émis par Google.
 *
 * <p>Contrôles appliqués, dans l'ordre :</p>
 * <ol>
 *   <li>signature avec les clés publiques de Google (récupérées et renouvelées par Nimbus) ;</li>
 *   <li>dates de validité, avec l'horloge de l'application ;</li>
 *   <li>émetteur {@code accounts.google.com} ou {@code https://accounts.google.com} ;</li>
 *   <li>audience : au moins un des client IDs configurés ;</li>
 *   <li>{@code email_verified} vrai ;</li>
 *   <li>{@code nonce} égal à celui généré par le client avant la redirection (anti-rejeu).</li>
 * </ol>
 *
 * <p>Ce composant ne décide pas si l'utilisateur a le droit de se connecter : la
 * liste blanche est appliquée par le service d'authentification.</p>
 */
public class GoogleIdTokenVerifier {

    private static final Set<String> GOOGLE_ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");

    private final NimbusJwtDecoder decoder;

    /**
     * @param decoder décodeur configuré avec les clés de Google (ou des clés de test)
     * @param clientIds client IDs acceptés comme audience ; si vide, tout jeton est refusé
     * @param clock horloge de l'application
     */
    public GoogleIdTokenVerifier(NimbusJwtDecoder decoder, List<String> clientIds, Clock clock) {
        var timestamps = new JwtTimestampValidator();
        timestamps.setClock(clock);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                timestamps, issuerValidator(), audienceValidator(clientIds), emailVerifiedValidator()));
        this.decoder = decoder;
    }

    /**
     * Vérifie le jeton et en extrait l'identité Google.
     *
     * @param idToken ID token brut transmis par le client
     * @param expectedNonce nonce généré par le client avant d'ouvrir la page de connexion Google
     * @return identité vérifiée
     * @throws InvalidGoogleTokenException si le jeton est invalide, expiré, destiné à une autre
     *         application, sans e-mail vérifié, ou si le nonce ne correspond pas
     */
    public GoogleIdentity verify(String idToken, String expectedNonce) {
        Jwt jwt;
        try {
            jwt = decoder.decode(idToken);
        } catch (JwtException ex) {
            throw new InvalidGoogleTokenException("ID token Google refusé : " + ex.getMessage(), ex);
        }
        if (expectedNonce == null || !expectedNonce.equals(jwt.getClaimAsString("nonce"))) {
            throw new InvalidGoogleTokenException("Nonce de l'ID token Google incorrect", null);
        }
        return new GoogleIdentity(jwt.getSubject(), jwt.getClaimAsString("email"), jwt.getClaimAsString("given_name"));
    }

    private static OAuth2TokenValidator<Jwt> issuerValidator() {
        return jwt -> {
            var issuer = jwt.getClaimAsString("iss");
            return issuer != null && GOOGLE_ISSUERS.contains(issuer)
                    ? OAuth2TokenValidatorResult.success()
                    : failure("Émetteur inattendu");
        };
    }

    private static OAuth2TokenValidator<Jwt> audienceValidator(List<String> clientIds) {
        return jwt -> jwt.getAudience() != null && jwt.getAudience().stream().anyMatch(clientIds::contains)
                ? OAuth2TokenValidatorResult.success()
                : failure("Audience inattendue");
    }

    private static OAuth2TokenValidator<Jwt> emailVerifiedValidator() {
        return jwt -> Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
                ? OAuth2TokenValidatorResult.success()
                : failure("Adresse e-mail non vérifiée par Google");
    }

    private static OAuth2TokenValidatorResult failure(String description) {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", description, null));
    }
}
