package com.scope.weather.internal;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Accès aux services externes de la météo (propriétés {@code scope.weather.*}).
 * Les valeurs par défaut conviennent à la production ; les tests pointent les
 * adresses vers WireMock.
 *
 * @param forecastUrl adresse de l'API de prévision Open-Meteo
 * @param reverseGeocodingUrl adresse du géocodage inverse (Nominatim, OpenStreetMap)
 * @param connectTimeout délai d'établissement de la connexion
 * @param readTimeout délai maximal de réponse
 */
@ConfigurationProperties("scope.weather")
record WeatherProperties(@Nullable URI forecastUrl, @Nullable URI reverseGeocodingUrl,
        @Nullable Duration connectTimeout, @Nullable Duration readTimeout) {

    static final URI DEFAULT_FORECAST_URL = URI.create("https://api.open-meteo.com/v1/forecast");
    static final URI DEFAULT_REVERSE_GEOCODING_URL = URI.create("https://nominatim.openstreetmap.org/reverse");

    WeatherProperties {
        forecastUrl = forecastUrl != null ? forecastUrl : DEFAULT_FORECAST_URL;
        reverseGeocodingUrl = reverseGeocodingUrl != null ? reverseGeocodingUrl : DEFAULT_REVERSE_GEOCODING_URL;
        connectTimeout = connectTimeout != null ? connectTimeout : Duration.ofSeconds(3);
        readTimeout = readTimeout != null ? readTimeout : Duration.ofSeconds(8);
    }

    URI forecastUri() {
        return Objects.requireNonNull(forecastUrl);
    }

    URI reverseGeocodingUri() {
        return Objects.requireNonNull(reverseGeocodingUrl);
    }

    /**
     * Client HTTP commun aux appels sortants de la météo : délais courts et
     * {@code User-Agent} identifiant l'application (exigé par Nominatim).
     */
    org.springframework.web.client.RestClient restClient() {
        var requestFactory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Objects.requireNonNull(connectTimeout));
        requestFactory.setReadTimeout(Objects.requireNonNull(readTimeout));
        return org.springframework.web.client.RestClient.builder()
                .requestFactory(requestFactory)
                .defaultHeader("User-Agent", "Scope/0.1 (tableau de bord personnel)")
                .build();
    }
}
