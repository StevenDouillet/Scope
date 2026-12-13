package com.scope.weather.internal;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Appels à Open-Meteo, simulé par WireMock (aucun appel réel). */
@DisplayName("Service météo")
class WeatherServiceTest {

    @RegisterExtension
    static final WireMockExtension OPEN_METEO = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private static final String BODY = """
            {
              "current": {"time": "2026-12-14T10:15", "temperature_2m": 7.4, "apparent_temperature": 4.9,
                          "relative_humidity_2m": 81, "weather_code": 3, "wind_speed_10m": 14.2, "is_day": 1},
              "hourly": {"time": ["2026-12-14T10:00", "2026-12-14T11:00"],
                         "temperature_2m": [7.1, null], "precipitation_probability": [20, 65]},
              "daily": {"time": ["2026-12-14"], "weather_code": [61], "temperature_2m_max": [9.0],
                        "temperature_2m_min": [3.5], "sunrise": ["2026-12-14T08:31"], "sunset": ["2026-12-14T16:56"],
                        "precipitation_probability_max": [null], "uv_index_max": [null]},
              "generationtime_ms": 0.3
            }""";

    private WeatherService service;

    @BeforeEach
    void setUp() {
        service = new WeatherService(new WeatherProperties(
                URI.create(OPEN_METEO.baseUrl() + "/v1/forecast"), null, Duration.ofSeconds(1), Duration.ofMillis(500)));
    }

    @Nested
    @DisplayName("Prévision")
    class Forecast {

        @Test
        @DisplayName("Demande les champs utiles et convertit la réponse au modèle du client")
        void shouldConvertResponse() {
            // Given
            OPEN_METEO.stubFor(get(urlPathEqualTo("/v1/forecast")).willReturn(okJson(BODY)));

            // When
            var forecast = service.forecast(48.85, 2.35);

            // Then
            assertThat(forecast.current().temperature()).isEqualTo(7.4);
            assertThat(forecast.current().isDay()).isTrue();
            assertThat(forecast.hourly()).hasSize(2);
            assertThat(forecast.hourly().get(1).temperature()).isZero();
            assertThat(forecast.hourly().get(1).precipitationProbability()).isEqualTo(65);
            assertThat(forecast.daily().getFirst().code()).isEqualTo(61);
            assertThat(forecast.daily().getFirst().precipitationProbability()).isZero();
            assertThat(forecast.daily().getFirst().uvIndexMax()).isNull();
            OPEN_METEO.verify(getRequestedFor(urlPathEqualTo("/v1/forecast"))
                    .withQueryParam("latitude", com.github.tomakehurst.wiremock.client.WireMock.equalTo("48.85"))
                    .withQueryParam("timezone", com.github.tomakehurst.wiremock.client.WireMock.equalTo("auto"))
                    .withQueryParam("forecast_days", com.github.tomakehurst.wiremock.client.WireMock.equalTo("7")));
        }

        @Test
        @DisplayName("Signale une indisponibilité en cas d'erreur d'Open-Meteo")
        void shouldReportServerError() {
            OPEN_METEO.stubFor(get(urlPathEqualTo("/v1/forecast")).willReturn(aResponse().withStatus(503)));

            assertThatThrownBy(() -> service.forecast(48.85, 2.35)).isInstanceOf(WeatherUnavailableException.class);
        }

        @Test
        @DisplayName("Abandonne au-delà du délai d'attente")
        void shouldTimeOut() {
            OPEN_METEO.stubFor(get(urlPathEqualTo("/v1/forecast")).willReturn(okJson(BODY).withFixedDelay(1500)));

            assertThatThrownBy(() -> service.forecast(48.85, 2.35)).isInstanceOf(WeatherUnavailableException.class);
        }
    }
}
