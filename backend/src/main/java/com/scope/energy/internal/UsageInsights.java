package com.scope.energy.internal;

import com.scope.energy.internal.Readings.DayTotal;
import com.scope.energy.internal.Readings.Load;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * Ce que la courbe de charge révèle des usages.
 *
 * <p>Le compteur ne mesure qu'un total : aucun appareil n'est identifié. Ces indices décrivent le
 * comportement de la consommation, que l'utilisateur rapproche de ses propres appareils.</p>
 *
 * @param detailedDays jours dont la courbe de charge est connue, au moins en partie
 * @param breakdown répartition par niveau de puissance, absente sans une journée de courbe
 * @param hourlyWatts puissance moyenne de chaque heure de la journée, vide si une heure est inconnue
 * @param weekdayWh consommation moyenne du lundi au dimanche, vide si un des sept jours est inconnu
 * @param habits fortes consommations qui reviennent presque chaque jour à la même heure
 * @param surges plus gros pics, du plus au moins consommateur
 * @param highestDay jour le plus consommateur, absent si moins de deux jours sont connus
 * @param lowestDay jour le moins consommateur
 */
@Schema(description = "Indices sur les usages")
record UsageInsights(int detailedDays, @Nullable Breakdown breakdown, List<Integer> hourlyWatts,
        List<Long> weekdayWh, List<Habit> habits, List<Surge> surges, @Nullable DayTotal highestDay,
        @Nullable DayTotal lowestDay) {

    /** Au-dessus de la consommation permanente, puissance qui signale un gros appareil. */
    static final int SURGE_WATTS = 1000;

    private static final int MAX_SURGES = 5;
    private static final int SLOT_MINUTES = 30;
    private static final int SLOTS = 24 * 60 / SLOT_MINUTES;
    /** Une habitude se juge sur plusieurs jours, et tolère une absence de temps en temps. */
    private static final int MIN_HABIT_DAYS = 5;
    private static final double HABIT_SHARE = 0.7;

    /** Parts de la consommation, en pourcentage ; leur somme vaut 100. */
    record Breakdown(int permanent, int surges, int other) {
    }

    /**
     * Plage horaire où un gros appareil tourne presque chaque jour ; elle passe minuit si la fin
     * précède le début.
     *
     * @param watts puissance moyenne au-dessus de la consommation permanente, les jours concernés
     */
    record Habit(LocalTime start, LocalTime end, int watts) {
    }

    /**
     * Forte consommation continue.
     *
     * @param wh énergie au-dessus de la consommation permanente
     */
    record Surge(OffsetDateTime start, OffsetDateTime end, long wh) {
    }

    /** Une demi-heure de la journée, tous jours confondus. */
    private record Slot(int index, long knownDays, long surgeDays, double watts) {

        boolean isHabit() {
            return knownDays >= MIN_HABIT_DAYS && surgeDays >= knownDays * HABIT_SHARE;
        }
    }

    /** @param base consommation permanente en watts, absente si la courbe est trop courte */
    static UsageInsights of(List<DayTotal> days, List<Load> loads, @Nullable Integer base) {
        var ranked = days.size() < 2 ? List.<DayTotal>of()
                : days.stream().sorted(Comparator.comparingLong(DayTotal::wh)).toList();
        return new UsageInsights((int) loads.stream().map(Load::day).distinct().count(),
                base == null ? null : breakdownOf(loads, base), hourlyOf(loads), weekdaysOf(days),
                base == null ? List.of() : habitsOf(loads, base), base == null ? List.of() : surgesOf(loads, base),
                ranked.isEmpty() ? null : ranked.getLast(), ranked.isEmpty() ? null : ranked.getFirst());
    }

    private static boolean isSurge(Load load, int base) {
        return load.watts() >= base + SURGE_WATTS;
    }

    private static @Nullable Breakdown breakdownOf(List<Load> loads, int base) {
        var total = loads.stream().mapToLong(load -> (long) load.watts() * load.minutes()).sum();
        if (total == 0) {
            return null;
        }
        var permanent = loads.stream().mapToLong(load -> (long) Math.min(load.watts(), base) * load.minutes()).sum();
        var surges = loads.stream().filter(load -> isSurge(load, base))
                .mapToLong(load -> (long) (load.watts() - base) * load.minutes()).sum();
        int permanentPercent = (int) Math.round(permanent * 100.0 / total);
        int surgePercent = (int) Math.min(Math.round(surges * 100.0 / total), 100 - permanentPercent);
        return new Breakdown(permanentPercent, surgePercent, 100 - permanentPercent - surgePercent);
    }

    private static List<Integer> hourlyOf(List<Load> loads) {
        var hours = loads.stream().collect(Collectors.groupingBy(load -> timeOf(load).getHour(),
                Collectors.averagingInt(Load::watts)));
        return hours.size() < 24 ? List.of()
                : IntStream.range(0, 24).mapToObj(hour -> (int) Math.round(hours.get(hour))).toList();
    }

    private static List<Long> weekdaysOf(List<DayTotal> days) {
        var averages = days.stream().collect(Collectors.groupingBy(day -> day.day().getDayOfWeek(),
                Collectors.averagingLong(DayTotal::wh)));
        return averages.size() < DayOfWeek.values().length ? List.of()
                : Stream.of(DayOfWeek.values()).map(day -> Math.round(averages.get(day))).toList();
    }

    private static List<Surge> surgesOf(List<Load> loads, int base) {
        var surges = new ArrayList<Surge>();
        @Nullable Instant start = null;
        Instant end = Instant.MIN;
        long wattMinutes = 0;
        for (var load : loads) {
            boolean surge = isSurge(load, base);
            if (start != null && (!surge || !load.startsAt().equals(end))) {
                surges.add(surge(start, end, wattMinutes));
                start = null;
            }
            if (surge) {
                if (start == null) {
                    start = load.startsAt();
                    wattMinutes = 0;
                }
                wattMinutes += (long) (load.watts() - base) * load.minutes();
                end = load.startsAt().plus(Duration.ofMinutes(load.minutes()));
            }
        }
        if (start != null) {
            surges.add(surge(start, end, wattMinutes));
        }
        return surges.stream().sorted(Comparator.comparingLong(Surge::wh).reversed()).limit(MAX_SURGES).toList();
    }

    private static Surge surge(Instant start, Instant end, long wattMinutes) {
        return new Surge(start.atZone(Readings.ZONE).toOffsetDateTime(), end.atZone(Readings.ZONE).toOffsetDateTime(),
                Math.round(wattMinutes / 60.0));
    }

    /** Réunit les demi-heures habituelles qui se suivent, y compris de part et d'autre de minuit. */
    private static List<Habit> habitsOf(List<Load> loads, int base) {
        var bySlot = loads.stream().collect(Collectors.groupingBy(UsageInsights::slotOf));
        var slots = IntStream.range(0, SLOTS)
                .mapToObj(index -> slot(index, bySlot.getOrDefault(index, List.of()), base)).toList();
        if (slots.stream().allMatch(Slot::isHabit)) {
            return List.of();
        }
        var habits = new ArrayList<Habit>();
        for (var slot : slots) {
            boolean starts = slot.isHabit() && !slots.get((slot.index() + SLOTS - 1) % SLOTS).isHabit();
            if (starts) {
                var run = Stream.iterate(slot, Slot::isHabit, next -> slots.get((next.index() + 1) % SLOTS)).toList();
                habits.add(new Habit(startOf(slot.index()), startOf((slot.index() + run.size()) % SLOTS),
                        (int) Math.round(run.stream().mapToDouble(Slot::watts).average().orElse(0))));
            }
        }
        return habits;
    }

    private static Slot slot(int index, List<Load> loads, int base) {
        var surges = loads.stream().filter(load -> isSurge(load, base)).toList();
        return new Slot(index, countDays(loads), countDays(surges),
                surges.stream().mapToInt(load -> load.watts() - base).average().orElse(0));
    }

    private static long countDays(List<Load> loads) {
        return loads.stream().map(Load::day).distinct().count();
    }

    private static int slotOf(Load load) {
        return timeOf(load).toSecondOfDay() / 60 / SLOT_MINUTES;
    }

    private static LocalTime startOf(int slot) {
        return LocalTime.MIDNIGHT.plusMinutes((long) slot * SLOT_MINUTES);
    }

    private static LocalTime timeOf(Load load) {
        return LocalTime.ofInstant(load.startsAt(), Readings.ZONE);
    }
}
