package com.scope.identity.internal.application;

import com.scope.identity.NewUserInitializer;
import com.scope.identity.internal.application.AccessTokenIssuer.IssuedToken;
import com.scope.identity.internal.domain.RefreshToken;
import com.scope.identity.internal.domain.Theme;
import com.scope.identity.internal.domain.User;
import com.scope.identity.internal.infrastructure.GoogleIdTokenVerifier;
import com.scope.identity.internal.infrastructure.RefreshTokenRepository;
import com.scope.identity.internal.infrastructure.UserRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
@DisplayName("Authentification")
class AuthenticationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final GoogleIdentity STEVEN = new GoogleIdentity("google-sub", "Steven@Example.com", "Steven");

    @Mock
    private GoogleIdTokenVerifier googleVerifier;
    @Mock
    private UserRepository users;
    @Mock
    private RefreshTokenRepository refreshTokens;
    @Mock
    private AccessTokenIssuer accessTokenIssuer;
    @Mock
    private NewUserInitializer newUserInitializer;

    private final RefreshTokenGenerator generator = new RefreshTokenGenerator();
    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        var properties = new AuthProperties(List.of("client"), "scope",
                Duration.ofMinutes(15), Duration.ofDays(30), new AuthProperties.Jwt(null, null, false));
        var sessions = new SessionIssuer(accessTokenIssuer, generator, refreshTokens, properties);
        var registration = new UserRegistration(users, List.of(newUserInitializer));
        service = new AuthenticationService(googleVerifier, users, refreshTokens, generator, sessions, registration,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void givenAccessTokenIssued() {
        given(accessTokenIssuer.issue(any(User.class), any(Instant.class)))
                .willReturn(new IssuedToken("access", NOW.plusSeconds(900)));
    }

    @Nested
    @DisplayName("Connexion avec Google")
    class LoginWithGoogle {

        @Test
        @DisplayName("Crée l'utilisateur à sa première connexion et délivre les jetons")
        void shouldRegisterNewUser() {
            // Given
            given(googleVerifier.verify("id-token", "nonce")).willReturn(STEVEN);
            given(users.findByGoogleSubject("google-sub")).willReturn(Optional.empty());
            given(users.findByEmail("steven@example.com")).willReturn(Optional.empty());
            given(users.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));
            givenAccessTokenIssued();

            // When
            var tokens = service.loginWithGoogle("id-token", "nonce");

            // Then
            var saved = ArgumentCaptor.forClass(User.class);
            verify(users).save(saved.capture());
            assertThat(saved.getValue().getFirstName()).isEqualTo("Steven");
            assertThat(saved.getValue().getEmail()).isEqualTo("steven@example.com");
            assertThat(saved.getValue().isEmailVerified()).isTrue();
            verify(newUserInitializer).initialize(saved.getValue().getId());
            assertThat(tokens.accessToken()).isEqualTo("access");
            assertThat(tokens.refreshTokenExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(30)));
        }

        @Test
        @DisplayName("Ne stocke que le hachage du refresh token")
        void shouldStoreOnlyRefreshTokenHash() {
            // Given
            given(googleVerifier.verify("id-token", "nonce")).willReturn(STEVEN);
            given(users.findByGoogleSubject("google-sub"))
                    .willReturn(Optional.of(User.register("google-sub", "steven@example.com", "Steven", NOW)));
            givenAccessTokenIssued();

            // When
            var tokens = service.loginWithGoogle("id-token", "nonce");

            // Then
            var stored = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokens).save(stored.capture());
            assertThat(stored.getValue().getTokenHash())
                    .isEqualTo(generator.hash(tokens.refreshToken()))
                    .isNotEqualTo(tokens.refreshToken());
        }

        @Test
        @DisplayName("Met à jour le profil d'un utilisateur existant sans le recréer")
        void shouldRefreshExistingProfile() {
            // Given
            var existing = User.register("google-sub", "ancien@example.com", "Ancien", NOW.minusSeconds(3600));
            given(googleVerifier.verify("id-token", "nonce")).willReturn(STEVEN);
            given(users.findByGoogleSubject("google-sub")).willReturn(Optional.of(existing));
            givenAccessTokenIssued();

            // When
            service.loginWithGoogle("id-token", "nonce");

            // Then
            assertThat(existing.getEmail()).isEqualTo("steven@example.com");
            assertThat(existing.getFirstName()).isEqualTo("Steven");
            verify(users, never()).save(any());
            verifyNoInteractions(newUserInitializer);
        }

        @Test
        @DisplayName("Accepte tout compte Google, sans liste d'adresses autorisées")
        void shouldAcceptAnyGoogleAccount() {
            // Given
            given(googleVerifier.verify("id-token", "nonce"))
                    .willReturn(new GoogleIdentity("other", "quelquun@example.org", null));
            given(users.findByGoogleSubject("other")).willReturn(Optional.empty());
            given(users.findByEmail("quelquun@example.org")).willReturn(Optional.empty());
            given(users.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));
            givenAccessTokenIssued();

            // When
            var tokens = service.loginWithGoogle("id-token", "nonce");

            // Then
            assertThat(tokens.accessToken()).isEqualTo("access");
        }

        @Test
        @DisplayName("Rattache le compte Google à un compte e-mail confirmé de même adresse, mot de passe gardé")
        void shouldLinkGoogleToVerifiedEmailAccount() {
            // Given
            var existing = User.registerWithPassword("steven@example.com", "{bcrypt}hash", "fr", NOW.minusSeconds(60));
            existing.confirmEmail(NOW.minusSeconds(30));
            given(googleVerifier.verify("id-token", "nonce")).willReturn(STEVEN);
            given(users.findByGoogleSubject("google-sub")).willReturn(Optional.empty());
            given(users.findByEmail("steven@example.com")).willReturn(Optional.of(existing));
            givenAccessTokenIssued();

            // When
            service.loginWithGoogle("id-token", "nonce");

            // Then
            assertThat(existing.getGoogleSubject()).isEqualTo("google-sub");
            assertThat(existing.getPasswordHash()).isEqualTo("{bcrypt}hash");
            verify(users, never()).save(any());
            verifyNoInteractions(newUserInitializer);
        }

        @Test
        @DisplayName("Efface le mot de passe d'un compte jamais confirmé qu'il rattache")
        void shouldDropPasswordOfUnverifiedAccountWhenLinking() {
            // Given
            var existing = User.registerWithPassword("steven@example.com", "{bcrypt}intrus", "fr", NOW.minusSeconds(60));
            given(googleVerifier.verify("id-token", "nonce")).willReturn(STEVEN);
            given(users.findByGoogleSubject("google-sub")).willReturn(Optional.empty());
            given(users.findByEmail("steven@example.com")).willReturn(Optional.of(existing));
            givenAccessTokenIssued();

            // When
            service.loginWithGoogle("id-token", "nonce");

            // Then
            assertThat(existing.hasPassword()).isFalse();
            assertThat(existing.isEmailVerified()).isTrue();
        }

        @Test
        @DisplayName("Propage le refus d'un ID token invalide")
        void shouldPropagateInvalidGoogleToken() {
            // Given
            given(googleVerifier.verify("faux", "nonce")).willThrow(new InvalidGoogleTokenException("invalide", null));

            // When / Then
            assertThatThrownBy(() -> service.loginWithGoogle("faux", "nonce"))
                    .isInstanceOf(InvalidGoogleTokenException.class);
            verifyNoInteractions(users, refreshTokens);
        }
    }

    @Nested
    @DisplayName("Réglages")
    class Settings {

        private final User user = User.register("google-sub", "steven@example.com", "Steven", NOW);

        @Test
        @DisplayName("Enregistre le nom (sans espaces autour), la langue et le thème")
        void shouldUpdateSettings() {
            // Given
            given(users.findById(user.getId())).willReturn(Optional.of(user));

            // When
            var profile = service.updateSettings(user.getId(), "  Steve ", "en", Theme.GARDEN);

            // Then
            assertThat(profile.displayName()).isEqualTo("Steve");
            assertThat(profile.language()).isEqualTo("en");
            assertThat(profile.theme()).isEqualTo(Theme.GARDEN);
        }

        @Test
        @DisplayName("Un nom vide efface le nom affiché")
        void shouldClearBlankName() {
            // Given
            user.changeSettings("Steve", "fr", Theme.GARDEN, NOW);
            given(users.findById(user.getId())).willReturn(Optional.of(user));

            // When
            var profile = service.updateSettings(user.getId(), "   ", "fr", null);

            // Then
            assertThat(profile.displayName()).isNull();
            assertThat(profile.theme()).as("thème gardé s'il est absent").isEqualTo(Theme.GARDEN);
        }

        @Test
        @DisplayName("Un nouvel utilisateur n'a pas de nom affiché et parle français")
        void shouldDefaultToNoNameAndFrench() {
            assertThat(user.getDisplayName()).isNull();
            assertThat(user.getLanguage()).isEqualTo("fr");
            assertThat(user.getTheme()).isEqualTo(Theme.MIDNIGHT);
        }

        @Test
        @DisplayName("Refuse une langue non proposée")
        void shouldRejectUnsupportedLanguage() {
            // Given
            given(users.findById(user.getId())).willReturn(Optional.of(user));

            // When / Then
            assertThatThrownBy(() -> service.updateSettings(user.getId(), null, "de", null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Renouvellement")
    class Refresh {

        private final User user = User.register("google-sub", "steven@example.com", "Steven", NOW);

        private RefreshToken stored(String value, Instant expiresAt) {
            var token = RefreshToken.issue(user.getId(), generator.hash(value), NOW.minusSeconds(60), expiresAt);
            given(refreshTokens.findByTokenHash(generator.hash(value))).willReturn(Optional.of(token));
            return token;
        }

        @Test
        @DisplayName("Échange un jeton valide et révoque l'ancien (rotation)")
        void shouldRotateValidToken() {
            // Given
            var old = stored("ancien", NOW.plusSeconds(3600));
            given(users.findById(user.getId())).willReturn(Optional.of(user));
            givenAccessTokenIssued();

            // When
            var tokens = service.refresh("ancien");

            // Then
            assertThat(old.isRevoked()).isTrue();
            assertThat(tokens.refreshToken()).isNotEqualTo("ancien");
            verify(refreshTokens).save(any(RefreshToken.class));
        }

        @Test
        @DisplayName("Ferme toutes les sessions si un jeton déjà utilisé revient")
        void shouldRevokeAllSessionsOnReuse() {
            // Given
            var reused = stored("vole", NOW.plusSeconds(3600));
            reused.revoke(NOW.minusSeconds(30));

            // When / Then
            assertThatThrownBy(() -> service.refresh("vole")).isInstanceOf(InvalidRefreshTokenException.class);
            verify(refreshTokens).revokeAllActiveForUser(user.getId(), NOW);
            verifyNoInteractions(accessTokenIssuer);
        }

        @Test
        @DisplayName("Refuse un jeton expiré")
        void shouldRejectExpiredToken() {
            // Given
            stored("expire", NOW);

            // When / Then
            assertThatThrownBy(() -> service.refresh("expire")).isInstanceOf(InvalidRefreshTokenException.class);
            verifyNoInteractions(accessTokenIssuer);
        }

        @Test
        @DisplayName("Refuse un jeton inconnu")
        void shouldRejectUnknownToken() {
            // Given
            given(refreshTokens.findByTokenHash(any())).willReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> service.refresh("inconnu")).isInstanceOf(InvalidRefreshTokenException.class);
        }
    }

    @Nested
    @DisplayName("Déconnexion")
    class Logout {

        @Test
        @DisplayName("Révoque le jeton présenté")
        void shouldRevokeToken() {
            // Given
            var token = RefreshToken.issue(java.util.UUID.randomUUID(), generator.hash("valeur"), NOW, NOW.plusSeconds(60));
            given(refreshTokens.findByTokenHash(generator.hash("valeur"))).willReturn(Optional.of(token));

            // When
            service.logout("valeur");

            // Then
            assertThat(token.getRevokedAt()).isEqualTo(NOW);
        }

        @Test
        @DisplayName("Ne signale rien pour un jeton inconnu")
        void shouldIgnoreUnknownToken() {
            // Given
            given(refreshTokens.findByTokenHash(any())).willReturn(Optional.empty());

            // When / Then
            service.logout("inconnu");
        }
    }
}
