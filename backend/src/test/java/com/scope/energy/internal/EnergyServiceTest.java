package com.scope.energy.internal;

import com.scope.energy.internal.EnergyDtos.MeterView;
import com.scope.energy.internal.EnergyDtos.Status;
import com.scope.energy.internal.Readings.DayTotal;
import com.scope.energy.internal.Readings.Load;
import com.scope.energy.internal.Readings.Peak;
import com.scope.energy.internal.Tariff.Range;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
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
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Import({EnergyService.class, ReadingStore.class, ReadingImporter.class})
@DisplayName("Compteur et mesures")
class EnergyServiceTest {

    /** Dix heures à Paris : la veille est publiée. */
    private static final Instant NOW = Instant.parse("2026-12-31T09:00:00Z");
    private static final LocalDate TODAY = LocalDate.parse("2026-12-31");
    private static final LocalDate YESTERDAY = TODAY.minusDays(1);
    private static final String POINT = "11111111111111";
    private static final String TOKEN = EnergyTokens.token(POINT, Instant.parse("2029-01-01T00:00:00Z"));

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    private EnergyService service;
    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoBean
    private ConsoApiClient client;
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
        // Chaque jour demandé consomme 10 kWh.
        given(client.days(any(), any(), any(), any())).willAnswer(call -> call.getArgument(2, LocalDate.class)
                .datesUntil(call.getArgument(3)).map(day -> new DayTotal(day, 10_000)).toList());
        given(client.loads(any(), any(), any(), any())).willAnswer(call -> call.getArgument(2, LocalDate.class)
                .datesUntil(call.getArgument(3))
                .map(day -> new Load(day.atStartOfDay(Readings.ZONE).toInstant(), 30, 400)).toList());
        given(client.peaks(any(), any(), any(), any()))
                .willReturn(List.of(new Peak(Instant.parse("2026-12-30T18:00:00Z"), 4200)));
    }

    private UUID insertUser() {
        var id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO users (id, google_subject, email, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())""", id, id.toString(), id + "@example.com");
        return id;
    }

    private MeterView connect() {
        return meterOf(service.connect(owner, " " + TOKEN + "\n"));
    }

    private MeterView meterOf(Status status) {
        entityManager.flush();
        entityManager.clear();
        return Objects.requireNonNull(status.meter());
    }

    private void nowIs(Instant instant) {
        given(clock.instant()).willReturn(instant);
        clearInvocations(client);
    }

    private void daysFail(EnergyFailure failure) {
        willThrow(new EnergyException(failure)).given(client).days(any(), any(), any(), any());
    }

    private int count(String table) {
        return Objects.requireNonNull(jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class));
    }

    @Nested
    @DisplayName("Liaison")
    class Connect {

        @Test
        @DisplayName("Importe l'historique jusqu'à la veille, sans renvoyer le jeton ni le numéro complet")
        void shouldImportHistory() {
            var meter = connect();

            assertThat(meter.lastDay()).isEqualTo(YESTERDAY);
            assertThat(meter.firstDay()).isEqualTo(TODAY.minusDays(540));
            assertThat(meter.lastLoadDay()).isEqualTo(YESTERDAY);
            assertThat(meter.problem()).isNull();
            assertThat(meter.toString()).doesNotContain(TOKEN).doesNotContain(POINT);
            verify(client, times(4)).loads(any(), any(), any(), any());
        }

        @Test
        @DisplayName("S'arrête sans erreur au début du contrat")
        void shouldStopAtContractStart() {
            willAnswer(call -> {
                if (call.getArgument(2, LocalDate.class).isBefore(TODAY.minusDays(30))) {
                    throw new EnergyException(EnergyFailure.NO_DATA);
                }
                return List.of(new DayTotal(YESTERDAY, 1));
            }).given(client).days(any(), any(), any(), any());

            var meter = connect();

            assertThat(meter.problem()).isNull();
            assertThat(meter.firstDay()).isEqualTo(YESTERDAY);
        }

        @Test
        @DisplayName("Refuse un jeton illisible, expiré ou rejeté, sans rien enregistrer")
        void shouldRejectBadToken() {
            assertThatThrownBy(() -> service.connect(owner, "n'importe quoi")).isInstanceOf(EnergyException.class);
            assertThatThrownBy(() -> service.connect(owner, "a." + EnergyTokens.encode("[1]") + ".c"))
                    .isInstanceOf(EnergyException.class);
            assertThatThrownBy(() -> service.connect(owner, EnergyTokens.token(POINT, NOW)))
                    .isInstanceOf(EnergyException.class);
            verify(client, never()).days(any(), any(), any(), any());

            daysFail(EnergyFailure.INVALID_TOKEN);
            assertThatThrownBy(EnergyServiceTest.this::connect).isInstanceOf(EnergyException.class);
            assertThat(service.status(owner).meter()).isNull();
        }

        @Test
        @DisplayName("Garde le compteur si les données horaires manquent ou si Enedis tarde")
        void shouldKeepMeterOnTemporaryProblem() {
            willThrow(new EnergyException(EnergyFailure.NO_DATA)).given(client).loads(any(), any(), any(), any());
            assertThat(connect()).satisfies(meter -> {
                assertThat(meter.lastLoadDay()).isNull();
                assertThat(meter.problem()).isNull();
            });

            service.disconnect(owner);
            daysFail(EnergyFailure.NO_DATA);
            assertThat(connect().problem()).isEqualTo(EnergyFailure.NO_DATA.message());
        }

        @Test
        @DisplayName("Un nouveau jeton garde les mesures du même compteur, un autre compteur les remplace")
        void shouldReplaceTokenOrMeter() {
            connect();
            clearInvocations(client);

            service.connect(owner, EnergyTokens.token(POINT, Instant.parse("2030-01-01T00:00:00Z")));
            verify(client, never()).days(any(), any(), any(), any());

            daysFail(EnergyFailure.NO_DATA);
            var changed = meterOf(service.connect(owner,
                    EnergyTokens.token("22222222222222", Instant.parse("2030-01-01T00:00:00Z"))));
            assertThat(changed.pointId()).isEqualTo("2222");
            assertThat(changed.lastDay()).isNull();
        }
    }

    @Nested
    @DisplayName("Lecture quotidienne")
    class Sync {

        @Test
        @DisplayName("Attend 8 heures le lendemain, puis lit seulement le jour manquant")
        void shouldReadOncePerDay() {
            connect();

            nowIs(Instant.parse("2027-01-01T06:59:00Z"));
            service.sync(owner);
            verify(client, never()).days(any(), any(), any(), any());

            nowIs(Instant.parse("2027-01-01T07:01:00Z"));
            assertThat(meterOf(service.sync(owner)).lastDay()).isEqualTo(TODAY);
            service.sync(owner);
            verify(client, times(1)).days(TOKEN, POINT, TODAY, TODAY.plusDays(1));
            verify(client, times(1)).days(any(), any(), any(), any());
            verify(client, times(1)).loads(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Réessaie après deux heures si la veille tarde, sans alerter")
        void shouldRetryLateDay() {
            connect();
            var morning = Instant.parse("2027-01-01T08:00:00Z");
            daysFail(EnergyFailure.NO_DATA);

            nowIs(morning);
            assertThat(meterOf(service.sync(owner)).problem()).isNull();
            nowIs(morning.plus(Duration.ofMinutes(119)));
            service.sync(owner);
            verify(client, never()).days(any(), any(), any(), any());
            nowIs(morning.plus(EnergyService.RETRY_AFTER));
            service.sync(owner);
            verify(client, times(1)).days(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Un blocage arrête les essais jusqu'au lendemain et garde les mesures")
        void shouldNotInsistWhenBlocked() {
            connect();
            daysFail(EnergyFailure.BLOCKED);

            nowIs(Instant.parse("2027-01-01T08:00:00Z"));
            var blocked = meterOf(service.sync(owner));
            nowIs(Instant.parse("2027-01-01T20:00:00Z"));
            service.sync(owner);

            verify(client, never()).days(any(), any(), any(), any());
            assertThat(blocked.problem()).isEqualTo(EnergyFailure.BLOCKED.message());
            assertThat(blocked.lastDay()).isEqualTo(YESTERDAY);
        }
    }

    @Nested
    @DisplayName("Rapport, tarif et isolation")
    class Reports {

        private static final Tariff TARIFF = new Tariff(new BigDecimal("0.20160"), new BigDecimal("0.15790"),
                List.of(new Range(LocalTime.of(22, 0), LocalTime.of(6, 0)),
                        new Range(LocalTime.of(12, 30), LocalTime.of(14, 30))), new BigDecimal("15.74"));

        @Test
        @DisplayName("Affiche par défaut la période du dernier jour connu")
        void shouldReportLatestPeriod() {
            connect();

            var month = service.report(owner, Period.MONTH, null);
            var day = service.report(owner, Period.DAY, null);

            assertThat(month.knownDays()).isEqualTo(30);
            assertThat(month.totalWh()).isEqualTo(300_000);
            assertThat(month.changePercent()).isZero();
            assertThat(day.from()).isEqualTo(YESTERDAY);
            assertThat(day.peak()).isNotNull().extracting(EnergyReport.PeakView::va).isEqualTo(4200);
        }

        @Test
        @DisplayName("Garde le tarif tel que saisi et refuse un tarif incohérent")
        void shouldStoreTariff() {
            connect();

            assertThat(meterOf(service.changeTariff(owner, TARIFF)).tariff()).isEqualTo(TARIFF);
            assertThat(meterOf(service.status(owner)).tariff()).isEqualTo(TARIFF);
            assertThatThrownBy(() -> service.changeTariff(owner,
                    new Tariff(BigDecimal.ONE, BigDecimal.ONE, List.of(), BigDecimal.ONE)))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Un autre utilisateur ne voit ni ne modifie rien")
        void shouldIsolateOwners() {
            connect();
            clearInvocations(client);

            assertThat(service.status(other).meter()).isNull();
            assertThat(service.sync(other).meter()).isNull();
            assertThatThrownBy(() -> service.report(other, Period.DAY, null))
                    .isInstanceOf(MeterNotFoundException.class);
            assertThatThrownBy(() -> service.changeTariff(other, TARIFF)).isInstanceOf(MeterNotFoundException.class);
            assertThatThrownBy(() -> service.disconnect(other)).isInstanceOf(MeterNotFoundException.class);
            verify(client, never()).days(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Oublier le compteur efface toutes ses mesures")
        void shouldForgetEverything() {
            connect();

            service.disconnect(owner);
            entityManager.flush();

            assertThat(count("energy_meters") + count("energy_days") + count("energy_loads")).isZero();
        }
    }
}
