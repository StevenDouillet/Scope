package com.scope.energy.internal;

import com.scope.energy.internal.EnergyReport.Data;
import com.scope.energy.internal.Readings.DayTotal;
import com.scope.energy.internal.Readings.Load;
import com.scope.energy.internal.Tariff.Range;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Rapport de consommation")
class EnergyReportTest {

    private static final LocalDate DAY = LocalDate.parse("2026-12-30");
    private static final Tariff BASE = new Tariff(new BigDecimal("0.20"), null, List.of(), new BigDecimal("15"));
    private static final Tariff OFF_PEAK = new Tariff(new BigDecimal("0.20"), new BigDecimal("0.10"),
            List.of(new Range(LocalTime.of(22, 0), LocalTime.of(6, 0))), BigDecimal.ZERO);

    /** Courbe complète d'un jour ; la puissance dépend de l'heure locale. */
    private static List<Load> loads(LocalDate day, IntUnaryOperator wattsAtHour) {
        var loads = new ArrayList<Load>();
        var end = day.plusDays(1).atStartOfDay(Readings.ZONE);
        for (var at = day.atStartOfDay(Readings.ZONE); at.isBefore(end); at = at.plusMinutes(30)) {
            loads.add(new Load(at.toInstant(), 30, wattsAtHour.applyAsInt(at.getHour())));
        }
        return loads;
    }

    private static List<DayTotal> days(LocalDate from, int count, long wh) {
        return from.datesUntil(from.plusDays(count)).map(day -> new DayTotal(day, wh)).toList();
    }

    private static Data data(List<DayTotal> days, List<DayTotal> previous, List<Load> loads) {
        return new Data(days, previous, loads, null, DAY.plusDays(1));
    }

    @Nested
    @DisplayName("Coût")
    class Costs {

        @Test
        @DisplayName("Option Base : énergie au prix du kWh, abonnement au nombre de jours connus")
        void shouldPriceBase() {
            var report = EnergyReport.of(Period.DAY, DAY, data(days(DAY, 1, 10_000), List.of(), List.of()), BASE);

            assertThat(report.cost()).isEqualTo(
                    new EnergyReport.Cost(new BigDecimal("2.00"), new BigDecimal("0.49"), new BigDecimal("2.49")));
            assertThat(report.offPeakPercent()).isNull();
        }

        @Test
        @DisplayName("Heures creuses : la courbe répartit la consommation, même à cheval sur minuit")
        void shouldSplitOffPeak() {
            // Given : 8 h creuses à 1 000 W, 16 h pleines à 500 W, donc moitié-moitié
            var loads = loads(DAY, hour -> hour >= 22 || hour < 6 ? 1000 : 500);

            var report = EnergyReport.of(Period.DAY, DAY, data(days(DAY, 1, 16_000), List.of(), loads), OFF_PEAK);

            assertThat(report.offPeakPercent()).isEqualTo(50);
            assertThat(report.cost()).extracting(EnergyReport.Cost::energy).isEqualTo(new BigDecimal("2.40"));
        }

        @Test
        @DisplayName("Un jour sans courbe prend la répartition moyenne ; sans aucune courbe, pas de coût")
        void shouldEstimateMissingLoads() {
            var monday = LocalDate.parse("2026-12-28");
            var twoDays = days(monday, 2, 10_000);

            var estimated = EnergyReport.of(Period.WEEK, monday,
                    data(twoDays, List.of(), loads(monday, hour -> 500)), OFF_PEAK);
            var unknown = EnergyReport.of(Period.WEEK, monday, data(twoDays, List.of(), List.of()), OFF_PEAK);

            // Puissance constante : un tiers en heures creuses.
            assertThat(estimated.cost()).extracting(EnergyReport.Cost::energy).isEqualTo(new BigDecimal("3.33"));
            assertThat(unknown.cost()).isNull();
        }
    }

    @Nested
    @DisplayName("Projection")
    class Projections {

        private static final LocalDate DECEMBER = LocalDate.parse("2026-12-01");

        @Test
        @DisplayName("Étend au mois entier la moyenne des jours connus, abonnement compris")
        void shouldProjectCurrentMonth() {
            var report = EnergyReport.of(Period.MONTH, DECEMBER,
                    data(days(DECEMBER, 10, 10_000), List.of(), List.of()), BASE);

            // 20 € d'énergie et 4,93 € d'abonnement pour dix jours.
            assertThat(report.projection())
                    .isEqualTo(new EnergyReport.Projection(310_000, new BigDecimal("77")));
        }

