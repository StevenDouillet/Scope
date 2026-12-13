package com.scope.identity.internal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

@WebMvcTest
@Import(SecurityConfiguration.class)
@TestPropertySource(properties = "scope.cors.allowed-origins=http://localhost:5173")
@DisplayName("Configuration de sécurité")
class SecurityConfigurationTest {

    @Autowired
    private MockMvcTester mvc;

    /** Requis par le contrôleur de santé, chargé par {@code @WebMvcTest}. */
    @MockitoBean
    private JdbcTemplate jdbcTemplate;

    @Nested
    @DisplayName("Routes protégées")
    class ProtectedRoutes {

        @Test
        @DisplayName("Refuse une route de l'API sans authentification avec un ProblemDetail 401")
        void shouldRejectAnonymousRequestWithProblemDetail() {
            // When
            var result = mvc.get().uri("/api/v1/tasks").exchange();

            // Then
            assertThat(result).hasStatus(401);
            assertThat(result).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Authentification requise");
        }

        @Test
        @DisplayName("Ne crée aucune session HTTP")
        void shouldNotCreateSession() {
            // When
            var result = mvc.get().uri("/api/v1/tasks").exchange();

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
            var result = mvc.options().uri("/api/v1/tasks")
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
            var result = mvc.options().uri("/api/v1/tasks")
                    .header(HttpHeaders.ORIGIN, "https://evil.example")
                    .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                    .exchange();

            // Then
            assertThat(result).hasStatus(403);
        }
    }
}
