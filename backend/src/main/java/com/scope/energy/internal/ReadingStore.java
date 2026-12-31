package com.scope.energy.internal;

import com.scope.energy.internal.Readings.DayTotal;
import com.scope.energy.internal.Readings.Load;
import com.scope.energy.internal.Readings.Peak;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Mesures d'un compteur en base. Écrites par lots et remplacées si elles existent déjà, ce que
 * JPA ne ferait qu'en relisant chaque ligne : le module passe ici par JDBC.
 */
@Repository
class ReadingStore {

    private final JdbcTemplate jdbc;

    ReadingStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void saveDays(UUID meterId, Collection<DayTotal> days) {
        jdbc.batchUpdate("""
                INSERT INTO energy_days (meter_id, day, wh) VALUES (?, ?, ?)
                ON CONFLICT (meter_id, day) DO UPDATE SET wh = excluded.wh""",
                days.stream().map(day -> new Object[] {meterId, day.day(), day.wh()}).toList());
    }

    void savePeaks(UUID meterId, Collection<Peak> peaks) {
        jdbc.batchUpdate("""
                INSERT INTO energy_days (meter_id, day, peak_va, peak_at) VALUES (?, ?, ?, ?)
                ON CONFLICT (meter_id, day) DO UPDATE SET peak_va = excluded.peak_va, peak_at = excluded.peak_at""",
                peaks.stream()
                        .map(peak -> new Object[] {meterId, peak.day(), peak.va(), Timestamp.from(peak.at())})
                        .toList());
    }

    void saveLoads(UUID meterId, Collection<Load> loads) {
        jdbc.batchUpdate("""
                INSERT INTO energy_loads (meter_id, starts_at, minutes, watts) VALUES (?, ?, ?, ?)
                ON CONFLICT (meter_id, starts_at) DO UPDATE SET minutes = excluded.minutes, watts = excluded.watts""",
                loads.stream()
                        .map(load -> new Object[] {meterId, Timestamp.from(load.startsAt()), load.minutes(),
                            load.watts()})
                        .toList());
    }

    /** Consommations connues, triées ; {@code to} est exclu. */
    List<DayTotal> days(UUID meterId, LocalDate from, LocalDate to) {
        return jdbc.query("""
                SELECT day, wh FROM energy_days
                WHERE meter_id = ? AND day >= ? AND day < ? AND wh IS NOT NULL ORDER BY day""",
                (row, index) -> new DayTotal(row.getObject("day", LocalDate.class), row.getLong("wh")),
                meterId, from, to);
    }

    /** Plus forte puissance atteinte ; {@code to} est exclu. */
    @Nullable Peak highestPeak(UUID meterId, LocalDate from, LocalDate to) {
        return jdbc.query("""
                SELECT peak_at, peak_va FROM energy_days
                WHERE meter_id = ? AND day >= ? AND day < ? AND peak_va IS NOT NULL
                ORDER BY peak_va DESC, day LIMIT 1""",
                (row, index) -> new Peak(row.getTimestamp("peak_at").toInstant(), row.getInt("peak_va")),
                meterId, from, to).stream().findFirst().orElse(null);
    }

    /** Courbe de charge connue, triée ; {@code to} est exclu. */
    List<Load> loads(UUID meterId, LocalDate from, LocalDate to) {
        return jdbc.query("""
                SELECT starts_at, minutes, watts FROM energy_loads
                WHERE meter_id = ? AND starts_at >= ? AND starts_at < ? ORDER BY starts_at""",
                (row, index) -> new Load(row.getTimestamp("starts_at").toInstant(), row.getInt("minutes"),
                        row.getInt("watts")),
                meterId, Timestamp.from(startOf(from)), Timestamp.from(startOf(to)));
    }

    @Nullable LocalDate firstDay(UUID meterId) {
        return jdbc.queryForObject("SELECT min(day) FROM energy_days WHERE meter_id = ? AND wh IS NOT NULL",
                LocalDate.class, meterId);
    }

    @Nullable LocalDate lastDay(UUID meterId) {
        return jdbc.queryForObject("SELECT max(day) FROM energy_days WHERE meter_id = ? AND wh IS NOT NULL",
                LocalDate.class, meterId);
    }

    /** Dernier jour dont la courbe de charge est connue. */
    @Nullable LocalDate lastLoadDay(UUID meterId) {
        var last = jdbc.queryForObject("SELECT max(starts_at) FROM energy_loads WHERE meter_id = ?",
                Timestamp.class, meterId);
        return last == null ? null : LocalDate.ofInstant(last.toInstant(), Readings.ZONE);
    }

    private static Instant startOf(LocalDate day) {
        return day.atStartOfDay(Readings.ZONE).toInstant();
    }
}
