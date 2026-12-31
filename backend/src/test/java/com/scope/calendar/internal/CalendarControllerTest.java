package com.scope.calendar.internal;

import com.scope.calendar.internal.CalendarDtos.SourceView;
import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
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
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest(CalendarController.class)
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class})
@DisplayName("API du calendrier")
class CalendarControllerTest {

    private static final UUID USER = UUID.randomUUID();
    private static final String DRAFT = """
            {"name":"Perso","color":"BLUE","url":"webcal://p1.icloud.com/x"}""";

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private CalendarService service;

    private static RequestPostProcessor user() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(USER.toString()));
    }

    private MvcTestResult add(String json) {
        return mvc.post().uri("/api/v1/calendar/sources").with(user())
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult events(String zone) {
        return mvc.get().uri("/api/v1/calendar/events?from=2027-01-04&to=2027-01-05&zone=" + zone).with(user())
                .exchange();
    }

    @Nested
    @DisplayName("Calendriers")
    class Sources {

        @Test
        @DisplayName("Ajoute un calendrier sans jamais renvoyer son lien")
        void shouldAddSource() {
            given(service.add(eq(USER), any())).willReturn(new SourceView(UUID.randomUUID(), "Perso",
                    CalendarColor.BLUE, true, "p1.icloud.com", Instant.EPOCH, null));

            var result = add(DRAFT);

            assertThat(result).hasStatus(201).bodyJson().doesNotHavePath("$.url");
        }

        @Test
        @DisplayName("Explique un lien illisible")
        void shouldExplainUnreadableLink() {
            given(service.add(any(), any())).willThrow(new FeedException(FeedFailure.NOT_A_CALENDAR));

            assertThat(add(DRAFT)).hasStatus(422).bodyJson().extractingPath("$.detail")
                    .isEqualTo(FeedFailure.NOT_A_CALENDAR.message());
        }

        @Test
        @DisplayName("Refuse une saisie incomplète")
        void shouldValidate() {
            assertThat(add("{\"name\":\" \",\"color\":\"BLUE\",\"url\":\"x\"}")).hasStatus(400);
            assertThat(add("{\"name\":\"Perso\",\"color\":\"NONE\",\"url\":\"x\"}")).hasStatus(400);
            verifyNoInteractions(service);
        }
    }

    @Nested
    @DisplayName("Événements")
    class Events {

        @Test
        @DisplayName("Lit une période dans le fuseau demandé et refuse un fuseau inconnu")
        void shouldReadEvents() {
            given(service.events(USER, LocalDate.parse("2027-01-04"), LocalDate.parse("2027-01-05"),
                    ZoneId.of("Europe/Paris"))).willReturn(List.of());

            assertThat(events("Europe/Paris")).hasStatusOk();
            assertThat(events("Nulle/Part")).hasStatus(400);
        }

        @Test
        @DisplayName("Répond 401 sans jeton")
        void shouldRequireToken() {
            assertThat(mvc.get().uri("/api/v1/calendar/sources").exchange()).hasStatus(401);
            assertThat(mvc.post().uri("/api/v1/calendar/sync").exchange()).hasStatus(401);
        }
    }
}
