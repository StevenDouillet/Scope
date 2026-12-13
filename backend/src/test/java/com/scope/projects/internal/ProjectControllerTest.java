package com.scope.projects.internal;

import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import com.scope.projects.internal.ProjectDtos.CreateProjectRequest;
import com.scope.projects.internal.ProjectDtos.ProgressResponse;
import com.scope.projects.internal.ProjectDtos.ProjectResponse;
import com.scope.projects.internal.ProjectDtos.SubtaskPayload;
import com.scope.projects.internal.ProjectDtos.SubtaskResponse;
import com.scope.projects.internal.ProjectDtos.UpdateProjectRequest;
import com.scope.workitems.WorkItemNotFoundException;
import com.scope.workitems.WorkItemType;
import java.time.Instant;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest(ProjectController.class)
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class})
@DisplayName("API des projets")
class ProjectControllerTest {

    private static final UUID USER = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ProjectService projectService;

    private static RequestPostProcessor user() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(USER.toString()));
    }

    private static ProjectResponse response(String title) {
        return new ProjectResponse(UUID.randomUUID(), title, ProjectStatus.ACTIVE, null, false,
                List.of(new SubtaskResponse(UUID.randomUUID(), "Design", true)), new ProgressResponse(1, 1, 100),
                List.of(), NOW, NOW);
    }

    @Nested
    @DisplayName("GET /api/v1/projects")
    class ListProjects {

        @Test
        @DisplayName("Renvoie les projets de l'utilisateur du jeton")
        void shouldReturnProjectsOfTokenUser() {
            // Given
            given(projectService.list(USER)).willReturn(List.of(response("Scope")));

            // When
            var result = mvc.get().uri("/api/v1/projects").with(user()).exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$[0].title").isEqualTo("Scope");
            assertThat(result).bodyJson().extractingPath("$[0].subtasks[0].title").isEqualTo("Design");
            assertThat(result).bodyJson().extractingPath("$[0].progress.percent").isEqualTo(100.0);
        }

        @Test
        @DisplayName("Répond 401 sans jeton")
        void shouldRequireToken() {
            assertThat(mvc.get().uri("/api/v1/projects").exchange()).hasStatus(401);
        }
    }

    @Nested
    @DisplayName("POST /api/v1/projects")
    class Create {

        @Test
        @DisplayName("Crée le projet et répond 201")
        void shouldCreateProject() {
            // Given
            given(projectService.create(USER, new CreateProjectRequest("Garage", null))).willReturn(response("Garage"));

            // When
            var result = mvc.post().uri("/api/v1/projects").with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"Garage\"}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(201);
        }

        @Test
        @DisplayName("Refuse un titre vide")
        void shouldRejectBlankTitle() {
            var result = mvc.post().uri("/api/v1/projects").with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"\"}")
                    .exchange();

            assertThat(result).hasStatus(400);
            verifyNoInteractions(projectService);
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/projects/{id}")
    class Update {

        @Test
        @DisplayName("Transmet l'état complet avec les sous-tâches dans l'ordre")
        void shouldForwardFullState() {
            // Given
            var id = UUID.randomUUID();
            var subtaskId = UUID.randomUUID();
            given(projectService.update(eq(USER), eq(id), any())).willReturn(response("a"));

            // When
            var result = mvc.put().uri("/api/v1/projects/{id}", id).with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"title":"a","status":"PAUSED","deadline":null,
                             "subtasks":[{"id":"%s","title":"x","done":true},{"title":"y","done":false}]}
                            """.formatted(subtaskId))
                    .exchange();

            // Then
            assertThat(result).hasStatusOk();
            verify(projectService).update(USER, id, new UpdateProjectRequest("a", ProjectStatus.PAUSED, null,
                    List.of(new SubtaskPayload(subtaskId, "x", true), new SubtaskPayload(null, "y", false))));
        }

        @Test
        @DisplayName("Refuse une sous-tâche sans libellé")
        void shouldRejectBlankSubtask() {
            var result = mvc.put().uri("/api/v1/projects/{id}", UUID.randomUUID()).with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"a\",\"status\":\"IDEA\",\"subtasks\":[{\"title\":\" \",\"done\":false}]}")
                    .exchange();

            assertThat(result).hasStatus(400);
            verifyNoInteractions(projectService);
        }

        @Test
        @DisplayName("Répond 404 pour un projet inconnu ou d'un autre utilisateur")
        void shouldReturnNotFound() {
            // Given
            var id = UUID.randomUUID();
            given(projectService.update(eq(USER), eq(id), any()))
                    .willThrow(new WorkItemNotFoundException(WorkItemType.PROJECT, id));

            // When
            var result = mvc.put().uri("/api/v1/projects/{id}", id).with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"a\",\"status\":\"IDEA\",\"subtasks\":[]}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(404);
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/projects/{id}")
    class Delete {

        @Test
        @DisplayName("Supprime et répond 204")
        void shouldDelete() {
            var id = UUID.randomUUID();

            var result = mvc.delete().uri("/api/v1/projects/{id}", id).with(user()).exchange();

            assertThat(result).hasStatus(204);
            verify(projectService).delete(USER, id);
        }
    }
}
