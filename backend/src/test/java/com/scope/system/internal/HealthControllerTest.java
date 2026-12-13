package com.scope.system.internal;

import com.scope.identity.internal.security.SecurityTestConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

@WebMvcTest(HealthController.class)
@Import(SecurityTestConfiguration.class)
@DisplayName("Vérification de disponibilité")
class HealthControllerTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private JdbcTemplate jdbcTemplate;

    @Nested
    @DisplayName("GET /api/v1/health")
    class GetHealth {

        @Test
        @DisplayName("Répond UP sans authentification quand la base répond")
        void shouldReturnUpWhenDatabaseResponds() {
            // Given
            given(jdbcTemplate.queryForObject(anyString(), eq(Integer.class))).willReturn(1);

            // When
            var result = mvc.get().uri("/api/v1/health").exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("UP");
            assertThat(result).bodyJson().extractingPath("$.database").isEqualTo("UP");
        }

        @Test
        @DisplayName("Répond 503 DOWN quand la base est injoignable")
        void shouldReturnDownWhenDatabaseIsUnreachable() {
            // Given
            given(jdbcTemplate.queryForObject(anyString(), eq(Integer.class)))
                    .willThrow(new DataAccessResourceFailureException("connexion refusée"));

            // When
            var result = mvc.get().uri("/api/v1/health").exchange();

            // Then
            assertThat(result).hasStatus(503);
            assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("DOWN");
        }
    }
}
