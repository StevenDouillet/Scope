package com.scope.identity.internal.application;

import com.scope.identity.internal.domain.RefreshToken;
import com.scope.identity.internal.domain.User;
import com.scope.identity.internal.infrastructure.RefreshTokenRepository;
import com.scope.identity.internal.security.AuthProperties;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Ouvre une session : émet un jeton d'accès et un refresh token pour un utilisateur,
 * quelle que soit la façon dont il s'est connecté (Google, mot de passe, lien reçu
 * par e-mail). Seul le hachage du refresh token est enregistré.
 */
@Component
public class SessionIssuer {

    private final AccessTokenIssuer accessTokenIssuer;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final RefreshTokenRepository refreshTokens;
    private final AuthProperties properties;

    public SessionIssuer(AccessTokenIssuer accessTokenIssuer, RefreshTokenGenerator refreshTokenGenerator,
            RefreshTokenRepository refreshTokens, AuthProperties properties) {
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.refreshTokens = refreshTokens;
        this.properties = properties;
    }

    /**
     * @param user utilisateur authentifié
     * @param now instant d'émission (UTC)
     * @return paire de jetons à remettre au client
     */
    public TokenPair open(User user, Instant now) {
        var access = accessTokenIssuer.issue(user, now);
        var refreshValue = refreshTokenGenerator.newToken();
        var refreshExpiresAt = now.plus(properties.refreshTokenTtl());
        refreshTokens.save(RefreshToken.issue(user.getId(), refreshTokenGenerator.hash(refreshValue), now,
                refreshExpiresAt));
        return new TokenPair(access.value(), access.expiresAt(), refreshValue, refreshExpiresAt);
    }
}
