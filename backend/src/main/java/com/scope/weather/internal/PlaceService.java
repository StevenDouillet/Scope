package com.scope.weather.internal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Objects;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Ville d'une position (géocodage inverse Nominatim / OpenStreetMap). Appel
 * direct à chaque requête, sans cache serveur (ADR 0003) : le client ne le
 * redemande que si l'appareil s'est déplacé de plus de 5 km.
 */
@Service
class PlaceService {

    /** Niveau de détail « ville » de Nominatim. */
    private static final int CITY_ZOOM = 10;

    private final RestClient restClient;
    private final WeatherProperties properties;

    PlaceService(WeatherProperties properties) {
        this.properties = properties;
        this.restClient = properties.restClient();
    }

    /**
     * Nom de la ville la plus proche, en français.
     *
     * @throws WeatherUnavailableException si le service ne répond pas correctement
     *   ou ne connaît aucun lieu à cette position
     */
    PlaceResponse placeAt(double latitude, double longitude) {
        var uri = UriComponentsBuilder.fromUri(properties.reverseGeocodingUri())
                .queryParam("format", "jsonv2")
                .queryParam("lat", latitude)
                .queryParam("lon", longitude)
                .queryParam("zoom", CITY_ZOOM)
                .queryParam("accept-language", "fr")
                .build()
                .toUri();
        try {
            var raw = Objects.requireNonNull(restClient.get().uri(uri).retrieve().body(NominatimResponse.class),
                    "Réponse vide");
            var address = Objects.requireNonNull(raw.address(), "Aucun lieu à cette position");
            var name = Stream.of(address.city(), address.town(), address.village(), address.municipality(),
                            address.county(), address.state())
                    .filter(value -> value != null && !value.isBlank())
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Lieu sans nom"));
            return new PlaceResponse(name, Objects.requireNonNullElse(address.country(), ""));
        } catch (RestClientException | NullPointerException | IllegalArgumentException e) {
            throw new WeatherUnavailableException(e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record NominatimResponse(@Nullable Address address) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Address(@Nullable String city, @Nullable String town, @Nullable String village,
            @Nullable String municipality, @Nullable String county, @Nullable String state,
            @Nullable String country) {
    }
}
