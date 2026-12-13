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
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Géocodage inverse, Nominatim simulé par WireMock (aucun appel réel). */
@DisplayName("Service de localisation")
class PlaceServiceTest {

    @RegisterExtension
    static final WireMockExtension NOMINATIM = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private PlaceService service;

    @BeforeEach
    void setUp() {
        service = new PlaceService(new WeatherProperties(null, URI.create(NOMINATIM.baseUrl() + "/reverse"),
                Duration.ofSeconds(1), Duration.ofMillis(500)));
    }

    @Nested
    @DisplayName("Ville d'une position")
    class PlaceAt {

        @Test
        @DisplayName("Renvoie la ville en français et s'identifie auprès du service")
        void shouldReturnCity() {
            // Given
            NOMINATIM.stubFor(get(urlPathEqualTo("/reverse")).willReturn(okJson("""
                    {"address": {"city": "Lyon", "county": "Métropole de Lyon", "country": "France"}}""")));

            // When
            var place = service.placeAt(45.76, 4.84);

            // Then
            assertThat(place).isEqualTo(new PlaceResponse("Lyon", "France"));
            NOMINATIM.verify(getRequestedFor(urlPathEqualTo("/reverse"))
                    .withQueryParam("lat", equalTo("45.76"))
                    .withQueryParam("zoom", equalTo("10"))
                    .withQueryParam("accept-language", equalTo("fr"))
                    .withHeader("User-Agent", matching("Scope/.*")));
        }

        @Test
        @DisplayName("Se rabat sur la commune puis le département hors des villes")
        void shouldFallBackToSmallerPlaces() {
            NOMINATIM.stubFor(get(urlPathEqualTo("/reverse")).willReturn(okJson("""
                    {"address": {"village": "Saint-Véran", "county": "Hautes-Alpes"}}""")));

            assertThat(service.placeAt(44.7, 6.87)).isEqualTo(new PlaceResponse("Saint-Véran", ""));
        }

        @Test
        @DisplayName("Signale une indisponibilité en mer ou en cas d'erreur")
        void shouldReportUnknownPlaceOrError() {
            NOMINATIM.stubFor(get(urlPathEqualTo("/reverse")).willReturn(okJson("""
                    {"error": "Unable to geocode"}""")));
            assertThatThrownBy(() -> service.placeAt(0, -30)).isInstanceOf(WeatherUnavailableException.class);

            NOMINATIM.stubFor(get(urlPathEqualTo("/reverse")).willReturn(aResponse().withStatus(503)));
            assertThatThrownBy(() -> service.placeAt(45.76, 4.84)).isInstanceOf(WeatherUnavailableException.class);
        }
    }
}
