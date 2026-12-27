package com.scope.tasks.internal;

import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import com.scope.tasks.internal.TaskDtos.CreateTaskRequest;
import com.scope.tasks.internal.TaskDtos.TaskResponse;
import com.scope.tasks.internal.TaskDtos.UpdateTaskRequest;
import com.scope.workitems.WorkItemNotFoundException;
import com.scope.workitems.WorkItemType;
import java.time.Instant;
import java.time.LocalDate;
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

@WebMvcTest(TaskController.class)
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class})
@DisplayName("API des tâches")
class TaskControllerTest {

    private static final UUID USER = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private TaskService taskService;

    private static RequestPostProcessor user() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(USER.toString()));
    }

    private static TaskResponse response(String title) {
        return new TaskResponse(UUID.randomUUID(), title, TaskStatus.TODO, false, LocalDate.parse("2026-12-20"), false, 0,
                List.of(), NOW, NOW);
    }

    @Nested
    @DisplayName("GET /api/v1/tasks")
    class ListTasks {

        @Test
        @DisplayName("Renvoie les tâches de l'utilisateur du jeton")
        void shouldReturnTasksOfTokenUser() {
            // Given
            given(taskService.list(USER)).willReturn(List.of(response("TT sondes")));

            // When
            var result = mvc.get().uri("/api/v1/tasks").with(user()).exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$[0].title").isEqualTo("TT sondes");
            assertThat(result).bodyJson().extractingPath("$[0].status").isEqualTo("TODO");
            assertThat(result).bodyJson().extractingPath("$[0].deadline").isEqualTo("2026-12-20");
        }

        @Test
        @DisplayName("Répond 401 sans jeton")
        void shouldRequireToken() {
            assertThat(mvc.get().uri("/api/v1/tasks").exchange()).hasStatus(401);
        }
    }

    @Nested
    @DisplayName("POST /api/v1/tasks")
    class Create {

        @Test
        @DisplayName("Crée la tâche et répond 201")
        void shouldCreateTask() {
            // Given
            given(taskService.create(USER, new CreateTaskRequest("Planches", true, null))).willReturn(response("Planches"));

            // When
            var result = mvc.post().uri("/api/v1/tasks").with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"Planches\",\"priority\":true}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(201);
        }

        @Test
        @DisplayName("Refuse un titre vide")
        void shouldRejectBlankTitle() {
            // When
            var result = mvc.post().uri("/api/v1/tasks").with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"  \"}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(400);
            assertThat(result).bodyJson().extractingPath("$.errors[0].field").isEqualTo("title");
            verifyNoInteractions(taskService);
        }

        @Test
        @DisplayName("Refuse un statut inconnu")
        void shouldRejectUnknownStatus() {
            var result = mvc.post().uri("/api/v1/tasks").with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"a\",\"status\":\"ARCHIVED\"}")
                    .exchange();

            assertThat(result).hasStatus(400);
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/tasks/{id}")
    class Update {

        @Test
        @DisplayName("Transmet l'état complet, échéance retirée comprise")
        void shouldForwardFullState() {
            // Given
            var id = UUID.randomUUID();
            given(taskService.update(eq(USER), eq(id), any())).willReturn(response("a"));

            // When
            var result = mvc.put().uri("/api/v1/tasks/{id}", id).with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"a\",\"status\":\"DOING\",\"priority\":false,\"deadline\":null}")
                    .exchange();

            // Then
            assertThat(result).hasStatusOk();
            verify(taskService).update(USER, id, new UpdateTaskRequest("a", TaskStatus.DOING, false, null));
        }

        @Test
        @DisplayName("Répond 404 pour une tâche inconnue ou d'un autre utilisateur")
        void shouldReturnNotFound() {
            // Given
            var id = UUID.randomUUID();
            given(taskService.update(eq(USER), eq(id), any()))
                    .willThrow(new WorkItemNotFoundException(WorkItemType.TASK, id));

            // When
            var result = mvc.put().uri("/api/v1/tasks/{id}", id).with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"title\":\"a\",\"status\":\"TODO\",\"priority\":false}")
                    .exchange();

            // Then
            assertThat(result).hasStatus(404);
            assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Élément introuvable");
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/tasks/{id}")
    class Delete {

        @Test
        @DisplayName("Supprime et répond 204")
        void shouldDelete() {
            // Given
            var id = UUID.randomUUID();

            // When
            var result = mvc.delete().uri("/api/v1/tasks/{id}", id).with(user()).exchange();

            // Then
            assertThat(result).hasStatus(204);
            verify(taskService).delete(USER, id);
        }
    }
}
