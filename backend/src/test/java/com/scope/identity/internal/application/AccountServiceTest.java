package com.scope.identity.internal.application;

import com.scope.identity.NewUserInitializer;
import com.scope.identity.internal.application.AccessTokenIssuer.IssuedToken;
import com.scope.identity.internal.domain.EmailToken;
import com.scope.identity.internal.domain.EmailTokenPurpose;
import com.scope.identity.internal.domain.User;
import com.scope.identity.internal.infrastructure.EmailTokenRepository;
import com.scope.identity.internal.infrastructure.RefreshTokenRepository;
import com.scope.identity.internal.infrastructure.UserRepository;
import com.scope.identity.internal.security.AccountProperties;
import com.scope.identity.internal.security.AuthProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Comptes par e-mail et mot de passe")
class AccountServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final String EMAIL = "steven@example.com";
    private static final String PASSWORD = "un mot de passe solide";
    private static final PasswordEncoder ENCODER = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    /** Calculé une fois : BCrypt est volontairement lent. */
    private static final String PASSWORD_HASH = ENCODER.encode(PASSWORD);

    @Mock
    private UserRepository users;
    @Mock
    private EmailTokenRepository emailTokens;
    @Mock
    private RefreshTokenRepository refreshTokens;
    @Mock
    private AccessTokenIssuer accessTokenIssuer;
    @Mock
    private AccountMailer mailer;
    @Mock
    private NewUserInitializer newUserInitializer;
    /** Ouvert par défaut : un simulacre ne lève rien. */
    @Mock
    private SignInOptions signInOptions;

    private final RefreshTokenGenerator generator = new RefreshTokenGenerator();
    private AccountService service;

    @BeforeEach
    void setUp() {
        var authProperties = new AuthProperties(List.of(), "scope", Duration.ofMinutes(15), Duration.ofDays(30),
                new AuthProperties.Jwt(null, null, false));
        var accountProperties = new AccountProperties("https://scope.test/", "Scope <no-reply@scope.test>",
                Duration.ofHours(24), Duration.ofHours(1), Duration.ofMinutes(1), 3, Duration.ofMinutes(15));
        var sessions = new SessionIssuer(accessTokenIssuer, generator, refreshTokens, authProperties);
        service = new AccountService(users, emailTokens, refreshTokens, generator, ENCODER, mailer, sessions,
                new UserRegistration(users, List.of(newUserInitializer)), accountProperties, signInOptions,
                Clock.fixed(NOW, ZoneOffset.UTC));
        given(users.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));
        given(emailTokens.save(any(EmailToken.class))).willAnswer(invocation -> invocation.getArgument(0));
        given(accessTokenIssuer.issue(any(User.class), any(Instant.class)))
                .willReturn(new IssuedToken("access", NOW.plusSeconds(900)));
    }

    private static User verifiedUser() {
        var user = User.registerWithPassword(EMAIL, PASSWORD_HASH, "fr", NOW.minusSeconds(3600));
        user.confirmEmail(NOW.minusSeconds(3000));
        return user;
    }

    private static User unverifiedUser() {
        return User.registerWithPassword(EMAIL, PASSWORD_HASH, "en", NOW.minusSeconds(3600));
    }

    /** Jeton remis dans un lien, et son enregistrement en base (simulée). */
    private EmailToken givenStoredToken(String value, User user, EmailTokenPurpose purpose, Instant expiresAt) {
        var token = EmailToken.issue(user.getId(), purpose, generator.hash(value), NOW.minusSeconds(60), expiresAt);
        given(emailTokens.findByTokenHash(generator.hash(value))).willReturn(Optional.of(token));
        given(users.findById(user.getId())).willReturn(Optional.of(user));
        return token;
    }

    private static String tokenOf(String link) {
        return link.substring(link.indexOf("token=") + "token=".length());
    }

    @Nested
    @DisplayName("Inscription")
    class Register {

        @Test
        @DisplayName("Crée un compte à confirmer, mot de passe haché, et envoie le lien de confirmation")
        void shouldCreateUnverifiedAccountAndSendLink() {
            // Given
            given(users.findByEmail(EMAIL)).willReturn(Optional.empty());

            // When
            service.register(" Steven@Example.com ", PASSWORD, "en");

            // Then
            var saved = ArgumentCaptor.forClass(User.class);
            verify(users).save(saved.capture());
            var user = saved.getValue();
            assertThat(user.getEmail()).isEqualTo(EMAIL);
            assertThat(user.getLanguage()).isEqualTo("en");
            assertThat(user.isEmailVerified()).isFalse();
            assertThat(user.getPasswordHash()).startsWith("{bcrypt}").doesNotContain(PASSWORD);
            verify(newUserInitializer).initialize(user.getId());

            var link = ArgumentCaptor.forClass(String.class);
            verify(mailer).sendEmailVerification(eq(EMAIL), link.capture(), eq("en"));
            assertThat(link.getValue()).startsWith("https://scope.test/#/verify-email?token=");
            var token = ArgumentCaptor.forClass(EmailToken.class);
            verify(emailTokens).save(token.capture());
            assertThat(token.getValue().getPurpose()).isEqualTo(EmailTokenPurpose.VERIFY_EMAIL);
            assertThat(token.getValue().getTokenHash()).isEqualTo(generator.hash(tokenOf(link.getValue())));
            assertThat(token.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofHours(24)));
        }

        @Test
        @DisplayName("Refuse un mot de passe trop court sans rien enregistrer ni envoyer")
        void shouldRejectWeakPassword() {
            // When / Then
            assertThatThrownBy(() -> service.register(EMAIL, "court", "fr")).isInstanceOf(WeakPasswordException.class);
            verify(users, never()).save(any());
            verifyNoInteractions(mailer);
        }

        @Test
        @DisplayName("Prévient le propriétaire d'un compte confirmé, sans rien créer")
        void shouldWarnOwnerOfExistingAccount() {
            // Given
            var existing = verifiedUser();
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(existing));

            // When
            service.register(EMAIL, PASSWORD, "en");

            // Then
            verify(users, never()).save(any());
            var resetLink = ArgumentCaptor.forClass(String.class);
            verify(mailer).sendAccountAlreadyExists(eq(EMAIL), eq("https://scope.test/#/login"), resetLink.capture(),
                    eq("fr"));
            assertThat(resetLink.getValue()).startsWith("https://scope.test/#/reset-password?token=");
            verify(mailer, never()).sendEmailVerification(anyString(), anyString(), anyString());
        }

        @Test
        @DisplayName("Renvoie le lien de confirmation à un compte pas encore confirmé, sans changer son mot de passe")
        void shouldResendVerificationToUnverifiedAccount() {
            // Given
            var existing = unverifiedUser();
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(existing));

            // When
            service.register(EMAIL, "un tout autre mot de passe", "fr");

            // Then
            verify(mailer).sendEmailVerification(eq(EMAIL), anyString(), eq("en"));
            verify(emailTokens).invalidateActive(existing.getId(), EmailTokenPurpose.VERIFY_EMAIL, NOW);
            assertThat(existing.getPasswordHash()).isEqualTo(PASSWORD_HASH);
        }

        @Test
        @DisplayName("N'envoie pas plus d'un e-mail par minute pour la même adresse")
        void shouldThrottleRepeatedRequests() {
            // Given
            var existing = unverifiedUser();
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(existing));
            given(emailTokens.existsByUserIdAndPurposeAndCreatedAtAfter(existing.getId(),
                    EmailTokenPurpose.VERIFY_EMAIL, NOW.minus(Duration.ofMinutes(1)))).willReturn(true);

            // When
            service.register(EMAIL, PASSWORD, "fr");

            // Then
            verifyNoInteractions(mailer);
        }
    }

    @Nested
    @DisplayName("Confirmation de l'adresse")
    class ConfirmEmail {

        @Test
        @DisplayName("Confirme l'adresse, consomme le lien et ouvre une session")
        void shouldConfirmAndOpenSession() {
            // Given
            var user = unverifiedUser();
            var token = givenStoredToken("lien", user, EmailTokenPurpose.VERIFY_EMAIL, NOW.plusSeconds(60));

            // When
            var tokens = service.confirmEmail("lien");

            // Then
            assertThat(user.isEmailVerified()).isTrue();
            assertThat(token.getUsedAt()).isEqualTo(NOW);
            assertThat(tokens.accessToken()).isEqualTo("access");
        }

        @Test
        @DisplayName("Refuse un lien expiré")
        void shouldRejectExpiredLink() {
            // Given
            var user = unverifiedUser();
            givenStoredToken("vieux", user, EmailTokenPurpose.VERIFY_EMAIL, NOW);

            // When / Then
            assertThatThrownBy(() -> service.confirmEmail("vieux")).isInstanceOf(InvalidEmailLinkException.class);
            assertThat(user.isEmailVerified()).isFalse();
        }

        @Test
        @DisplayName("Refuse un lien de réinitialisation utilisé pour confirmer une adresse")
        void shouldRejectLinkOfAnotherPurpose() {
            // Given
            var user = unverifiedUser();
            givenStoredToken("reset", user, EmailTokenPurpose.RESET_PASSWORD, NOW.plusSeconds(60));

            // When / Then
            assertThatThrownBy(() -> service.confirmEmail("reset")).isInstanceOf(InvalidEmailLinkException.class);
        }

        @Test
        @DisplayName("Refuse un lien inconnu")
        void shouldRejectUnknownLink() {
            // Given
            given(emailTokens.findByTokenHash(anyString())).willReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> service.confirmEmail("inconnu")).isInstanceOf(InvalidEmailLinkException.class);
        }
    }

    @Nested
    @DisplayName("Connexion par mot de passe")
    class Login {

        @Test
        @DisplayName("Ouvre une session avec le bon mot de passe, quelle que soit la casse de l'adresse")
        void shouldOpenSession() {
            // Given
            var user = verifiedUser();
            user.recordFailedLogin(3, Duration.ofMinutes(15), NOW);
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(user));

            // When
            var tokens = service.login("STEVEN@example.com", PASSWORD);

            // Then
            assertThat(tokens.accessToken()).isEqualTo("access");
            assertThat(user.getFailedLoginAttempts()).isZero();
        }

        @Test
        @DisplayName("Refuse un mauvais mot de passe et compte l'échec")
        void shouldCountFailedAttempt() {
            // Given
            var user = verifiedUser();
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(user));

            // When / Then
            assertThatThrownBy(() -> service.login(EMAIL, "pas le bon mot de passe"))
                    .isInstanceOf(InvalidCredentialsException.class);
            assertThat(user.getFailedLoginAttempts()).isEqualTo(1);
            verifyNoInteractions(accessTokenIssuer);
        }

        @Test
        @DisplayName("Bloque la connexion au troisième échec, même avec le bon mot de passe ensuite")
        void shouldLockAfterTooManyFailures() {
            // Given
            var user = verifiedUser();
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(user));
            for (int i = 0; i < 2; i++) {
                assertThatThrownBy(() -> service.login(EMAIL, "mauvais mot de passe"))
                        .isInstanceOf(InvalidCredentialsException.class);
            }

            // When / Then
            assertThatThrownBy(() -> service.login(EMAIL, "mauvais mot de passe"))
                    .isInstanceOf(AccountLockedException.class);
            assertThat(user.getLockedUntil()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
            assertThatThrownBy(() -> service.login(EMAIL, PASSWORD)).isInstanceOf(AccountLockedException.class);
        }

        @Test
        @DisplayName("Répond comme pour un mauvais mot de passe si l'adresse est inconnue")
        void shouldHideUnknownAddress() {
            // Given
            given(users.findByEmail("inconnu@example.com")).willReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> service.login("inconnu@example.com", PASSWORD))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        @Test
        @DisplayName("Refuse un compte Google sans mot de passe")
        void shouldRejectGoogleOnlyAccount() {
            // Given
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(User.register("sub", EMAIL, "Steven", NOW)));

            // When / Then
            assertThatThrownBy(() -> service.login(EMAIL, PASSWORD)).isInstanceOf(InvalidCredentialsException.class);
        }

        @Test
        @DisplayName("Demande de confirmer l'adresse, seulement une fois le bon mot de passe donné")
        void shouldRequireVerifiedAddress() {
            // Given
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(unverifiedUser()));

            // When / Then
            assertThatThrownBy(() -> service.login(EMAIL, PASSWORD)).isInstanceOf(EmailNotVerifiedException.class);
            assertThatThrownBy(() -> service.login(EMAIL, "mauvais mot de passe"))
                    .isInstanceOf(InvalidCredentialsException.class);
        }
    }

    @Nested
    @DisplayName("Mot de passe oublié")
    class ForgotPassword {

        @Test
        @DisplayName("Envoie un lien de réinitialisation valable une heure, dans la langue du compte")
        void shouldSendResetLink() {
            // Given
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(verifiedUser()));

            // When
            service.requestPasswordReset(EMAIL);

            // Then
            var link = ArgumentCaptor.forClass(String.class);
            verify(mailer).sendPasswordReset(eq(EMAIL), link.capture(), eq("fr"));
            assertThat(link.getValue()).startsWith("https://scope.test/#/reset-password?token=");
            var token = ArgumentCaptor.forClass(EmailToken.class);
            verify(emailTokens).save(token.capture());
            assertThat(token.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofHours(1)));
        }

        @Test
        @DisplayName("Ne fait rien pour une adresse inconnue")
        void shouldIgnoreUnknownAddress() {
            // Given
            given(users.findByEmail("inconnu@example.com")).willReturn(Optional.empty());

            // When
            service.requestPasswordReset("inconnu@example.com");

            // Then
            verifyNoInteractions(mailer);
        }

        @Test
        @DisplayName("N'envoie pas un deuxième lien dans la minute")
        void shouldThrottle() {
            // Given
            var user = verifiedUser();
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(user));
            given(emailTokens.existsByUserIdAndPurposeAndCreatedAtAfter(user.getId(),
                    EmailTokenPurpose.RESET_PASSWORD, NOW.minus(Duration.ofMinutes(1)))).willReturn(true);

            // When
            service.requestPasswordReset(EMAIL);

            // Then
            verifyNoInteractions(mailer);
        }
    }

    @Nested
    @DisplayName("Réinitialisation du mot de passe")
    class ResetPassword {

        @Test
        @DisplayName("Remplace le mot de passe, confirme l'adresse, ferme les autres sessions et en ouvre une")
        void shouldResetPassword() {
            // Given
            var user = unverifiedUser();
            user.recordFailedLogin(1, Duration.ofMinutes(15), NOW);
            var token = givenStoredToken("lien", user, EmailTokenPurpose.RESET_PASSWORD, NOW.plusSeconds(60));

            // When
            var tokens = service.resetPassword("lien", "nouveau mot de passe");

            // Then
            assertThat(ENCODER.matches("nouveau mot de passe", user.getPasswordHash())).isTrue();
            assertThat(user.isEmailVerified()).isTrue();
            assertThat(user.isLockedAt(NOW)).isFalse();
            assertThat(token.getUsedAt()).isEqualTo(NOW);
            verify(refreshTokens).revokeAllActiveForUser(user.getId(), NOW);
            verify(emailTokens).invalidateActive(user.getId(), EmailTokenPurpose.VERIFY_EMAIL, NOW);
            assertThat(tokens.accessToken()).isEqualTo("access");
        }

        @Test
        @DisplayName("Refuse un mot de passe trop court sans consommer le lien")
        void shouldRejectWeakPassword() {
            // Given
            var user = verifiedUser();
            var token = givenStoredToken("lien", user, EmailTokenPurpose.RESET_PASSWORD, NOW.plusSeconds(60));

            // When / Then
            assertThatThrownBy(() -> service.resetPassword("lien", "court")).isInstanceOf(WeakPasswordException.class);
            assertThat(token.getUsedAt()).isNull();
        }

        @Test
        @DisplayName("Refuse un lien déjà utilisé")
        void shouldRejectUsedLink() {
            // Given
            var user = verifiedUser();
            givenStoredToken("lien", user, EmailTokenPurpose.RESET_PASSWORD, NOW.plusSeconds(60)).markUsed(NOW);

            // When / Then
            assertThatThrownBy(() -> service.resetPassword("lien", "nouveau mot de passe"))
                    .isInstanceOf(InvalidEmailLinkException.class);
        }
    }

    @Nested
    @DisplayName("Comptes par e-mail fermés")
    class PasswordAccountsDisabled {

        @BeforeEach
        void closePasswordAccounts() {
            willThrow(new PasswordAccountsDisabledException()).given(signInOptions).requirePasswordAccounts();
        }

        @Test
        @DisplayName("Refuse l'inscription sans rien enregistrer ni envoyer")
        void shouldRefuseRegistration() {
            // When / Then
            assertThatThrownBy(() -> service.register(EMAIL, PASSWORD, "fr"))
                    .isInstanceOf(PasswordAccountsDisabledException.class);
            verify(users, never()).save(any(User.class));
            verifyNoInteractions(mailer);
        }

        @Test
        @DisplayName("Refuse la connexion par mot de passe, même avec le bon mot de passe")
        void shouldRefuseLogin() {
            // Given
            given(users.findByEmail(EMAIL)).willReturn(Optional.of(verifiedUser()));

            // When / Then
            assertThatThrownBy(() -> service.login(EMAIL, PASSWORD))
                    .isInstanceOf(PasswordAccountsDisabledException.class);
            verifyNoInteractions(refreshTokens);
        }

        @Test
        @DisplayName("Refuse les demandes de lien et les liens reçus")
        void shouldRefuseEmailLinks() {
            // When / Then
            assertThatThrownBy(() -> service.requestPasswordReset(EMAIL))
                    .isInstanceOf(PasswordAccountsDisabledException.class);
            assertThatThrownBy(() -> service.resendVerification(EMAIL))
                    .isInstanceOf(PasswordAccountsDisabledException.class);
            assertThatThrownBy(() -> service.confirmEmail("jeton"))
                    .isInstanceOf(PasswordAccountsDisabledException.class);
            assertThatThrownBy(() -> service.resetPassword("jeton", "nouveau mot de passe"))
                    .isInstanceOf(PasswordAccountsDisabledException.class);
            verifyNoInteractions(mailer, emailTokens);
        }
    }
}
