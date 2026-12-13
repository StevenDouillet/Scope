package com.scope.weather.internal;

import com.scope.weather.internal.ForecastResponse.Current;
import com.scope.weather.internal.ForecastResponse.Day;
import com.scope.weather.internal.ForecastResponse.Hour;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Prévisions Open-Meteo pour une position. Appel direct à chaque requête :
 * aucun cache serveur (ADR 0003), délais d'attente courts.
 */
@Service
@EnableConfigurationProperties(WeatherProperties.class)
class WeatherService {

    private static final String CURRENT_FIELDS =
            "temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day";
    private static final String HOURLY_FIELDS = "temperature_2m,precipitation_probability";
    private static final String DAILY_FIELDS = "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,"
            + "precipitation_probability_max,uv_index_max";

    private final RestClient restClient;
    private final WeatherProperties properties;

    WeatherService(WeatherProperties properties) {
        this.properties = properties;
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.connectTimeoutValue());
        requestFactory.setReadTimeout(properties.readTimeoutValue());
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    /**
     * Prévision sur 7 jours, avec le détail heure par heure.
     *
     * @param latitude latitude en degrés
     * @param longitude longitude en degrés
     * @return prévision au format du client
     * @throws WeatherUnavailableException si Open-Meteo ne répond pas correctement
     */
    ForecastResponse forecast(double latitude, double longitude) {
        var uri = UriComponentsBuilder.fromUri(properties.forecastUri())
                .queryParam("latitude", latitude)
                .queryParam("longitude", longitude)
                .queryParam("current", CURRENT_FIELDS)
                .queryParam("hourly", HOURLY_FIELDS)
                .queryParam("daily", DAILY_FIELDS)
                .queryParam("timezone", "auto")
                .queryParam("forecast_days", 7)
                .build()
                .toUri();
        try {
            var raw = restClient.get().uri(uri).retrieve().body(OpenMeteoResponse.class);
            return toForecast(Objects.requireNonNull(raw, "Réponse vide"));
        } catch (RestClientException | NullPointerException | IllegalArgumentException e) {
            throw new WeatherUnavailableException(e);
        }
    }

    /** Conversion fidèle à {@code toForecast} de l'application existante (valeurs manquantes → 0). */
    static ForecastResponse toForecast(OpenMeteoResponse raw) {
        var c = raw.current();
        var current = new Current(c.time(), c.temperature(), c.apparentTemperature(), c.humidity(), c.windSpeed(),
                c.weatherCode(), c.isDay() == 1);
        var h = raw.hourly();
        List<Hour> hourly = IntStream.range(0, h.time().size())
                .mapToObj(i -> new Hour(h.time().get(i), number(at(h.temperature(), i)),
                        integer(at(h.precipitationProbability(), i))))
                .toList();
        var d = raw.daily();
        List<Day> daily = IntStream.range(0, d.time().size())
                .mapToObj(i -> new Day(d.time().get(i), integer(at(d.weatherCode(), i)), number(at(d.min(), i)),
                        number(at(d.max(), i)), integer(at(d.precipitationProbability(), i)),
                        Objects.requireNonNullElse(at(d.sunrise(), i), ""),
                        Objects.requireNonNullElse(at(d.sunset(), i), ""), at(d.uvIndexMax(), i)))
                .toList();
        return new ForecastResponse(current, hourly, daily);
    }

    private static <T> @Nullable T at(@Nullable List<@Nullable T> values, int index) {
        return values != null && index < values.size() ? values.get(index) : null;
    }

    private static double number(@Nullable Double value) {
        return value != null ? value : 0;
    }

    private static int integer(@Nullable Integer value) {
        return value != null ? value : 0;
    }
}
