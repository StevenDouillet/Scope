package com.scope.energy.internal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.scope.energy.internal.Readings.DayTotal;
import com.scope.energy.internal.Readings.Load;
import com.scope.energy.internal.Readings.Peak;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Lecture des mesures d'Enedis par la passerelle Conso API.
 *
 * <p>Le service est bénévole et bloque les adresses trop insistantes : c'est à l'appelant
 * d'espacer les lectures ({@link EnergyService}).</p>
 */
@Component
@EnableConfigurationProperties(EnergyProperties.class)
class ConsoApiClient {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Duration DEFAULT_STEP = Duration.ofMinutes(30);

    private final RestClient http;
    private final EnergyProperties properties;

    ConsoApiClient(EnergyProperties properties) {
        this.properties = properties;
        var requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(properties.timeout());
        this.http = RestClient.builder()
                .requestFactory(requests)
                .defaultHeader(HttpHeaders.USER_AGENT, "Scope-Energy/1.0")
                .build();
    }

    /**
     * Consommation de chaque jour, calculée par Enedis d'après les index du compteur.
     *
     * @param from premier jour
     * @param to lendemain du dernier jour
     * @throws EnergyException si Enedis ou Conso API refuse, ou ne répond pas
     */
    List<DayTotal> days(String token, String pointId, LocalDate from, LocalDate to) {
        return read("consommation_quotidienne", token, pointId, from, to, points -> points
                .map(point -> new DayTotal(LocalDate.parse(point.d().substring(0, 10)), point.value()))
                .toList());
    }

    /** Puissance maximale de chaque jour ; mêmes paramètres et erreurs que {@link #days}. */
    List<Peak> peaks(String token, String pointId, LocalDate from, LocalDate to) {
        return read("puissance_conso_max_quotidienne", token, pointId, from, to, points -> points
                .map(point -> new Peak(LocalDateTime.parse(point.d(), TIMESTAMP).atZone(Readings.ZONE).toInstant(),
                        point.value()))
                .toList());
    }

    /** Courbe de charge, sept jours au plus par lecture ; mêmes paramètres et erreurs que {@link #days}. */
    List<Load> loads(String token, String pointId, LocalDate from, LocalDate to) {
        return read("courbe_de_charge_consommation", token, pointId, from, to, ConsoApiClient::toLoads);
    }

    /**
     * Enedis date chaque point par la <b>fin</b> de son intervalle, en heure locale. La nuit du
     * passage à l'heure d'hiver, la même heure revient deux fois : la seconde est la plus tardive.
     */
    private static List<Load> toLoads(Stream<Point> points) {
        var loads = new ArrayList<Load>();
        @Nullable Instant previousEnd = null;
        for (var point : points.toList()) {
            var end = endOf(LocalDateTime.parse(point.d(), TIMESTAMP).atZone(Readings.ZONE), previousEnd);
            var step = point.p() == null ? DEFAULT_STEP : Duration.parse(point.p());
            loads.add(new Load(end.minus(step), Math.toIntExact(step.toMinutes()), point.value()));
            previousEnd = end;
        }
        return loads;
    }

    private static Instant endOf(ZonedDateTime local, @Nullable Instant previousEnd) {
        var earlier = local.withEarlierOffsetAtOverlap().toInstant();
        return previousEnd == null || earlier.isAfter(previousEnd) ? earlier
                : local.withLaterOffsetAtOverlap().toInstant();
    }

    private <T> List<T> read(String type, String token, String pointId, LocalDate from, LocalDate to,
            Function<Stream<Point>, List<T>> convert) {
        var uri = UriComponentsBuilder.fromUri(properties.apiUri())
                .pathSegment(type)
                .queryParam("pointId", pointId)
                .queryParam("dateDebut", from)
                .queryParam("dateFin", to)
                .build().toUri();
        try {
            var measures = http.get().uri(uri)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve().body(Measures.class);
            if (measures == null || measures.grandeur() == null) {
                return List.of();
            }
            return convert.apply(measures.grandeur().stream()
                    .flatMap(quantity -> quantity.points() == null ? Stream.empty() : quantity.points().stream())
                    .filter(point -> point.v() != null && !point.v().isBlank()));
        } catch (RestClientResponseException e) {
            throw new EnergyException(failureOf(e));
        } catch (RestClientException | DateTimeException | IllegalArgumentException | ArithmeticException e) {
            throw new EnergyException(EnergyFailure.UNREACHABLE);
        }
    }

    /** Un refus en HTML vient du pare-feu de Conso API, un refus en JSON d'Enedis. */
    private static EnergyFailure failureOf(RestClientResponseException e) {
        var body = e.getResponseBodyAsString();
        int status = e.getStatusCode().value();
        if (body.contains("ADAM-DC-0007")) {
            return EnergyFailure.NOT_HOLDER;
        }
        return switch (status) {
            case 401 -> EnergyFailure.INVALID_TOKEN;
            case 403 -> body.stripLeading().startsWith("{") ? EnergyFailure.NO_CONSENT : EnergyFailure.BLOCKED;
            case 400, 404 -> EnergyFailure.NO_DATA;
            default -> EnergyFailure.UNREACHABLE;
        };
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Measures(@Nullable List<Quantity> grandeur) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Quantity(@Nullable List<Point> points) {
    }

    /** Mesure brute : valeur, date et durée ISO 8601 de l'intervalle. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Point(@Nullable String v, String d, @Nullable String p) {

        int value() {
            int value = Integer.parseInt(String.valueOf(v));
            if (value < 0) {
                throw new IllegalArgumentException("Mesure négative");
            }
            return value;
        }
    }
}
