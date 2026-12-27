package com.scope.jobsearch.internal;

import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import com.scope.jobsearch.internal.JobApplicationDtos.CreateJobApplicationRequest;
import com.scope.jobsearch.internal.JobApplicationDtos.JobApplicationResponse;
import com.scope.jobsearch.internal.JobApplicationDtos.UpdateJobApplicationRequest;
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

@WebMvcTest(JobApplicationController.class)
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class})
@DisplayName("API des candidatures")
class JobApplicationControllerTest {

    private static final UUID USER = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private JobApplicationService service;

    private static RequestPostProcessor user() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(USER.toString()));
    }

    private static JobApplicationResponse response(String company) {
        return new JobApplicationResponse(UUID.randomUUID(), company, "Dev", "", "", JobApplicationStatus.APPLIED,
                NOW, NOW, null, false, 0, NOW, NOW);
    }

    @Nested
    @DisplayName("GET /api/v1/job-applications")
    class ListApplications {

        @Test
        @DisplayName("Renvoie les candidatures de l'utilisateur du jeton")
        void shouldReturnApplicationsOfTokenUser() {
            given(service.list(USER)).willReturn(List.of(response("Acme")));

            var result = mvc.get().uri("/api/v1/job-applications").with(user()).exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$[0].company").isEqualTo("Acme");
            assertThat(result).bodyJson().extractingPath("$[0].status").isEqualTo("APPLIED");
        }

        @Test
        @DisplayName("Répond 401 sans jeton")
        void shouldRequireToken() {
            assertThat(mvc.get().uri("/api/v1/job-applications").exchange()).hasStatus(401);
        }
    }

    @Nested
    @DisplayName("POST /api/v1/job-applications")
    class Create {

        @Test
        @DisplayName("Crée la candidature et répond 201")
        void shouldCreate() {
            given(service.create(USER, new CreateJobApplicationRequest("Acme", "Dev", null, null)))
                    .willReturn(response("Acme"));

            var result = mvc.post().uri("/api/v1/job-applications").with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"company\":\"Acme\",\"role\":\"Dev\"}")
                    .exchange();

            assertThat(result).hasStatus(201);
        }

        @Test
        @DisplayName("Refuse une entreprise vide")
        void shouldRejectBlankCompany() {
            var result = mvc.post().uri("/api/v1/job-applications").with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"company\":\" \"}")
                    .exchange();

            assertThat(result).hasStatus(400);
            verifyNoInteractions(service);
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/job-applications/{id}")
    class Update {

        @Test
        @DisplayName("Transmet l'état complet")
        void shouldForwardFullState() {
            var id = UUID.randomUUID();
            given(service.update(eq(USER), eq(id), any())).willReturn(response("Acme"));

            var result = mvc.put().uri("/api/v1/job-applications/{id}", id).with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"company":"Acme","role":"Dev","url":"","notes":"n","status":"INTERVIEW","deadline":null}
                            """)
                    .exchange();

            assertThat(result).hasStatusOk();
            verify(service).update(USER, id,
                    new UpdateJobApplicationRequest("Acme", "Dev", "", "n", JobApplicationStatus.INTERVIEW, null));
        }

        @Test
        @DisplayName("Répond 404 pour une candidature inconnue ou d'un autre utilisateur")
        void shouldReturnNotFound() {
            var id = UUID.randomUUID();
            given(service.update(eq(USER), eq(id), any()))
                    .willThrow(new WorkItemNotFoundException(WorkItemType.JOB_APPLICATION, id));

            var result = mvc.put().uri("/api/v1/job-applications/{id}", id).with(user())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"company\":\"a\",\"role\":\"\",\"url\":\"\",\"notes\":\"\",\"status\":\"APPLIED\"}")
                    .exchange();

            assertThat(result).hasStatus(404);
        }
    }

    @Nested
    @DisplayName("POST /api/v1/job-applications/{id}/follow-ups")
    class FollowUp {

        @Test
        @DisplayName("Note la relance")
        void shouldRecordFollowUp() {
            var id = UUID.randomUUID();
            given(service.recordFollowUp(USER, id)).willReturn(response("Acme"));

            var result = mvc.post().uri("/api/v1/job-applications/{id}/follow-ups", id).with(user()).exchange();

            assertThat(result).hasStatusOk();
            verify(service).recordFollowUp(USER, id);
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/job-applications/{id}")
    class Delete {

        @Test
        @DisplayName("Supprime et répond 204")
        void shouldDelete() {
            var id = UUID.randomUUID();

            var result = mvc.delete().uri("/api/v1/job-applications/{id}", id).with(user()).exchange();

            assertThat(result).hasStatus(204);
            verify(service).delete(USER, id);
        }
    }
}
