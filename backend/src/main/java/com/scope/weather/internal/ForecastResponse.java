package com.scope.weather.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Prévision renvoyée au client, au format du modèle de l'application existante.
 * Les heures sont locales au lieu demandé ({@code timezone=auto}).
 */
@Schema(description = "Prévision météo : maintenant, heure par heure, jour par jour")
record ForecastResponse(Current current, List<Hour> hourly, List<Day> daily) {

    @Schema(description = "Conditions actuelles")
    record Current(
            @Schema(description = "Heure locale ISO sans fuseau, ex. 2026-12-14T10:15") String time,
            double temperature,
            double apparentTemperature,
            @Schema(description = "Humidité relative en %") double humidity,
            @Schema(description = "Vent en km/h") double windSpeed,
            @Schema(description = "Code météo WMO") int code,
            boolean isDay) {
    }

    @Schema(description = "Point horaire")
    record Hour(String time, double temperature, @Schema(description = "Risque de pluie en %") int precipitationProbability) {
    }

    @Schema(description = "Prévision d'un jour")
    record Day(
            @Schema(description = "Date AAAA-MM-JJ") String date,
            int code,
            double min,
            double max,
            int precipitationProbability,
            String sunrise,
            String sunset,
            @Nullable Double uvIndexMax) {
    }
}
