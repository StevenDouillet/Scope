package com.scope.identity.internal.application;

import com.scope.identity.internal.domain.Theme;
import com.scope.identity.internal.domain.ThemeStyle;
import com.scope.identity.internal.domain.User;
import com.scope.identity.internal.infrastructure.GoogleIdTokenVerifier;
import com.scope.identity.internal.infrastructure.RefreshTokenRepository;
import com.scope.identity.internal.infrastructure.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service applicatif de connexion Google, de renouvellement et de déconnexion
 * (ADR 0004). Les comptes par e-mail et mot de passe sont gérés par {@link AccountService}.
 *
 * <p>Parcours :</p>
 * <ol>
 *   <li><strong>Connexion Google</strong> : l'ID token est vérifié, puis l'utilisateur
 *       est retrouvé par son identifiant Google, sinon par son adresse (le compte Google
 *       est alors rattaché au compte existant), sinon créé avec ses données de départ.
 *       Une paire de jetons Scope est émise. Tout compte Google peut se connecter.</li>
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
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final SessionIssuer sessions;
    private final UserRegistration registration;
    private final Clock clock;

    public AuthenticationService(
            GoogleIdTokenVerifier googleVerifier,
            UserRepository users,
            RefreshTokenRepository refreshTokens,
            RefreshTokenGenerator refreshTokenGenerator,
            SessionIssuer sessions,
            UserRegistration registration,
            Clock clock) {
        this.googleVerifier = googleVerifier;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.refreshTokenGenerator = refreshTokenGenerator;
        this.sessions = sessions;
        this.registration = registration;
        this.clock = clock;
    }

    /**
     * Connecte un utilisateur à partir d'un ID token Google.
     *
     * <p>Transaction : création, rattachement ou mise à jour de l'utilisateur et
     * enregistrement du refresh token sont atomiques.</p>
     *
     * @param idToken ID token Google
     * @param nonce nonce généré par le client avant la redirection vers Google
     * @return paire de jetons Scope
     * @throws InvalidGoogleTokenException si l'ID token est invalide
     */
    @Transactional
    public TokenPair loginWithGoogle(String idToken, String nonce) {
        var identity = googleVerifier.verify(idToken, nonce);
        var now = clock.instant();
        var user = users.findByGoogleSubject(identity.subject())
                .map(existing -> {
                    existing.refreshProfile(identity.email(), identity.givenName(), now);
                    return existing;
                })
                .or(() -> users.findByEmail(User.normalizeEmail(identity.email()))
                        .map(existing -> {
                            existing.linkGoogleAccount(identity.subject(), identity.givenName(), now);
                            LOG.info("Compte Google rattaché à l'utilisateur {}", existing.getId());
                            return existing;
                        }))
                .orElseGet(() -> registration.register(
                        User.register(identity.subject(), identity.email(), identity.givenName(), now)));
        LOG.info("Connexion Google réussie de l'utilisateur {}", user.getId());
        return sessions.open(user, now);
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
        return sessions.open(user, now);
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
     * Enregistre le nom affiché, la langue et le thème de l'utilisateur.
     *
     * @param userId identifiant Scope, tiré du jeton
     * @param displayName nom du message d'accueil ; vide pour n'en afficher aucun
     * @param language « fr » ou « en »
     * @param theme thème de l'interface ; {@code null} pour garder l'actuel
     * @return profil à jour
     * @throws UnknownUserException si l'utilisateur n'existe plus
     */
    @Transactional
    public UserProfile updateSettings(UUID userId, String displayName, String language, Theme theme) {
        var user = users.findById(userId).orElseThrow(() -> new UnknownUserException());
        user.changeSettings(displayName, language, theme, clock.instant());
        return toProfile(user);
    }

    /**
     * Enregistre les retouches de l'utilisateur sur un thème. Elles ne changent que pour lui.
     *
     * @param userId identifiant Scope, tiré du jeton
     * @param theme thème retouché
     * @param style retouches, à la place des précédentes ; vides, le thème redevient d'origine
     * @return profil à jour
     * @throws UnknownUserException si l'utilisateur n'existe plus
     */
    @Transactional
    public UserProfile customizeTheme(UUID userId, Theme theme, ThemeStyle style) {
        var user = users.findById(userId).orElseThrow(() -> new UnknownUserException());
        user.customizeTheme(theme, style, clock.instant());
        return toProfile(user);
    }

    private static UserProfile toProfile(User user) {
        return new UserProfile(user.getId(), user.getEmail(), user.getFirstName(),
                user.getDisplayName(), user.getLanguage(), user.getTheme(), user.getThemeStyles());
    }
}
