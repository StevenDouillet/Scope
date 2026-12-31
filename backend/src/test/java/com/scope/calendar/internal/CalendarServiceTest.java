package com.scope.calendar.internal;

import com.scope.calendar.internal.CalendarDtos.NewSource;
import com.scope.calendar.internal.CalendarDtos.SourceChanges;
import com.scope.calendar.internal.CalendarDtos.SourceView;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Import({CalendarService.class, FeedReader.class})
@DisplayName("Calendriers suivis")
class CalendarServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-31T10:00:00Z");
    private static final LocalDate DAY = LocalDate.parse("2027-01-04");
    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final URI URL = URI.create("https://calendar.example.com/secret.ics");

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    private CalendarService service;
    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoBean
    private FeedClient client;
    @MockitoBean
    private Clock clock;

    private UUID owner;
    private UUID other;

    @BeforeEach
    void setUp() {
        owner = insertUser();
        other = insertUser();
        given(clock.getZone()).willReturn(ZoneOffset.UTC);
        given(clock.instant()).willReturn(NOW);
        given(client.fetch(URL)).willReturn(calendar("Dentiste"));
    }

    private UUID insertUser() {
        var id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO users (id, google_subject, email, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())""", id, id.toString(), id + "@example.com");
        return id;
    }

    private static String calendar(String title) {
        return "BEGIN:VCALENDAR\r\nVERSION:2.0\r\nBEGIN:VEVENT\r\nUID:a\r\nSUMMARY:" + title
                + "\r\nDTSTART:20270104T090000Z\r\nEND:VEVENT\r\nEND:VCALENDAR";
    }

    private SourceView add() {
        var added = service.add(owner, new NewSource(" Perso ", CalendarColor.BLUE, "webcal://calendar.example.com/secret.ics"));
        reload();
        return added;
    }

    private void reload() {
        entityManager.flush();
        entityManager.clear();
    }

    private List<String> titles(UUID user) {
        return service.events(user, DAY, DAY, PARIS).stream().map(CalendarEvent::title).toList();
    }

    @Nested
    @DisplayName("Ajout")
    class Add {

        @Test
        @DisplayName("Lit le calendrier aussitôt et affiche ses événements")
        void shouldAddAndRead() {
            var added = add();

            assertThat(added.name()).isEqualTo("Perso");
            assertThat(added.host()).isEqualTo("calendar.example.com");
            assertThat(added.toString()).doesNotContain("secret");
            assertThat(titles(owner)).containsExactly("Dentiste");
        }

        @Test
        @DisplayName("N'enregistre rien si le lien ne marche pas")
        void shouldRejectUnreadableLink() {
            given(client.fetch(any())).willThrow(new FeedException(FeedFailure.NOT_A_CALENDAR));

            assertThatThrownBy(CalendarServiceTest.this::add).isInstanceOf(FeedException.class);
            assertThat(service.sources(owner)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Synchronisation")
    class Sync {

        @Test
        @DisplayName("Ne relit pas un calendrier récent, sauf à la demande après 30 secondes")
        void shouldRespectDelays() {
            add();

            given(clock.instant()).willReturn(NOW.plusSeconds(60));
            service.sync(owner, false);
            verify(client, times(1)).fetch(any());

            given(client.fetch(URL)).willReturn(calendar("Dentiste déplacé"));
            service.sync(owner, true);
            reload();
            assertThat(titles(owner)).containsExactly("Dentiste déplacé");

            service.sync(owner, true);
            verify(client, times(2)).fetch(any());
        }

        @Test
        @DisplayName("Garde les derniers événements connus après un échec, puis efface le problème")
        void shouldKeepLastKnownEvents() {
            add();
            given(clock.instant()).willReturn(NOW.plus(CalendarService.STALE_AFTER));
            given(client.fetch(URL)).willThrow(new FeedException(FeedFailure.REFUSED));

            var failed = service.sync(owner, false);
            reload();

            assertThat(failed).singleElement().satisfies(source -> {
                assertThat(source.problem()).isEqualTo(FeedFailure.REFUSED.message());
                assertThat(source.syncedAt()).isEqualTo(NOW);
            });
            assertThat(titles(owner)).containsExactly("Dentiste");
        }
    }

    @Nested
    @DisplayName("Affichage et retrait")
    class Change {

        @Test
        @DisplayName("Un calendrier masqué n'a plus d'événements ; retiré, il ne laisse rien")
        void shouldHideThenRemove() {
            var id = add().id();

            service.change(owner, id, new SourceChanges("Perso", CalendarColor.RED, false));
            reload();
            assertThat(titles(owner)).isEmpty();

            service.remove(owner, id);
            reload();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM calendar_feeds", Integer.class)).isZero();
        }

        @Test
        @DisplayName("Un autre utilisateur ne voit ni ne modifie rien")
        void shouldIsolateOwners() {
            var id = add().id();
            var changes = new SourceChanges("Pris", CalendarColor.RED, true);
            given(clock.instant()).willReturn(NOW.plus(CalendarService.STALE_AFTER));

            assertThat(service.sources(other)).isEmpty();
            assertThat(titles(other)).isEmpty();
            assertThat(service.sync(other, true)).isEmpty();
            verify(client, times(1)).fetch(any());
            assertThatThrownBy(() -> service.change(other, id, changes))
                    .isInstanceOf(CalendarSourceNotFoundException.class);
            assertThatThrownBy(() -> service.remove(other, id)).isInstanceOf(CalendarSourceNotFoundException.class);
        }

        @Test
        @DisplayName("Refuse une période inversée ou de plus de 400 jours")
        void shouldLimitPeriod() {
            assertThatThrownBy(() -> service.events(owner, DAY, DAY.minusDays(1), PARIS))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.events(owner, DAY, DAY.plusDays(401), PARIS))
                    .isInstanceOf(IllegalArgumentException.class);
            verify(client, never()).fetch(any());
        }
    }
}
