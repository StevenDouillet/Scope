package com.scope.identity.internal.application;

import com.scope.identity.NewUserInitializer;
import com.scope.identity.internal.domain.RefreshToken;
import com.scope.identity.internal.domain.User;
import com.scope.identity.internal.infrastructure.GoogleIdTokenVerifier;
import com.scope.identity.internal.infrastructure.RefreshTokenRepository;
import com.scope.identity.internal.infrastructure.UserRepository;
import com.scope.identity.internal.security.AuthProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service applicatif de connexion, de renouvellement et de déconnexion (ADR 0004).
 *
 * <p>Parcours :</p>
 * <ol>
 *   <li><strong>Connexion</strong> : le client transmet l'ID token obtenu auprès de Google.
 *       Il est vérifié, l'adresse est comparée à la liste blanche, l'utilisateur est
 *       créé (avec ses données de départ, voir {@link NewUserInitializer}) ou mis à jour,
 *       puis une paire de jetons Scope est émise.</li>
 *   <li><strong>Renouvellement</strong> : un refresh token valide est échangé contre une
 *       nouvelle paire ; l'ancien est révoqué (rotation). Un jeton déjà révoqué qui
 *       revient signale un vol : tous les jetons de l'utilisateur sont révoqués.</li>
 *   <li><strong>Déconnexion</strong> : le refresh token est révoqué. L'opération est
 *       idempotente et ne révèle pas si le jeton existait.</li>
 * </ol>
 *
 * <p>Les jetons et adresses ne sont jamais journalisés.</p>
 */
@Service
public class AuthenticationService {

    private static final Logger LOG = LoggerFactory.getLogger(AuthenticationService.class);

    private final GoogleIdTokenVerifier googleVerifier;
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final AccessTokenIssuer accessTokenIssuer;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final AuthProperties properties;
    private final List<NewUserInitializer> newUserInitializers;
    private final Clock clock;

    public AuthenticationService(
            GoogleIdTokenVerifier googleVerifier,
            UserRepository users,
            RefreshTokenRepository refreshTokens,
            AccessTokenIssuer accessTokenIssuer,
            RefreshTokenGenerator refreshTokenGenerator,
            AuthProperties properties,
            List<NewUserInitializer> newUserInitializers,
            Clock clock) {
        this.googleVerifier = googleVerifier;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.properties = properties;
        this.newUserInitializers = List.copyOf(newUserInitializers);
        this.clock = clock;
    }

    /**
     * Connecte un utilisateur à partir d'un ID token Google.
     *
     * <p>Transaction : création ou mise à jour de l'utilisateur et enregistrement du
     * refresh token sont atomiques.</p>
     *
     * @param idToken ID token Google
     * @param nonce nonce généré par le client avant la redirection vers Google
     * @return paire de jetons Scope
     * @throws InvalidGoogleTokenException si l'ID token est invalide
     * @throws UserNotAllowedException si l'adresse n'est pas dans la liste blanche
     */
    @Transactional
    public TokenPair loginWithGoogle(String idToken, String nonce) {
        var identity = googleVerifier.verify(idToken, nonce);
        if (!properties.isAllowed(identity.email())) {
            LOG.info("Connexion refusée : compte hors liste blanche");
            throw new UserNotAllowedException();
        }
        var now = clock.instant();
        var user = users.findByGoogleSubject(identity.subject())
                .map(existing -> {
                    existing.refreshProfile(identity.email(), identity.givenName(), now);
                    return existing;
                })
                .orElseGet(() -> register(identity, now));
        LOG.info("Connexion réussie de l'utilisateur {}", user.getId());
        return issueTokens(user, now);
    }

    /** Inscrit un nouvel utilisateur et prépare ses données de départ. */
    private User register(GoogleIdentity identity, Instant now) {
        var user = users.save(User.register(identity.subject(), identity.email(), identity.givenName(), now));
        newUserInitializers.forEach(initializer -> initializer.initialize(user.getId()));
        return user;
    }

    /**
     * Échange un refresh token contre une nouvelle paire de jetons.
     *
     * @param refreshToken valeur conservée par le client
     * @return nouvelle paire ; l'ancien refresh token n'est plus utilisable
     * @throws InvalidRefreshTokenException si le jeton est inconnu, expiré, déjà utilisé,
     *         ou si son utilisateur n'existe plus
     */
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public TokenPair refresh(String refreshToken) {
        var now = clock.instant();
        var stored = refreshTokens.findByTokenHash(refreshTokenGenerator.hash(refreshToken))
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token inconnu"));
        if (stored.isRevoked()) {
            int revoked = refreshTokens.revokeAllActiveForUser(stored.getUserId(), now);
            LOG.warn("Réutilisation d'un refresh token révoqué pour l'utilisateur {} : {} session(s) fermée(s)",
                    stored.getUserId(), revoked);
            throw new InvalidRefreshTokenException("Refresh token déjà utilisé");
        }
        if (stored.isExpiredAt(now)) {
            throw new InvalidRefreshTokenException("Refresh token expiré");
        }
        stored.revoke(now);
        var user = users.findById(stored.getUserId())
                .orElseThrow(() -> new UnknownUserException());
        return issueTokens(user, now);
    }

    /**
     * Révoque un refresh token. Sans effet si le jeton est inconnu ou déjà révoqué.
     *
     * @param refreshToken valeur conservée par le client
     */
    @Transactional
    public void logout(String refreshToken) {
        refreshTokens.findByTokenHash(refreshTokenGenerator.hash(refreshToken))
                .ifPresent(token -> token.revoke(clock.instant()));
    }

    /**
     * @param userId identifiant Scope
     * @return profil de l'utilisateur
     * @throws UnknownUserException si l'utilisateur n'existe plus (jeton d'accès orphelin)
     */
    @Transactional(readOnly = true)
    public UserProfile profile(UUID userId) {
        return users.findById(userId)
                .map(AuthenticationService::toProfile)
                .orElseThrow(() -> new UnknownUserException());
    }

    /**
     * Enregistre le nom affiché et la langue de l'utilisateur.
     *
     * @param userId identifiant Scope, tiré du jeton
     * @param displayName nom du message d'accueil ; vide pour n'en afficher aucun
     * @param language « fr » ou « en »
     * @return profil à jour
     * @throws UnknownUserException si l'utilisateur n'existe plus
     */
    @Transactional
    public UserProfile updateSettings(UUID userId, String displayName, String language) {
        var user = users.findById(userId).orElseThrow(() -> new UnknownUserException());
        user.changeSettings(displayName, language, clock.instant());
        return toProfile(user);
    }

    private static UserProfile toProfile(User user) {
        return new UserProfile(user.getId(), user.getEmail(), user.getFirstName(),
                user.getDisplayName(), user.getLanguage());
    }

    private TokenPair issueTokens(User user, Instant now) {
        var access = accessTokenIssuer.issue(user, now);
        var refreshValue = refreshTokenGenerator.newToken();
        var refreshExpiresAt = now.plus(properties.refreshTokenTtl());
        refreshTokens.save(RefreshToken.issue(user.getId(), refreshTokenGenerator.hash(refreshValue), now, refreshExpiresAt));
        return new TokenPair(access.value(), access.expiresAt(), refreshValue, refreshExpiresAt);
    }
}
