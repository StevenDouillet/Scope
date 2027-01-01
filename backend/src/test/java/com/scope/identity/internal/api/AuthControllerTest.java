package com.scope.identity.internal.api;

import com.scope.identity.internal.application.AuthenticationService;
import com.scope.identity.internal.application.InvalidGoogleTokenException;
import com.scope.identity.internal.application.InvalidRefreshTokenException;
import com.scope.identity.internal.application.SignInOptions;
import com.scope.identity.internal.application.TokenPair;
import com.scope.identity.internal.application.UserProfile;
import com.scope.identity.internal.domain.Theme;
import com.scope.identity.internal.domain.ThemeStyle;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest({AuthController.class, MeController.class})
@Import({SecurityTestConfiguration.class, com.scope.identity.internal.security.JwtCurrentUserTestConfiguration.class})
@DisplayName("API d'authentification")
class AuthControllerTest {

    private static final Instant EXPIRES = Instant.parse("2026-12-14T10:15:00Z");

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private AuthenticationService authenticationService;
    @MockitoBean
    private SignInOptions signInOptions;

    @Nested
    @DisplayName("GET /api/v1/auth/options")
    class Options {

        @Test
        @DisplayName("Indique sans authentification les moyens de connexion ouverts")
        void shouldDescribeOpenSignInMethods() {
            // Given
            given(signInOptions.isGoogleEnabled()).willReturn(true);
            given(signInOptions.isPasswordAccountsEnabled()).willReturn(false);

            // When
            var result = mvc.get().uri("/api/v1/auth/options").exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$.google").isEqualTo(true);
            assertThat(result).bodyJson().extractingPath("$.password").isEqualTo(false);
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/google")
    class LoginWithGoogle {

        @Test
        @DisplayName("Délivre les jetons sans authentification préalable")
        void shouldReturnTokens() {
            // Given
            given(authenticationService.loginWithGoogle("id-token", "nonce"))
                    .willReturn(new TokenPair("access", EXPIRES, "refresh", EXPIRES.plusSeconds(3600)));

            // When
            var result = mvc.post().uri("/api/v1/auth/google")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"idToken\":\"id-token\",\"nonce\":\"nonce\"}")
                    .exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$.accessToken").isEqualTo("access");
            assertThat(result).bodyJson().extractingPath("$.tokenType").isEqualTo("Bearer");
            assertThat(result).bodyJson().extractingPath("$.accessTokenExpiresAt").isEqualTo("2026-12-14T10:15:00Z");
        }

        @Test
        @DisplayName("Répond 400 sans nonce")
        void shouldRequireNonce() {
            // When
            var result = mvc.post().uri("/api/v1/auth/google")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"idToken\":\"id-token\"}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(400);
            assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("nonce");
        }

        @Test
        @DisplayName("Répond 401 sur un ID token invalide, sans détail technique")
        void shouldRejectInvalidGoogleToken() {
            // Given
            given(authenticationService.loginWithGoogle("faux", "nonce"))
                    .willThrow(new InvalidGoogleTokenException("Audience inattendue", null));

            // When
            var result = mvc.post().uri("/api/v1/auth/google")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"idToken\":\"faux\",\"nonce\":\"nonce\"}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(401);
            assertThat(result).bodyText().doesNotContain("Audience");
        }

    }

    @Nested
    @DisplayName("POST /api/v1/auth/refresh et /logout")
    class RefreshAndLogout {

        @Test
        @DisplayName("Répond 401 « Session expirée » pour un refresh token refusé")
        void shouldRejectInvalidRefreshToken() {
            // Given
            given(authenticationService.refresh("vieux")).willThrow(new InvalidRefreshTokenException("expiré"));

            // When
            var result = mvc.post().uri("/api/v1/auth/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"refreshToken\":\"vieux\"}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(401);
            assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Session expirée");
        }

        @Test
        @DisplayName("Déconnecte avec un 204")
        void shouldLogout() {
            // When
            var result = mvc.post().uri("/api/v1/auth/logout")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"refreshToken\":\"valeur\"}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(204);
            verify(authenticationService).logout("valeur");
        }
    }

    @Nested
    @DisplayName("GET /api/v1/me")
    class Me {

        @Test
        @DisplayName("Renvoie le profil de l'utilisateur du jeton")
        void shouldReturnProfileOfTokenSubject() {
            // Given
            var userId = UUID.randomUUID();
            given(authenticationService.profile(userId))
                    .willReturn(new UserProfile(userId, "steven@example.com", "Steven", null, "fr", Theme.MIDNIGHT, Map.of()));

            // When
            var result = mvc.get().uri("/api/v1/me").with(jwt().jwt(j -> j.subject(userId.toString()))).exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$.firstName").isEqualTo("Steven");
        }

