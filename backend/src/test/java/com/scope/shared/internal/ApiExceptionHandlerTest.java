package com.scope.shared.internal;

import com.scope.identity.internal.security.SecurityTestConfiguration;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;

@WebMvcTest(ApiExceptionHandlerTest.SampleController.class)
@Import({ApiExceptionHandlerTest.SampleController.class, SecurityTestConfiguration.class})
@WithMockUser
@DisplayName("Traduction des erreurs en ProblemDetail")
class ApiExceptionHandlerTest {

    @Autowired
    private MockMvcTester mvc;

    @Nested
    @DisplayName("Erreurs de validation")
    class ValidationErrors {

        @Test
        @DisplayName("Liste chaque champ invalide avec son message")
        void shouldListInvalidFields() {
            // When
            var result = mvc.post().uri("/test/samples")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"\"}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(400);
            assertThat(result).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
            assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("title");
            assertThat(result).bodyJson().extractingPath("$.errors[0].message").isEqualTo("Le titre est obligatoire");
        }

        @Test
        @DisplayName("Répond 400 sur un corps JSON illisible")
        void shouldRejectMalformedJson() {
            // When
            var result = mvc.post().uri("/test/samples")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{pas du json")
                    .exchange();

            // Then
            assertThat(result).hasStatus(400);
            assertThat(result).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
        }
    }

    @Nested
    @DisplayName("Erreurs inattendues")
    class UnexpectedErrors {

        @Test
        @DisplayName("Répond 500 sans exposer le message technique")
        void shouldHideTechnicalDetails() {
            // When
            var result = mvc.get().uri("/test/failure").exchange();

            // Then
            assertThat(result).hasStatus(500);
            assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Une erreur inattendue est survenue.");
            assertThat(result).bodyText().doesNotContain("secret interne");
        }
    }

    /** Requête d'exemple validée par Bean Validation. */
    record SampleRequest(@NotBlank(message = "Le titre est obligatoire") String title) {
    }

    /** Contrôleur d'exemple servant uniquement à déclencher les erreurs testées. */
    @RestController
    static class SampleController {

        @PostMapping("/test/samples")
        SampleRequest create(@Valid @RequestBody SampleRequest request) {
            return request;
        }

        @GetMapping("/test/failure")
        String fail() {
            throw new IllegalStateException("secret interne");
        }
    }
}
