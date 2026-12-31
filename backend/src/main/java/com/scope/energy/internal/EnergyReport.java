package com.scope.energy.internal;

import com.scope.energy.internal.Readings.DayTotal;
import com.scope.energy.internal.Readings.Load;
import com.scope.energy.internal.Readings.Peak;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * Consommation d'une période.
 *
 * @param from premier jour
 * @param to dernier jour
 * @param points puissance moyenne en watts par intervalle pour un jour, sinon wattheures par jour
 *     (semaine, mois) ou par mois (année)
 * @param knownDays jours déjà mesurés dans la période
 * @param totalWh consommation des jours connus
 * @param changePercent écart de consommation moyenne par jour avec le même nombre de jours de la
 *     période précédente ; absent si celle-ci est trop mal connue
 * @param cost coût estimé, absent sans tarif
 * @param offPeakPercent part consommée en heures creuses, absente hors tarif heures creuses
 * @param baseWatts consommation permanente (veilles, réfrigérateur) : la puissance que le logement
 *     dépasse 90 % du temps
 * @param baseYearlyCost coût d'une année de consommation permanente, au prix moyen de la période
 * @param peak plus forte puissance appelée
 * @param projection estimation du mois entier, pour le seul mois en cours
 * @param insights indices sur les usages
 */