        @Test
        @DisplayName("Répond 401 sans jeton")
        void shouldRequireToken() {
            assertThat(mvc.get().uri("/api/v1/me").exchange()).hasStatus(401);
        }

        @Test
        @DisplayName("Répond 401 avec un jeton invalide")
        void shouldRejectInvalidBearer() {
            var result = mvc.get().uri("/api/v1/me").header("Authorization", "Bearer pas-un-jwt").exchange();
            assertThat(result).hasStatus(401);
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/me/settings")
    class Settings {

        @Test
        @DisplayName("Enregistre le nom, la langue et le thème de l'utilisateur du jeton")
        void shouldUpdateSettingsOfTokenSubject() {
            // Given
            var userId = UUID.randomUUID();
            given(authenticationService.updateSettings(userId, "Steve", "en", Theme.GARDEN))
                    .willReturn(new UserProfile(userId, "steven@example.com", "Steven", "Steve", "en",
                            Theme.GARDEN, Map.of()));

            // When
            var result = mvc.put().uri("/api/v1/me/settings")
                    .with(jwt().jwt(j -> j.subject(userId.toString())))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"displayName\":\"Steve\",\"language\":\"en\",\"theme\":\"GARDEN\"}")
                    .exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$.displayName").isEqualTo("Steve");
            assertThat(result).bodyJson().extractingPath("$.language").isEqualTo("en");
            assertThat(result).bodyJson().extractingPath("$.theme").isEqualTo("GARDEN");
        }

        @Test
        @DisplayName("Refuse un thème inconnu")
        void shouldRejectUnknownTheme() {
            // When
            var result = mvc.put().uri("/api/v1/me/settings")
                    .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString())))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"displayName\":\"\",\"language\":\"fr\",\"theme\":\"NEON\"}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(400);
        }

        @Test
        @DisplayName("Refuse une langue non proposée")
        void shouldRejectUnsupportedLanguage() {
            // When
            var result = mvc.put().uri("/api/v1/me/settings")
                    .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString())))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"displayName\":\"\",\"language\":\"de\"}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(400);
        }
    }

    // Garantit que l'exception est bien traduite même si elle survient dans /logout.
    @Test
    @DisplayName("Une erreur inattendue reste une 500 générique")
    void shouldKeepGenericErrorForUnexpectedFailure() {
        // Given
        willThrow(new IllegalStateException("panne")).given(authenticationService).logout("x");

        // When
        var result = mvc.post().uri("/api/v1/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"x\"}")
                .exchange();

        // Then
        assertThat(result).hasStatus(500);
    }

    @Nested
    @DisplayName("PUT /api/v1/me/themes/{theme}")
    class CustomizeTheme {

        private MvcTestResult customize(UUID userId, String theme, String body) {
            return mvc.put().uri("/api/v1/me/themes/" + theme)
                    .with(jwt().jwt(j -> j.subject(userId.toString())))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body)
                    .exchange();
        }

        @Test
        @DisplayName("Enregistre les retouches sur le compte du jeton")
        void shouldCustomizeTheme() {
            // Given
            var userId = UUID.randomUUID();
            var style = new ThemeStyle(Map.of(ThemeStyle.Color.PRIMARY, "#a8573f"), ThemeStyle.Font.LORA, null,
                    ThemeStyle.Corners.ROUND);
            given(authenticationService.customizeTheme(userId, Theme.GARDEN, style))
                    .willReturn(new UserProfile(userId, "steven@example.com", "Steven", null, "fr", Theme.GARDEN,
                            Map.of(Theme.GARDEN, style)));

            // When
            var result = customize(userId, "GARDEN", """
                    {"colors": {"PRIMARY": "#a8573f"}, "headingFont": "LORA", "corners": "ROUND"}""");

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$.themeStyles.GARDEN.colors.PRIMARY").isEqualTo("#a8573f");
            assertThat(result).bodyJson().extractingPath("$.themeStyles.GARDEN.headingFont").isEqualTo("LORA");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Refuse une valeur hors des choix proposés")
        @ValueSource(strings = {
                "{\"colors\": {\"PRIMARY\": \"url(https://example.com)\"}}",
                "{\"colors\": {\"PRIMARY\": null}}",
                "{\"colors\": {\"UNKNOWN\": \"#a8573f\"}}",
                "{\"headingFont\": \"COMIC\"}"})
        void shouldRejectUnexpectedValues(String body) {
            // When
            var result = customize(UUID.randomUUID(), "GARDEN", body);

            // Then
            assertThat(result).hasStatus(400);
            verifyNoInteractions(authenticationService);
        }

        @Test
        @DisplayName("Refuse un thème inconnu")
        void shouldRejectUnknownTheme() {
            // When
            var result = customize(UUID.randomUUID(), "NEON", "{}");

            // Then
            assertThat(result).hasStatus(400);
        }
    }
}
