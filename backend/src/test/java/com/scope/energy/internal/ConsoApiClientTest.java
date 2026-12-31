package com.scope.energy.internal;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.scope.energy.internal.Readings.DayTotal;
import com.scope.energy.internal.Readings.Load;
import com.scope.energy.internal.Readings.Peak;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

@DisplayName("Lecture des mesures d'Enedis")
class ConsoApiClientTest {

    private static final String POINT = "11111111111111";
    private static final LocalDate FROM = LocalDate.parse("2026-04-01");
    private static final LocalDate TO = LocalDate.parse("2026-04-03");
    private static final String DAYS_PATH = "/api/consommation_quotidienne";
    private static final String LOADS_PATH = "/api/courbe_de_charge_consommation";

    @RegisterExtension
    static final WireMockExtension SERVER = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort()).build();

    private final ConsoApiClient client = new ConsoApiClient(
            new EnergyProperties(URI.create(SERVER.baseUrl() + "/api"), Duration.ofSeconds(2)));

    /** Enveloppe réelle d'une réponse d'Enedis. */
    private static String measures(String points) {
        return """
                {"idPrm":"11111111111111","etapeMetier":"BRUT","pas":"P1D","grandeur":[{"grandeurMetier":"CONS",
                "unite":"Wh","points":[%s],"calendrier":[]}],"contexte":[]}""".formatted(points);
    }

    private static String load(String end, int watts) {
        return "{\"v\":\"%d\",\"d\":\"%s\",\"p\":\"PT30M\",\"n\":\"B\",\"iv\":\"0\"}".formatted(watts, end);
    }

    @Nested
    @DisplayName("Mesures")
    class Measures {

        @Test
        @DisplayName("Lit la consommation des jours mesurés, avec le jeton en en-tête")
        void shouldReadDays() {
            SERVER.stubFor(get(urlPathEqualTo(DAYS_PATH)).willReturn(okJson(measures("""
                    {"v":"9271","d":"2026-04-01"},{"v":null,"d":"2026-04-02"}"""))));

            assertThat(client.days("jeton", POINT, FROM, TO)).containsExactly(new DayTotal(FROM, 9271));
            SERVER.verify(getRequestedFor(urlPathEqualTo(DAYS_PATH))
                    .withQueryParam("pointId", equalTo(POINT))
                    .withQueryParam("dateDebut", equalTo("2026-04-01"))
                    .withQueryParam("dateFin", equalTo("2026-04-03"))
                    .withHeader("Authorization", equalTo("Bearer jeton")));
        }

        @Test
        @DisplayName("Date chaque puissance par le début de son intervalle, minuit compris")
        void shouldReadLoads() {
            SERVER.stubFor(get(urlPathEqualTo(LOADS_PATH)).willReturn(okJson(measures(
                    load("2026-04-01 00:30:00", 110) + "," + load("2026-04-02 00:00:00", 100)))));

            assertThat(client.loads("jeton", POINT, FROM, TO)).containsExactly(
                    new Load(Instant.parse("2026-03-31T22:00:00Z"), 30, 110),
                    new Load(Instant.parse("2026-04-01T21:30:00Z"), 30, 100));
        }

        @Test
        @DisplayName("Distingue les deux passages de la même heure au retour à l'heure d'hiver")
        void shouldHandleRepeatedHour() {
            SERVER.stubFor(get(urlPathEqualTo(LOADS_PATH)).willReturn(okJson(measures(String.join(",",
                    load("2026-10-25 02:00:00", 1), load("2026-10-25 02:30:00", 2), load("2026-10-25 02:00:00", 3),
                    load("2026-10-25 02:30:00", 4), load("2026-10-25 03:00:00", 5))))));

            assertThat(client.loads("jeton", POINT, FROM, TO)).extracting(Load::startsAt).containsExactly(
                    Instant.parse("2026-10-24T23:30:00Z"), Instant.parse("2026-10-25T00:00:00Z"),
                    Instant.parse("2026-10-25T00:30:00Z"), Instant.parse("2026-10-25T01:00:00Z"),
                    Instant.parse("2026-10-25T01:30:00Z"));
        }

        @Test
        @DisplayName("Lit la puissance maximale et son heure")
        void shouldReadPeaks() {
            SERVER.stubFor(get(urlPathEqualTo("/api/puissance_conso_max_quotidienne")).willReturn(okJson(measures("""
                    {"v":"3533","d":"2026-04-01 04:18:59"}"""))));

            assertThat(client.peaks("jeton", POINT, FROM, TO))
                    .containsExactly(new Peak(Instant.parse("2026-04-01T02:18:59Z"), 3533));
        }
    }

    @Nested
    @DisplayName("Refus")
    class Failures {

        private EnergyFailure failure() {
            return catchThrowableOfType(EnergyException.class, () -> client.days("jeton", POINT, FROM, TO)).failure();
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', textBlock = """
                401 | {"status":401}                       | INVALID_TOKEN
                403 | {"status":403}                       | NO_CONSENT
                403 | <html>Sorry, you have been blocked   | BLOCKED
                400 | {"error":{"error":"ADAM-DC-0007"}}   | NOT_HOLDER
                404 | {"error":{"error":"no_data_found"}}  | NO_DATA
                429 | {"status":429}                       | UNREACHABLE
                500 | {"status":500}                       | UNREACHABLE
                """)
        @DisplayName("Chaque refus a sa raison")
        void shouldExplainRefusal(int status, String body, EnergyFailure expected) {
            SERVER.stubFor(get(urlPathEqualTo(DAYS_PATH)).willReturn(aResponse().withStatus(status).withBody(body)));

            assertThat(failure()).isEqualTo(expected);
        }

        @Test
        @DisplayName("Une réponse trop lente ou incompréhensible n'est pas prise pour une mesure")
        void shouldRejectUnusableAnswer() {
            SERVER.stubFor(get(urlPathEqualTo(DAYS_PATH)).willReturn(okJson(measures("""
                    {"v":"beaucoup","d":"2026-04-01"}"""))));
            assertThat(failure()).isEqualTo(EnergyFailure.UNREACHABLE);

            SERVER.stubFor(get(urlPathEqualTo(DAYS_PATH)).willReturn(okJson("{}").withFixedDelay(3000)));
            assertThat(failure()).isEqualTo(EnergyFailure.UNREACHABLE);
        }
    }
}
