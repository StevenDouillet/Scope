package com.scope.identity.internal.application;

import com.scope.identity.internal.domain.EmailToken;
import com.scope.identity.internal.domain.EmailTokenPurpose;
import com.scope.identity.internal.domain.User;
import com.scope.identity.internal.infrastructure.EmailTokenRepository;
import com.scope.identity.internal.infrastructure.RefreshTokenRepository;
import com.scope.identity.internal.infrastructure.UserRepository;
import com.scope.identity.internal.security.AccountProperties;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Comptes par e-mail et mot de passe (ADR 0010).
 *
 * <p>Parcours :</p>
 * <ol>
 *   <li><strong>Inscription</strong> : le compte est créé avec un mot de passe haché et
 *       une adresse à confirmer ; un lien de confirmation est envoyé. Si l'adresse a déjà
 *       un compte, rien n'est créé : le propriétaire reçoit un e-mail qui le lui signale
 *       (ou un nouveau lien de confirmation si son compte n'est pas encore confirmé).
 *       La réponse est la même dans tous les cas, pour ne pas révéler quelles adresses
 *       ont un compte.</li>
 *   <li><strong>Confirmation</strong> : le lien reçu confirme l'adresse et ouvre une session.</li>
 *   <li><strong>Connexion</strong> : e-mail et mot de passe ; un message unique couvre
 *       « adresse inconnue » et « mot de passe faux ». Après
 *       {@link AccountProperties#maxFailedLogins() trop d'échecs}, la connexion par mot
 *       de passe est bloquée un moment. Un compte non confirmé est refusé, mais seulement
 *       une fois le bon mot de passe donné.</li>
 *   <li><strong>Mot de passe oublié</strong> : un lien de réinitialisation est envoyé si
 *       l'adresse a un compte (y compris un compte Google seul, qui peut ainsi ajouter un
 *       mot de passe). La réponse ne dit pas si l'adresse existe.</li>
 *   <li><strong>Réinitialisation</strong> : le lien permet de choisir un nouveau mot de passe ;
 *       les autres sessions sont fermées et une nouvelle est ouverte.</li>
 * </ol>
 *
 * <p>Toutes les opérations sont refusées ({@link PasswordAccountsDisabledException}) quand
 * le réglage en base ferme les comptes par e-mail ({@link SignInOptions}).</p>
 *
 * <p>Les liens sont à usage unique, de courte durée, et limités à un envoi par
 * {@link AccountProperties#resendInterval() intervalle} et par usage. Ni les jetons, ni
 * les mots de passe, ni les adresses ne sont journalisés.</p>
 */
@Service
public class AccountService {

    private static final Logger LOG = LoggerFactory.getLogger(AccountService.class);

    /** Route de l'application qui confirme une adresse. */
    static final String VERIFY_ROUTE = "/verify-email";
    /** Route de l'application qui permet de choisir un nouveau mot de passe. */
    static final String RESET_ROUTE = "/reset-password";
    /** Route de la page de connexion. */
    static final String SIGN_IN_ROUTE = "/login";

    /**
     * Hachage d'un mot de passe quelconque, comparé quand l'adresse est inconnue : la
     * réponse prend alors le même temps que pour une adresse existante.
     */
    private final String timingDecoyHash;

    private final UserRepository users;
    private final EmailTokenRepository emailTokens;
    private final RefreshTokenRepository refreshTokens;
    private final RefreshTokenGenerator tokenGenerator;
    private final PasswordEncoder passwordEncoder;
    private final AccountMailer mailer;
    private final SessionIssuer sessions;
    private final UserRegistration registration;
    private final AccountProperties properties;
    private final SignInOptions signInOptions;
    private final Clock clock;

    public AccountService(
            UserRepository users,
            EmailTokenRepository emailTokens,
            RefreshTokenRepository refreshTokens,
            RefreshTokenGenerator tokenGenerator,
            PasswordEncoder passwordEncoder,
            AccountMailer mailer,
            SessionIssuer sessions,
            UserRegistration registration,
            AccountProperties properties,
            SignInOptions signInOptions,
            Clock clock) {
        this.users = users;
        this.emailTokens = emailTokens;
        this.refreshTokens = refreshTokens;
        this.tokenGenerator = tokenGenerator;
        this.passwordEncoder = passwordEncoder;
        this.mailer = mailer;
        this.sessions = sessions;
        this.registration = registration;
        this.properties = properties;
        this.signInOptions = signInOptions;
        this.clock = clock;
        this.timingDecoyHash = passwordEncoder.encode("scope-timing-decoy");
    }

    /**
     * Inscrit une adresse avec un mot de passe et envoie le lien de confirmation.
     *
     * @param email adresse saisie
     * @param password mot de passe choisi
     * @param language langue de l'interface au moment de l'inscription
     * @throws WeakPasswordException si le mot de passe ne respecte pas {@link PasswordPolicy}
     * @throws MailDeliveryException si l'e-mail n'a pas pu partir (rien n'est enregistré)
     */
    @Transactional
    public void register(String email, String password, String language) {
        signInOptions.requirePasswordAccounts();
        PasswordPolicy.check(password);
        var now = clock.instant();
        var existing = users.findByEmail(User.normalizeEmail(email));
        if (existing.isEmpty()) {
            var user = registration.register(
                    User.registerWithPassword(email, passwordEncoder.encode(password), language, now));
            sendVerification(user, now);
            LOG.info("Inscription de l'utilisateur {}, adresse à confirmer", user.getId());
            return;
        }
        var user = existing.get();
        if (!user.isEmailVerified()) {
            if (canSend(user, EmailTokenPurpose.VERIFY_EMAIL, now)) {
                sendVerification(user, now);
            }
        } else if (canSend(user, EmailTokenPurpose.RESET_PASSWORD, now)) {
            // Le lien de réinitialisation compte dans la limite d'envoi : pas de rafale possible.
            var resetLink = properties.link(RESET_ROUTE,
                    issue(user, EmailTokenPurpose.RESET_PASSWORD, now.plus(properties.resetLinkTtl()), now));
            mailer.sendAccountAlreadyExists(user.getEmail(), properties.publicUrl() + "/#" + SIGN_IN_ROUTE,
                    resetLink, user.getLanguage());
        }
        LOG.info("Inscription demandée pour une adresse déjà utilisée (utilisateur {})", user.getId());
    }

    /**
     * Renvoie un lien de confirmation si l'adresse a un compte encore non confirmé.
     * Ne dit pas si c'est le cas.
     *
     * @param email adresse saisie
     */
    @Transactional
    public void resendVerification(String email) {
        signInOptions.requirePasswordAccounts();
        var now = clock.instant();
        users.findByEmail(User.normalizeEmail(email))
                .filter(user -> !user.isEmailVerified())
                .filter(user -> canSend(user, EmailTokenPurpose.VERIFY_EMAIL, now))
                .ifPresent(user -> sendVerification(user, now));
    }

    /**
     * Confirme l'adresse grâce au lien reçu et ouvre une session.
     *
     * @param token jeton du lien
     * @return paire de jetons Scope
     * @throws InvalidEmailLinkException si le lien est inconnu, expiré ou déjà utilisé
     */
    @Transactional
    public TokenPair confirmEmail(String token) {
        signInOptions.requirePasswordAccounts();
        var now = clock.instant();
        var user = consume(token, EmailTokenPurpose.VERIFY_EMAIL, now);
        user.confirmEmail(now);
        LOG.info("Adresse confirmée pour l'utilisateur {}", user.getId());
        return sessions.open(user, now);
    }

    /**
     * Connecte un utilisateur avec son adresse et son mot de passe.
     *
     * @param email adresse saisie
     * @param password mot de passe saisi
     * @return paire de jetons Scope
     * @throws InvalidCredentialsException si l'adresse est inconnue, sans mot de passe, ou
     *         si le mot de passe est faux
     * @throws AccountLockedException si la connexion par mot de passe est bloquée
     * @throws EmailNotVerifiedException si le mot de passe est bon mais l'adresse non confirmée
     */
    @Transactional(noRollbackFor = {InvalidCredentialsException.class, AccountLockedException.class})
    public TokenPair login(String email, String password) {
        signInOptions.requirePasswordAccounts();
        var now = clock.instant();
        var found = users.findByEmail(User.normalizeEmail(email)).filter(User::hasPassword);
        if (found.isEmpty()) {
            passwordEncoder.matches(password, timingDecoyHash);
            throw new InvalidCredentialsException();
        }
        var user = found.get();
        if (user.isLockedAt(now)) {
            throw new AccountLockedException();
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            user.recordFailedLogin(properties.maxFailedLogins(), properties.lockDuration(), now);
            LOG.info("Échec de connexion par mot de passe pour l'utilisateur {}", user.getId());
            throw user.isLockedAt(now) ? new AccountLockedException() : new InvalidCredentialsException();
        }
        if (!user.isEmailVerified()) {
            throw new EmailNotVerifiedException();
        }
        user.recordSuccessfulLogin();
        LOG.info("Connexion par mot de passe réussie de l'utilisateur {}", user.getId());
        return sessions.open(user, now);
    }

    /**
     * Envoie un lien de réinitialisation si l'adresse a un compte. Ne dit pas si c'est le cas.
     *
     * @param email adresse saisie
     * @throws MailDeliveryException si l'e-mail n'a pas pu partir
     */
    @Transactional
    public void requestPasswordReset(String email) {
        signInOptions.requirePasswordAccounts();
        var now = clock.instant();
        users.findByEmail(User.normalizeEmail(email))
                .filter(user -> canSend(user, EmailTokenPurpose.RESET_PASSWORD, now))
                .ifPresent(user -> {
                    var link = properties.link(RESET_ROUTE,
                            issue(user, EmailTokenPurpose.RESET_PASSWORD, now.plus(properties.resetLinkTtl()), now));
                    mailer.sendPasswordReset(user.getEmail(), link, user.getLanguage());
                    LOG.info("Lien de réinitialisation envoyé à l'utilisateur {}", user.getId());
                });
    }

    /**
     * Remplace le mot de passe grâce au lien reçu, ferme toutes les sessions existantes
     * et en ouvre une nouvelle.
     *
     * @param token jeton du lien
     * @param newPassword nouveau mot de passe
     * @return paire de jetons Scope
     * @throws WeakPasswordException si le mot de passe ne respecte pas {@link PasswordPolicy}
     * @throws InvalidEmailLinkException si le lien est inconnu, expiré ou déjà utilisé
     */
    @Transactional
    public TokenPair resetPassword(String token, String newPassword) {
        signInOptions.requirePasswordAccounts();
        PasswordPolicy.check(newPassword);
        var now = clock.instant();
        var user = consume(token, EmailTokenPurpose.RESET_PASSWORD, now);
        user.resetPassword(passwordEncoder.encode(newPassword), now);
        // L'adresse est prouvée : un lien de confirmation encore en attente ne sert plus.
        emailTokens.invalidateActive(user.getId(), EmailTokenPurpose.VERIFY_EMAIL, now);
        int closed = refreshTokens.revokeAllActiveForUser(user.getId(), now);
        LOG.info("Mot de passe réinitialisé pour l'utilisateur {} : {} session(s) fermée(s)", user.getId(), closed);
        return sessions.open(user, now);
    }

    private void sendVerification(User user, Instant now) {
        var link = properties.link(VERIFY_ROUTE,
                issue(user, EmailTokenPurpose.VERIFY_EMAIL, now.plus(properties.verificationLinkTtl()), now));
        mailer.sendEmailVerification(user.getEmail(), link, user.getLanguage());
    }

    /** Invalide les liens précédents de même usage, puis en émet un nouveau. */
    private String issue(User user, EmailTokenPurpose purpose, Instant expiresAt, Instant now) {
        emailTokens.invalidateActive(user.getId(), purpose, now);
        var value = tokenGenerator.newToken();
        emailTokens.save(EmailToken.issue(user.getId(), purpose, tokenGenerator.hash(value), now, expiresAt));
        return value;
    }

    /** Un seul e-mail de chaque usage par intervalle, pour ne pas servir à harceler une adresse. */
    private boolean canSend(User user, EmailTokenPurpose purpose, Instant now) {
        return !emailTokens.existsByUserIdAndPurposeAndCreatedAtAfter(
                user.getId(), purpose, now.minus(properties.resendInterval()));
    }

    private User consume(String token, EmailTokenPurpose purpose, Instant now) {
        var stored = emailTokens.findByTokenHash(tokenGenerator.hash(token))
                .filter(candidate -> candidate.isUsableFor(purpose, now))
                .orElseThrow(InvalidEmailLinkException::new);
        stored.markUsed(now);
        return users.findById(stored.getUserId()).orElseThrow(InvalidEmailLinkException::new);
    }
}
