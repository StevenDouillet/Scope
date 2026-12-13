package com.scope.shortcuts.internal;

import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import com.scope.shortcuts.internal.ShortcutDtos.CreateShortcutRequest;
import com.scope.shortcuts.internal.ShortcutDtos.ShortcutResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest(ShortcutController.class)
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class})
@DisplayName("API des raccourcis")
class ShortcutControllerTest {

    private static final UUID USER = UUID.randomUUID();

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ShortcutService service;

    private static RequestPostProcessor user() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(USER.toString()));
    }

    @Nested
    @DisplayName("GET /api/v1/shortcuts")
    class ListShortcuts {

        @Test
        @DisplayName("Renvoie les raccourcis de l'utilisateur du jeton")
        void shouldReturnShortcuts() {
            given(service.list(USER)).willReturn(List.of(new ShortcutResponse(UUID.randomUUID(), "Gmail",
                    "https://mail.google.com")));

            var result = mvc.get().uri("/api/v1/shortcuts").with(user()).exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$[0].name").isEqualTo("Gmail");
        }

        @Test
        @DisplayName("Répond 401 sans jeton")
        void shouldRequireToken() {
            assertThat(mvc.get().uri("/api/v1/shortcuts").exchange()).hasStatus(401);
        }
    }

    @Nested
    @DisplayName("POST /api/v1/shortcuts")
    class Create {

        @Test
        @DisplayName("Ajoute le raccourci et répond 201")
        void shouldCreate() {
            given(service.create(USER, new CreateShortcutRequest("Claude", "claude.ai")))
                    .willReturn(new ShortcutResponse(UUID.randomUUID(), "Claude", "https://claude.ai"));

            var result = mvc.post().uri("/api/v1/shortcuts").with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"Claude\",\"url\":\"claude.ai\"}")
                    .exchange();

            assertThat(result).hasStatus(201);
        }

        @Test
        @DisplayName("Refuse une adresse javascript")
        void shouldRejectJavascriptUrl() {
            var result = mvc.post().uri("/api/v1/shortcuts").with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"x\",\"url\":\"javascript://%0aalert(1)\"}")
                    .exchange();

            assertThat(result).hasStatus(400);
            assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("url");
            verifyNoInteractions(service);
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/shortcuts/order")
    class Reorder {

        @Test
        @DisplayName("Transmet l'ordre reçu")
        void shouldForwardOrder() {
            var first = UUID.randomUUID();
            var second = UUID.randomUUID();

            var result = mvc.put().uri("/api/v1/shortcuts/order").with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"ids\":[\"%s\",\"%s\"]}".formatted(second, first))
                    .exchange();

            assertThat(result).hasStatusOk();
            verify(service).reorder(USER, List.of(second, first));
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/shortcuts/{id}")
    class Delete {

        @Test
        @DisplayName("Supprime et répond 204")
        void shouldDelete() {
            var id = UUID.randomUUID();

            var result = mvc.delete().uri("/api/v1/shortcuts/{id}", id).with(user()).exchange();

            assertThat(result).hasStatus(204);
            verify(service).delete(USER, id);
        }

        @Test
        @DisplayName("Répond 404 pour un raccourci inconnu ou d'un autre utilisateur")
        void shouldReturnNotFound() {
            var id = UUID.randomUUID();
            willThrow(new ShortcutNotFoundException(id)).given(service).delete(USER, id);

            var result = mvc.delete().uri("/api/v1/shortcuts/{id}", id).with(user()).exchange();

            assertThat(result).hasStatus(404);
            assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Raccourci introuvable");
        }
    }
}
