package com.scope.workitems.internal;

import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import com.scope.workitems.TagCount;
import com.scope.workitems.TagIndexService;
import com.scope.workitems.UpcomingDeadline;
import com.scope.workitems.UpcomingDeadlineService;
import com.scope.workitems.WorkItemHandler;
import com.scope.workitems.WorkItemType;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(WorkItemController.class)
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class})
@DisplayName("API des éléments de travail")
class WorkItemControllerTest {

    private static final UUID USER = UUID.randomUUID();

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private UpcomingDeadlineService deadlines;

    @MockitoBean
    private TagIndexService tagIndexService;

    @MockitoBean
    private WorkItemStatsService statsService;

    @MockitoBean
    private WorkItemHandlerRegistry handlers;

    @MockitoBean
    private Clock clock;

    @Nested
    @DisplayName("GET /api/v1/work-items/tags")
    class Tags {

        @Test
        @DisplayName("Renvoie les étiquettes de l'utilisateur avec leur nombre d'éléments")
        void shouldReturnTagCounts() {
            // Given
            given(tagIndexService.countTags(USER)).willReturn(List.of(new TagCount("tt", "TT", 4)));

            // When
            var result = mvc.get().uri("/api/v1/work-items/tags")
                    .with(jwt().jwt(j -> j.subject(USER.toString())))
                    .exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().isEqualTo("[{\"key\":\"tt\",\"label\":\"TT\",\"count\":4}]");
        }
    }

    @Nested
    @DisplayName("GET /api/v1/work-items/deadlines")
    class Deadlines {

        @Test
        @DisplayName("Utilise la date du jour fournie par le client")
        void shouldUseClientDate() {
            // Given
            var today = LocalDate.parse("2026-12-14");
            given(deadlines.upcoming(USER, today, 31)).willReturn(List.of(new UpcomingDeadline(
                    WorkItemType.TASK, UUID.randomUUID(), "TT sondes", LocalDate.parse("2026-12-15"), 1)));

            // When
            var result = mvc.get().uri("/api/v1/work-items/deadlines?today=2026-12-14")
                    .with(jwt().jwt(j -> j.subject(USER.toString())))
                    .exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$[0].type").isEqualTo("TASK");
            assertThat(result).bodyJson().extractingPath("$[0].deadline").isEqualTo("2026-12-15");
            assertThat(result).bodyJson().extractingPath("$[0].days").isEqualTo(1);
        }

        @Test
        @DisplayName("Prend la date UTC du serveur sans date fournie")
        void shouldDefaultToServerDate() {
            // Given
            given(clock.instant()).willReturn(Instant.parse("2026-12-14T23:30:00Z"));
            given(clock.getZone()).willReturn(ZoneOffset.UTC);
            given(deadlines.upcoming(USER, LocalDate.parse("2026-12-14"), 31)).willReturn(List.of());

            // When
            var result = mvc.get().uri("/api/v1/work-items/deadlines")
                    .with(jwt().jwt(j -> j.subject(USER.toString())))
                    .exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().isEqualTo("[]");
        }

        @Test
        @DisplayName("Répond 400 sur une date mal formée")
        void shouldRejectMalformedDate() {
            var result = mvc.get().uri("/api/v1/work-items/deadlines?today=14/12/2026")
                    .with(jwt().jwt(j -> j.subject(USER.toString())))
                    .exchange();

            assertThat(result).hasStatus(400);
        }

        @Test
        @DisplayName("Répond 401 sans jeton")
        void shouldRequireToken() {
            assertThat(mvc.get().uri("/api/v1/work-items/deadlines").exchange()).hasStatus(401);
        }
    }

    @Nested
    @DisplayName("GET /api/v1/work-items/stats")
    class Stats {

        @Test
        @DisplayName("Renvoie le décompte par type et par statut")
        void shouldReturnStats() {
            // Given
            var byStatus = new java.util.LinkedHashMap<String, Long>();
            byStatus.put("TODO", 3L);
            byStatus.put("DONE", 1L);
            given(statsService.statsOf(USER)).willReturn(List.of(new WorkItemStats(WorkItemType.TASK, 4, 3, byStatus)));

            // When
            var result = mvc.get().uri("/api/v1/work-items/stats")
                    .with(jwt().jwt(j -> j.subject(USER.toString())))
                    .exchange();

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$[0].open").isEqualTo(3);
            assertThat(result).bodyJson().extractingPath("$[0].byStatus.TODO").isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("PUT /api/v1/work-items/order")
    class Order {

        @Test
        @DisplayName("Transmet l'ordre au module concerné, pour l'utilisateur du jeton")
        void shouldForwardOrder() {
            // Given
            var first = UUID.randomUUID();
            var second = UUID.randomUUID();
            var handler = mock(WorkItemHandler.class);
            given(handlers.handlerFor(WorkItemType.PROJECT)).willReturn(handler);

            // When
            var result = mvc.put().uri("/api/v1/work-items/order")
                    .with(jwt().jwt(j -> j.subject(USER.toString())))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"type\":\"PROJECT\",\"ids\":[\"%s\",\"%s\"]}".formatted(first, second))
                    .exchange();

            // Then
            assertThat(result).hasStatus(204);
            verify(handler).reorder(USER, List.of(first, second));
        }

        @Test
        @DisplayName("Refuse une demande sans type")
        void shouldRequireType() {
            var result = mvc.put().uri("/api/v1/work-items/order")
                    .with(jwt().jwt(j -> j.subject(USER.toString())))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"ids\":[]}")
                    .exchange();

            assertThat(result).hasStatus(400);
        }
    }
}
