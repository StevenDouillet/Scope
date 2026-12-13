package com.scope.identity.internal.application;

import com.scope.identity.internal.domain.User;
import com.scope.identity.internal.security.AuthProperties;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/**
 * Émet les jetons d'accès JWT de Scope.
 *
 * <p>Contenu : {@code iss} (émetteur configuré), {@code sub} (identifiant Scope de
 * l'utilisateur), {@code iat}, {@code exp}. Aucune donnée personnelle n'y figure :
 * le profil s'obtient avec {@code GET /api/v1/me}.</p>
 */
@Component
public class AccessTokenIssuer {

    private final JwtEncoder encoder;
    private final AuthProperties properties;

    public AccessTokenIssuer(JwtEncoder encoder, AuthProperties properties) {
        this.encoder = encoder;
        this.properties = properties;
    }

    /**
     * @param user utilisateur connecté
     * @param now instant d'émission
     * @return jeton signé (RS256) et son expiration
     */
    public IssuedToken issue(User user, Instant now) {
        var expiresAt = now.plus(properties.accessTokenTtl());
        var claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        var header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        var token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, expiresAt);
    }

    /**
     * @param value jeton signé
     * @param expiresAt instant d'expiration
     */
    public record IssuedToken(String value, Instant expiresAt) {
    }
}
