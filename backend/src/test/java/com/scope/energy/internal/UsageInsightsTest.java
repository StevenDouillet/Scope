package com.scope.energy.internal;

import com.scope.energy.internal.Readings.DayTotal;
import com.scope.energy.internal.Readings.Load;
import com.scope.energy.internal.UsageInsights.Breakdown;
import com.scope.energy.internal.UsageInsights.Habit;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntBiFunction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Indices sur les usages")
class UsageInsightsTest {

    private static final LocalDate MONDAY = LocalDate.parse("2026-12-07");
    private static final int BASE = 100;

    /** Courbe complète de plusieurs jours ; la puissance dépend du rang du jour et de l'heure. */
    private static List<Load> loads(int days, ToIntBiFunction<Integer, LocalTime> watts) {
        var loads = new ArrayList<Load>();
        for (int day = 0; day < days; day++) {
            var start = MONDAY.plusDays(day).atStartOfDay(Readings.ZONE);
            for (int slot = 0; slot < 48; slot++) {
                var at = start.plusMinutes(30L * slot);
                loads.add(new Load(at.toInstant(), 30, watts.applyAsInt(day, at.toLocalTime())));
            }
        }
        return loads;
    }

    private static UsageInsights insights(List<Load> loads) {
        return UsageInsights.of(List.of(), loads, BASE);
    }

    @Nested
    @DisplayName("Habitudes")
    class Habits {

        private static boolean isNight(LocalTime time) {
            return time.getHour() >= 23 || time.getHour() < 1;
        }

        @Test
        @DisplayName("Repère un appareil programmé, même à cheval sur minuit et absent un jour")
        void shouldFindNightlyDevice() {
            var loads = loads(6, (day, time) -> isNight(time) && day != 2 ? 2100 : BASE);

            assertThat(insights(loads).habits())
                    .containsExactly(new Habit(LocalTime.of(23, 0), LocalTime.of(1, 0), 2000));
        }

        @Test
        @DisplayName("Ignore ce qui est irrégulier ou observé trop peu de jours")
        void shouldIgnoreIrregularUse() {
            assertThat(insights(loads(6, (day, time) -> isNight(time) && day % 2 == 0 ? 2100 : BASE)).habits())
                    .isEmpty();
            assertThat(insights(loads(4, (day, time) -> isNight(time) ? 2100 : BASE)).habits()).isEmpty();
        }

        @Test
        @DisplayName("Une forte consommation toute la journée n'est pas une habitude")
        void shouldIgnoreConstantUse() {
            assertThat(insights(loads(6, (day, time) -> 3000)).habits()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Pics et répartition")
    class Surges {

        @Test
        @DisplayName("Réunit les demi-heures qui se suivent et classe les pics par énergie")
        void shouldRankSurges() {
            var loads = loads(1, (day, time) -> switch (time.getHour()) {
                case 12 -> 3100;
                case 19, 20 -> 2100;
                default -> BASE;
            });

            assertThat(insights(loads).surges()).satisfiesExactly(
                    evening -> {
                        assertThat(evening.start().toString()).isEqualTo("2026-12-07T19:00+01:00");
                        assertThat(evening.end().toString()).isEqualTo("2026-12-07T21:00+01:00");
                        assertThat(evening.wh()).isEqualTo(4000);
                    },
                    noon -> assertThat(noon.wh()).isEqualTo(3000));
        }

        @Test
        @DisplayName("Un trou dans la courbe sépare deux pics, et cinq pics au plus sont gardés")
        void shouldSplitOnGap() {
            var gap = loads(1, (day, time) -> time.getHour() == 12 ? 2100 : BASE);
            gap.removeIf(load -> LocalTime.ofInstant(load.startsAt(), Readings.ZONE).equals(LocalTime.of(12, 0)));
            gap.add(new Load(gap.getLast().startsAt().plusSeconds(7200), 30, 2100));

            assertThat(insights(gap).surges()).hasSize(2).allSatisfy(surge -> assertThat(surge.wh()).isEqualTo(1000));
            assertThat(insights(loads(6, (day, time) -> time.getHour() == 12 ? 2100 : BASE)).surges()).hasSize(5);
        }

        @Test
        @DisplayName("Répartit la consommation entre permanent, gros appareils et reste")
        void shouldBreakDown() {
            // Given : 24 h à 100 W, plus 1 h à +2 000 W et 2 h à +800 W, soit 6 kWh
            var loads = loads(1, (day, time) -> switch (time.getHour()) {
                case 12 -> 2100;
                case 19, 20 -> 900;
                default -> BASE;
            });

            assertThat(insights(loads).breakdown()).isEqualTo(new Breakdown(40, 33, 27));
        }

        @Test
        @DisplayName("Sans consommation permanente connue, ni répartition, ni pic, ni habitude")
        void shouldStaySilentWithoutBase() {
            var insights = UsageInsights.of(List.of(), loads(1, (day, time) -> 3000).subList(0, 4), null);

            assertThat(insights.breakdown()).isNull();
            assertThat(insights.surges()).isEmpty();
            assertThat(insights.habits()).isEmpty();
            assertThat(insights.hourlyWatts()).isEmpty();
            assertThat(insights.detailedDays()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Moyennes")
    class Averages {

        @Test
        @DisplayName("Calcule la journée type, heure par heure")
        void shouldAverageHours() {
            var hourly = insights(loads(2, (day, time) -> time.getHour() == 8 ? 500 + day * 1000 : BASE))
                    .hourlyWatts();

            assertThat(hourly).hasSize(24);
            assertThat(hourly.get(8)).isEqualTo(1000);
            assertThat(hourly.get(9)).isEqualTo(BASE);
        }

        @Test
        @DisplayName("Compare les jours de la semaine et trouve les extrêmes")
        void shouldAverageWeekdays() {
            var days = MONDAY.datesUntil(MONDAY.plusDays(8))
                    .map(day -> new DayTotal(day, day.getDayOfMonth() * 1000L)).toList();

            var insights = UsageInsights.of(days, List.of(), null);

            assertThat(insights.weekdayWh()).hasSize(7).first().isEqualTo(10_500L);
            assertThat(insights.highestDay()).isEqualTo(days.getLast());
            assertThat(insights.lowestDay()).isEqualTo(days.getFirst());
            assertThat(UsageInsights.of(days.subList(0, 1), List.of(), null).weekdayWh()).isEmpty();
            assertThat(UsageInsights.of(days.subList(0, 1), List.of(), null).highestDay()).isNull();
        }
    }
}