        @Test
        @DisplayName("Ne projette ni un mois passé, ni deux jours, ni une année")
        void shouldNotProject() {
            var november = LocalDate.parse("2026-11-01");

            assertThat(EnergyReport.of(Period.MONTH, november,
                    data(days(november, 20, 1), List.of(), List.of()), null).projection()).isNull();
            assertThat(EnergyReport.of(Period.MONTH, DECEMBER,
                    data(days(DECEMBER, 2, 1), List.of(), List.of()), null).projection()).isNull();
            assertThat(EnergyReport.of(Period.YEAR, LocalDate.parse("2026-01-01"),
                    data(days(DECEMBER, 10, 1), List.of(), List.of()), null).projection()).isNull();
        }

        @Test
        @DisplayName("Chiffre une année de consommation permanente au prix moyen du kWh")
        void shouldPriceBaseLoad() {
            // 100 W pendant 8 760 h, soit 876 kWh à 0,20 €.
            var report = EnergyReport.of(Period.DAY, DAY,
                    data(days(DAY, 1, 2_400), List.of(), loads(DAY, hour -> 100)), BASE);

            assertThat(report.baseYearlyCost()).isEqualTo(new BigDecimal("175"));
        }
    }

    @Nested
    @DisplayName("Comparaison")
    class Changes {

        private static final LocalDate MARCH = LocalDate.parse("2026-03-01");
        private static final LocalDate FEBRUARY = LocalDate.parse("2026-02-01");

        private Integer change(List<DayTotal> current, List<DayTotal> previous) {
            return EnergyReport.of(Period.MONTH, MARCH, data(current, previous, List.of()), null).changePercent();
        }

        @Test
        @DisplayName("Un mois en cours se compare au même nombre de jours du mois précédent")
        void shouldCompareSameElapsedDays() {
            var february = new ArrayList<>(days(FEBRUARY, 10, 10_000));
            february.addAll(days(FEBRUARY.plusDays(10), 18, 90_000));

            assertThat(change(days(MARCH, 10, 12_000), february)).isEqualTo(20);
        }

        @Test
        @DisplayName("Deux mois de longueurs différentes se comparent par jour")
        void shouldCompareDailyAverages() {
            assertThat(change(days(MARCH, 31, 10_000), days(FEBRUARY, 28, 10_000))).isZero();
        }

        @Test
        @DisplayName("Pas de comparaison avec une période mal connue")
        void shouldNotCompareUnknownPeriod() {
            assertThat(change(days(MARCH, 10, 10_000), days(FEBRUARY.plusDays(6), 4, 10_000))).isNull();
            assertThat(change(List.of(), days(FEBRUARY, 28, 10_000))).isNull();
        }
    }

    @Nested
    @DisplayName("Points et consommation permanente")
    class Points {

        @Test
        @DisplayName("Un jour de changement d'heure a 46 ou 50 demi-heures, manquantes comprises")
        void shouldFollowClockChanges() {
            var spring = LocalDate.parse("2026-03-29");
            var autumn = LocalDate.parse("2026-10-25");

            var short46 = EnergyReport.of(Period.DAY, spring, data(List.of(), List.of(),
                    loads(spring, hour -> 100).subList(0, 10)), null);
            var long50 = EnergyReport.of(Period.DAY, autumn, data(List.of(), List.of(),
                    loads(autumn, hour -> 100)), null);

            assertThat(short46.points()).hasSize(46);
            assertThat(short46.points().getLast().value()).isNull();
            assertThat(long50.points()).hasSize(50).allSatisfy(point -> assertThat(point.value()).isEqualTo(100));
        }

        @Test
        @DisplayName("Une année se lit par mois, les mois inconnus restant vides")
        void shouldGroupYearByMonth() {
            var year = LocalDate.parse("2026-01-01");

            var report = EnergyReport.of(Period.YEAR, year, data(days(DAY, 2, 5_000), List.of(), List.of()), null);

            assertThat(report.to()).isEqualTo(LocalDate.parse("2026-12-31"));
            assertThat(report.points()).hasSize(12).first().isEqualTo(new EnergyReport.Point("2026-01", null));
            assertThat(report.points()).last().isEqualTo(new EnergyReport.Point("2026-12", 10_000L));
        }

        @Test
        @DisplayName("La consommation permanente ignore les pointes et demande une journée de courbe")
        void shouldFindBaseLoad() {
            var loads = loads(DAY, hour -> hour < 6 ? 120 : 1500);

            assertThat(EnergyReport.of(Period.DAY, DAY, data(List.of(), List.of(), loads), null).baseWatts())
                    .isEqualTo(120);
            assertThat(EnergyReport.of(Period.DAY, DAY, data(List.of(), List.of(), loads.subList(0, 12)), null)
                    .baseWatts()).isNull();
        }
    }
}
