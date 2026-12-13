package com.scope.weather.internal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Réponse brute d'Open-Meteo, limitée aux champs demandés. */
@JsonIgnoreProperties(ignoreUnknown = true)
record OpenMeteoResponse(Current current, Hourly hourly, Daily daily) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Current(
            String time,
            @JsonProperty("temperature_2m") double temperature,
            @JsonProperty("apparent_temperature") double apparentTemperature,
            @JsonProperty("relative_humidity_2m") double humidity,
            @JsonProperty("weather_code") int weatherCode,
            @JsonProperty("wind_speed_10m") double windSpeed,
            @JsonProperty("is_day") int isDay) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Hourly(
            List<String> time,
            @JsonProperty("temperature_2m") List<@Nullable Double> temperature,
            @JsonProperty("precipitation_probability") List<@Nullable Integer> precipitationProbability) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Daily(
            List<String> time,
            @JsonProperty("weather_code") List<@Nullable Integer> weatherCode,
            @JsonProperty("temperature_2m_max") List<@Nullable Double> max,
            @JsonProperty("temperature_2m_min") List<@Nullable Double> min,
            List<@Nullable String> sunrise,
            List<@Nullable String> sunset,
            @JsonProperty("precipitation_probability_max") List<@Nullable Integer> precipitationProbability,
            @JsonProperty("uv_index_max") List<@Nullable Double> uvIndexMax) {
    }
}
