package com.scope.weather.internal;

import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import com.scope.weather.internal.ForecastResponse.Current;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest(WeatherController.class)
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class})
@DisplayName("API météo")
class WeatherControllerTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private WeatherService weatherService;

    @MockitoBean
    private PlaceService placeService;

    private static RequestPostProcessor user() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject("00000000-0000-0000-0000-000000000001"));
    }

    @Nested
    @DisplayName("GET /api/v1/weather")
    class GetForecast {

        @Test
        @DisplayName("Renvoie la prévision de la position demandée")
        void shouldReturnForecast() {
            given(weatherService.forecast(48.85, 2.35)).willReturn(new ForecastResponse(
                    new Current("2026-12-14T10:15", 7.4, 4.9, 81, 14.2, 3, true), List.of(), List.of()));

            var result = mvc.get().uri("/api/v1/weather?lat=48.85&lon=2.35").with(user()).exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$.current.temperature").isEqualTo(7.4);
        }

        @Test
        @DisplayName("Refuse une latitude hors limites")
        void shouldRejectInvalidLatitude() {
            var result = mvc.get().uri("/api/v1/weather?lat=95&lon=2.35").with(user()).exchange();

            assertThat(result).hasStatus(400);
            verifyNoInteractions(weatherService);
        }

        @Test
        @DisplayName("Répond 502 si Open-Meteo est indisponible")
        void shouldReturnBadGateway() {
            given(weatherService.forecast(48.85, 2.35))
                    .willThrow(new WeatherUnavailableException(new RuntimeException("down")));

            var result = mvc.get().uri("/api/v1/weather?lat=48.85&lon=2.35").with(user()).exchange();

            assertThat(result).hasStatus(502);
            assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Météo indisponible");
        }

        @Test
        @DisplayName("Répond 401 sans jeton")
        void shouldRequireToken() {
            assertThat(mvc.get().uri("/api/v1/weather?lat=48.85&lon=2.35").exchange()).hasStatus(401);
        }
    }

    @Nested
    @DisplayName("GET /api/v1/weather/place")
    class GetPlace {

        @Test
        @DisplayName("Renvoie la ville de la position demandée")
        void shouldReturnPlace() {
            given(placeService.placeAt(45.76, 4.84)).willReturn(new PlaceResponse("Lyon", "France"));

            var result = mvc.get().uri("/api/v1/weather/place?lat=45.76&lon=4.84").with(user()).exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("Lyon");
        }

        @Test
        @DisplayName("Répond 502 si le géocodage est indisponible")
        void shouldReturnBadGateway() {
            given(placeService.placeAt(45.76, 4.84))
                    .willThrow(new WeatherUnavailableException(new RuntimeException("down")));

            var result = mvc.get().uri("/api/v1/weather/place?lat=45.76&lon=4.84").with(user()).exchange();

            assertThat(result).hasStatus(502);
        }
    }
}