@Schema(description = "Consommation d'une période")
record EnergyReport(LocalDate from, LocalDate to, List<Point> points, int knownDays, long totalWh,
        @Nullable Integer changePercent, @Nullable Cost cost, @Nullable Integer offPeakPercent,
        @Nullable Integer baseWatts, @Nullable BigDecimal baseYearlyCost, @Nullable PeakView peak,
        @Nullable Projection projection, UsageInsights insights) {

    private static final int HOURS_PER_YEAR = 8760;
    /** En dessous, la moyenne par jour est trop fragile pour estimer un mois. */
    private static final int MIN_PROJECTION_DAYS = 3;
    private static final int DEFAULT_STEP_MINUTES = 30;
    /** Une journée de courbe, à quelques trous près : en dessous, le talon ne veut rien dire. */
    private static final int MIN_BASE_MINUTES = 20 * 60;
    /** Part des jours à connaître pour comparer deux périodes. */
    private static final double MIN_COVERAGE = 0.9;
    private static final BigDecimal WH_PER_KWH = BigDecimal.valueOf(1000);

    /**
     * @param start début : instant pour un jour, date pour une semaine ou un mois, mois pour une année
     * @param value mesure, absente si elle n'est pas encore connue
     */
    record Point(String start, @Nullable Long value) {
    }

    /** Coût en euros : consommation, et abonnement des jours connus. */
    record Cost(BigDecimal energy, BigDecimal subscription, BigDecimal total) {
    }

    /** Puissance maximale en voltampères et son moment. */
    record PeakView(OffsetDateTime at, int va) {
    }

    /** Mois entier estimé si les jours restants ressemblent aux jours connus. */
    record Projection(long wh, @Nullable BigDecimal cost) {
    }

    /**
     * Mesures nécessaires à un rapport.
     *
     * @param days consommations de la période
     * @param previousDays consommations de la période précédente
     * @param loads courbe de charge de la période
     * @param today jour en cours
     */
    record Data(List<DayTotal> days, List<DayTotal> previousDays, List<Load> loads, @Nullable Peak peak,
            LocalDate today) {
    }

    /** Minutes pondérées par la puissance, en heures creuses et au total. */
    private record Split(long offPeak, long total) {

        Split plus(Split other) {
            return new Split(offPeak + other.offPeak, total + other.total);
        }

        double share() {
            return (double) offPeak / total;
        }
    }

    static EnergyReport of(Period period, LocalDate from, Data data, @Nullable Tariff tariff) {
        var end = period.shift(from, 1);
        var total = sum(data.days());
        var hasOffPeak = tariff != null && tariff.offPeakPrice() != null;
        var splits = hasOffPeak ? splitByDay(data.loads(), tariff) : Map.<LocalDate, Split>of();
        var split = splits.values().stream().reduce(Split::plus).filter(sum -> sum.total() > 0).orElse(null);
        var peak = data.peak();
        var cost = tariff == null ? null : costOf(data.days(), tariff, splits, split);
        var base = baseOf(data.loads());
        return new EnergyReport(from, end.minusDays(1), points(period, from, end, data), data.days().size(), total,
                changeOf(period, from, data), cost,
                split == null ? null : (int) Math.round(split.share() * 100), base, yearlyCostOf(base, cost, total),
                peak == null ? null : new PeakView(peak.at().atZone(Readings.ZONE).toOffsetDateTime(), peak.va()),
                period == Period.MONTH && !data.today().isBefore(from) && data.today().isBefore(end)
                        ? projectionOf(data.days(), from.lengthOfMonth(), cost) : null,
                UsageInsights.of(data.days(), data.loads(), base));
    }

    private static @Nullable BigDecimal yearlyCostOf(@Nullable Integer base, @Nullable Cost cost, long totalWh) {
        return base == null || cost == null || totalWh == 0 ? null
                : cost.energy().multiply(BigDecimal.valueOf((long) base * HOURS_PER_YEAR))
                        .divide(BigDecimal.valueOf(totalWh), 0, RoundingMode.HALF_UP);
    }

    private static @Nullable Projection projectionOf(List<DayTotal> days, int monthDays, @Nullable Cost cost) {
        if (days.size() < MIN_PROJECTION_DAYS) {
            return null;
        }
        return new Projection(sum(days) * monthDays / days.size(), cost == null ? null
                : cost.total().multiply(BigDecimal.valueOf(monthDays))
                        .divide(BigDecimal.valueOf(days.size()), 0, RoundingMode.HALF_UP));
    }

    private static long sum(List<DayTotal> days) {
        return days.stream().mapToLong(DayTotal::wh).sum();
    }

    private static List<Point> points(Period period, LocalDate from, LocalDate end, Data data) {
        if (period == Period.DAY) {
            return loadPoints(from, end, data.loads());
        }
        if (period == Period.YEAR) {
            var months = data.days().stream().collect(Collectors.groupingBy(day -> YearMonth.from(day.day()),
                    Collectors.summingLong(DayTotal::wh)));
            return YearMonth.from(from).atDay(1).datesUntil(end, java.time.Period.ofMonths(1))
                    .map(YearMonth::from)
                    .map(month -> new Point(month.toString(), months.get(month)))
                    .toList();
        }
        var days = data.days().stream().collect(Collectors.toMap(DayTotal::day, DayTotal::wh));
        return from.datesUntil(end).map(day -> new Point(day.toString(), days.get(day))).toList();
    }

    /** Tous les intervalles du jour, y compris ceux qui manquent : 46 ou 50 aux changements d'heure. */
    private static List<Point> loadPoints(LocalDate from, LocalDate end, List<Load> loads) {
        if (loads.isEmpty()) {
            return List.of();
        }
        var step = loads.stream().mapToInt(Load::minutes).min().orElse(DEFAULT_STEP_MINUTES);
        var watts = loads.stream().collect(Collectors.toMap(Load::startsAt, load -> (long) load.watts()));
        var points = new ArrayList<Point>();
        var stop = end.atStartOfDay(Readings.ZONE);
        for (var at = from.atStartOfDay(Readings.ZONE); at.isBefore(stop); at = at.plusMinutes(step)) {
            points.add(new Point(at.toOffsetDateTime().toString(), watts.get(at.toInstant())));
        }
        return points;
    }

    /** Compare des moyennes par jour : des mois de longueurs différentes restent comparables. */
    private static @Nullable Integer changeOf(Period period, LocalDate from, Data data) {
        if (data.days().isEmpty()) {
            return null;
        }
        var elapsed = ChronoUnit.DAYS.between(from, data.days().getLast().day()) + 1;
        var previousFrom = period.shift(from, -1);
        var previousEnd = Math.min(elapsed, ChronoUnit.DAYS.between(previousFrom, from));
        var previous = data.previousDays().stream()
                .filter(day -> day.day().isBefore(previousFrom.plusDays(previousEnd)))
                .toList();
        var before = sum(previous);
        if (before == 0 || previous.size() < previousEnd * MIN_COVERAGE
                || data.days().size() < elapsed * MIN_COVERAGE) {
            return null;
        }
        var average = (double) sum(data.days()) / data.days().size();
        return (int) Math.round((average / ((double) before / previous.size()) - 1) * 100);
    }

    private static Map<LocalDate, Split> splitByDay(List<Load> loads, Tariff tariff) {
        var offPeak = tariff.offPeakMinutes();
        var splits = new HashMap<LocalDate, Split>();
        for (var load : loads) {
            var start = load.startsAt().atZone(Readings.ZONE).toLocalTime();
            int first = start.getHour() * 60 + start.getMinute();
            int cheap = 0;
            for (int minute = first; minute < first + load.minutes(); minute++) {
                cheap += offPeak[minute % offPeak.length] ? 1 : 0;
            }
            splits.merge(load.day(), new Split((long) cheap * load.watts(), (long) load.minutes() * load.watts()),
                    Split::plus);
        }
        return splits;
    }

    /**
     * Coût des jours connus. En heures creuses, la répartition vient de la courbe de charge ; un jour
     * sans courbe prend la répartition moyenne de la période.
     */
    private static @Nullable Cost costOf(List<DayTotal> days, Tariff tariff, Map<LocalDate, Split> splits,
            @Nullable Split average) {
        if (days.isEmpty()) {
            return null;
        }
        var offPeakPrice = tariff.offPeakPrice();
        var energy = BigDecimal.ZERO;
        if (offPeakPrice == null) {
            energy = tariff.price().multiply(BigDecimal.valueOf(sum(days)));
        } else {
            if (average == null) {
                return null;
            }
            for (var day : days) {
                var split = splits.get(day.day());
                var share = BigDecimal.valueOf((split == null || split.total() == 0 ? average : split).share());
                var price = tariff.price().add(offPeakPrice.subtract(tariff.price()).multiply(share));
                energy = energy.add(price.multiply(BigDecimal.valueOf(day.wh())));
            }
        }
        var subscription = tariff.monthlyFee().multiply(BigDecimal.valueOf(12L * days.size()))
                .divide(BigDecimal.valueOf(days.getFirst().day().lengthOfYear()), 2, RoundingMode.HALF_UP);
        var rounded = energy.divide(WH_PER_KWH, 2, RoundingMode.HALF_UP);
        return new Cost(rounded, subscription, rounded.add(subscription));
    }

    private static @Nullable Integer baseOf(List<Load> loads) {
        if (loads.stream().mapToInt(Load::minutes).sum() < MIN_BASE_MINUTES) {
            return null;
        }
        var sorted = loads.stream().sorted(Comparator.comparingInt(Load::watts)).toList();
        return sorted.get(sorted.size() / 10).watts();
    }
}
