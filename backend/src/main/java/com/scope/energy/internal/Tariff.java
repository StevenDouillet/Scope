package com.scope.energy.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Tarif de l'électricité, TTC. Avec un prix creux, {@code price} est celui des heures pleines.
 *
 * @param price prix du kWh
 * @param offPeakPrice prix du kWh en heures creuses, absent en option Base
 * @param offPeakRanges plages creuses, vides en option Base
 * @param monthlyFee abonnement mensuel
 */
@Schema(description = "Tarif de l'électricité, TTC")
record Tariff(
        @NotNull @DecimalMin("0") @DecimalMax("10") BigDecimal price,
        @Nullable @DecimalMin("0") @DecimalMax("10") BigDecimal offPeakPrice,
        @NotNull @Size(max = 3) List<@NotNull @Valid Range> offPeakRanges,
        @NotNull @DecimalMin("0") @DecimalMax("1000") BigDecimal monthlyFee) {

    private static final int DAY_MINUTES = 24 * 60;

    /** Plage horaire ; elle passe minuit si la fin précède le début. */
    record Range(@NotNull LocalTime start, @NotNull LocalTime end) {
    }

    /** Vrai si les plages et le prix creux vont ensemble, sans plage vide. */
    boolean isConsistent() {
        return (offPeakPrice == null) == offPeakRanges.isEmpty()
                && offPeakRanges.stream().noneMatch(range -> range.start().equals(range.end()));
    }

    /** Pour chaque minute de la journée, vrai si elle est en heures creuses. */
    boolean[] offPeakMinutes() {
        var minutes = new boolean[DAY_MINUTES];
        for (var range : offPeakRanges) {
            int end = minuteOf(range.end());
            for (int minute = minuteOf(range.start()); minute != end; minute = (minute + 1) % DAY_MINUTES) {
                minutes[minute] = true;
            }
        }
        return minutes;
    }

    private static int minuteOf(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }
}
