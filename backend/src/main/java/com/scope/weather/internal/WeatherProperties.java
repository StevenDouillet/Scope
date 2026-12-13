package com.scope.weather.internal;

import java.net.URI;
import java.time.Duration;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Accès à Open-Meteo (propriétés {@code scope.weather.*}). Les valeurs par
 * défaut conviennent à la production ; les tests pointent l'URL vers WireMock.
 *
 * @param forecastUrl adresse de l'API de prévision
 * @param connectTimeout délai d'établissement de la connexion
 * @param readTimeout délai maximal de réponse
 */
@ConfigurationProperties("scope.weather")
record WeatherProperties(@Nullable URI forecastUrl, @Nullable Duration connectTimeout,
        @Nullable Duration readTimeout) {

    static final URI DEFAULT_FORECAST_URL = URI.create("https://api.open-meteo.com/v1/forecast");

    WeatherProperties {
        forecastUrl = forecastUrl != null ? forecastUrl : DEFAULT_FORECAST_URL;
        connectTimeout = connectTimeout != null ? connectTimeout : Duration.ofSeconds(3);
        readTimeout = readTimeout != null ? readTimeout : Duration.ofSeconds(8);
    }

    URI forecastUri() {
        return java.util.Objects.requireNonNull(forecastUrl);
    }

    Duration connectTimeoutValue() {
        return java.util.Objects.requireNonNull(connectTimeout);
    }

    Duration readTimeoutValue() {
        return java.util.Objects.requireNonNull(readTimeout);
    }
}
