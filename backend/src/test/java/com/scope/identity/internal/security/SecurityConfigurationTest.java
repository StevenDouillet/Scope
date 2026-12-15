package com.scope.identity.internal.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(SecurityConfigurationTest.SampleController.class)
@Import(SecurityTestConfiguration.class)
@TestPropertySource(properties = "scope.cors.allowed-origins=http://localhost:5173")
@DisplayName("Configuration de sécurité")
class SecurityConfigurationTest {

    @Autowired
    private MockMvcTester mvc;

    /**
     * Contrôleur de test : la sécurité est vérifiée indépendamment des
     * contrôleurs réels des autres modules.
     */
    @RestController
    static class SampleController {

        @GetMapping("/api/v1/samples")
        String protectedRoute() {
            return "ok";
        }

        @PostMapping("/api/v1/auth/sample")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        void publicAuthRoute() {
        }
    }

    @Nested
    @DisplayName("Routes protégées")
    class ProtectedRoutes {

        @Test
        @DisplayName("Refuse une route de l'API sans authentification avec un ProblemDetail 401")
        void shouldRejectAnonymousRequestWithProblemDetail() {
            // When
            var result = mvc.get().uri("/api/v1/samples").exchange();

            // Then
            assertThat(result).hasStatus(401);
            assertThat(result).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Authentification requise");
        }

        @Test
        @DisplayName("Laisse passer une requête portant un jeton valide")
        void shouldAuthenticateValidBearer() {
            // When
            var result = mvc.get().uri("/api/v1/samples").with(jwt()).exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyText().isEqualTo("ok");
        }

        @Test
        @DisplayName("Laisse les routes d'authentification publiques")
        void shouldExposeAuthRoutesPublicly() {
            // When
            var result = mvc.post().uri("/api/v1/auth/sample").exchange();

            // Then
            assertThat(result).hasStatus(204);
        }

        @Test
        @DisplayName("Ignore un jeton d'accès expiré ou invalide sur les routes d'authentification")
        void shouldIgnoreBearerOnAuthRoutes() {
            // Given
            var staleBearer = "Bearer jeton.expire.invalide";

            // When
            var result = mvc.post().uri("/api/v1/auth/sample")
                    .header(HttpHeaders.AUTHORIZATION, staleBearer)
                    .exchange();

            // Then
            assertThat(result).hasStatus(204);
        }

        @Test
        @DisplayName("Refuse toujours un jeton d'accès invalide sur une route protégée")
        void shouldRejectInvalidBearerOnProtectedRoutes() {
            // When
            var result = mvc.get().uri("/api/v1/samples")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer jeton.expire.invalide")
                    .exchange();

            // Then
            assertThat(result).hasStatus(401);
        }

        @Test
        @DisplayName("Ne crée aucune session HTTP")
        void shouldNotCreateSession() {
            // When
            var result = mvc.get().uri("/api/v1/samples").exchange();

            // Then
            assertThat(result.getResponse().getHeader(HttpHeaders.SET_COOKIE)).isNull();
        }
    }

    @Nested
    @DisplayName("CORS")
    class Cors {

        @Test
        @DisplayName("Accepte la requête préliminaire d'une origine autorisée")
        void shouldAllowPreflightFromAllowedOrigin() {
            // When
            var result = mvc.options().uri("/api/v1/samples")
                    .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                    .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                    .exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).headers()
                    .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173");
        }

        @Test
        @DisplayName("Refuse la requête préliminaire d'une origine inconnue")
        void shouldRejectPreflightFromUnknownOrigin() {
            // When
            var result = mvc.options().uri("/api/v1/samples")
                    .header(HttpHeaders.ORIGIN, "https://evil.example")
                    .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                    .exchange();

            // Then
            assertThat(result).hasStatus(403);
        }
    }
}
