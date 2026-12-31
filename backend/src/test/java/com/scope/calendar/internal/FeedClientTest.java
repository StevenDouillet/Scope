package com.scope.calendar.internal;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.temporaryRedirect;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

@DisplayName("Téléchargement d'un calendrier")
class FeedClientTest {

    private static final String CALENDAR = "BEGIN:VCALENDAR\r\nVERSION:2.0\r\nEND:VCALENDAR";

    @RegisterExtension
    static final WireMockExtension SERVER = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort()).build();

    private final List<URI> checked = new ArrayList<>();
    /** Accepte le faux serveur local et note les adresses contrôlées. */
    private final FeedClient client = new FeedClient(new FeedAddressPolicy() {
        @Override
        void check(URI uri) {
            if (uri.getPath().startsWith("/internal")) {
                throw new FeedException(FeedFailure.INVALID_LINK);
            }
            checked.add(uri);
        }
    });

    private static URI uri(String path) {
        return URI.create(SERVER.baseUrl() + path);
    }

    private FeedFailure failureOf(String path) {
        return catchThrowableOfType(FeedException.class, () -> client.fetch(uri(path))).failure();
    }

    @Nested
    @DisplayName("Lecture")
    class Fetch {

        @Test
        @DisplayName("Suit une redirection après l'avoir contrôlée")
        void shouldFollowCheckedRedirect() {
            SERVER.stubFor(get("/old").willReturn(temporaryRedirect("/new")));
            SERVER.stubFor(get("/new").willReturn(ok(CALENDAR + "\r\n")));

            assertThat(client.fetch(uri("/old"))).isEqualTo(CALENDAR);
            assertThat(checked).containsExactly(uri("/old"), uri("/new"));
        }

        @Test
        @DisplayName("Refuse une redirection vers une adresse interdite, ou sans fin")
        void shouldRejectBadRedirects() {
            SERVER.stubFor(get("/trap").willReturn(temporaryRedirect("/internal/secret")));
            SERVER.stubFor(get("/loop").willReturn(temporaryRedirect("/loop")));

            assertThat(failureOf("/trap")).isEqualTo(FeedFailure.INVALID_LINK);
            assertThat(failureOf("/loop")).isEqualTo(FeedFailure.UNREACHABLE);
        }

        @Test
        @DisplayName("Explique pourquoi un lien ne marche pas")
        void shouldExplainFailure() {
            SERVER.stubFor(get("/revoked").willReturn(aResponse().withStatus(404)));
            SERVER.stubFor(get("/down").willReturn(aResponse().withStatus(503)));
            SERVER.stubFor(get("/page").willReturn(ok("<!DOCTYPE html><html></html>")));
            SERVER.stubFor(get("/huge").willReturn(aResponse().withBody(new byte[FeedClient.MAX_BYTES + 1])));

            assertThat(failureOf("/revoked")).isEqualTo(FeedFailure.REFUSED);
            assertThat(failureOf("/down")).isEqualTo(FeedFailure.UNREACHABLE);
            assertThat(failureOf("/page")).isEqualTo(FeedFailure.NOT_A_CALENDAR);
            assertThat(failureOf("/huge")).isEqualTo(FeedFailure.TOO_LARGE);
        }
    }

    @Nested
    @DisplayName("Adresses autorisées")
    class Addresses {

        private final FeedAddressPolicy policy = new FeedAddressPolicy();

        @ParameterizedTest
        @ValueSource(strings = {"127.0.0.1", "10.0.0.5", "172.18.0.2", "192.168.1.1", "169.254.169.254", "0.0.0.0",
            "100.64.0.1", "224.0.0.1", "255.255.255.255", "::1", "fe80::1", "fd00::1", "::ffff:127.0.0.1"})
        @DisplayName("Une adresse interne ou réservée est refusée")
        void shouldRejectInternal(String address) throws UnknownHostException {
            assertThat(FeedAddressPolicy.isPublic(InetAddress.getByName(address))).isFalse();
        }

        @ParameterizedTest
        @ValueSource(strings = {"142.250.74.238", "17.253.144.10", "2a00:1450:4007:80e::200e"})
        @DisplayName("Une adresse publique est acceptée")
        void shouldAcceptPublic(String address) throws UnknownHostException {
            assertThat(FeedAddressPolicy.isPublic(InetAddress.getByName(address))).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {"http://142.250.74.238/a.ics", "https://142.250.74.238:8443/a.ics",
            "https://user@142.250.74.238/a.ics", "https://127.0.0.1/a.ics", "https://[::1]/a.ics", "file:///etc/passwd"})
        @DisplayName("Seul le HTTPS public sur le port standard est accepté")
        void shouldRejectUnsafeUri(String address) {
            assertThat(catchThrowableOfType(FeedException.class, () -> policy.check(URI.create(address))).failure())
                    .isEqualTo(FeedFailure.INVALID_LINK);
        }
    }

    @Nested
    @DisplayName("Lien collé")
    class Links {

        @ParameterizedTest
        @ValueSource(strings = {"webcal://p1.icloud.com/x", " https://p1.icloud.com/x ", "WEBCAL://p1.icloud.com/x",
            "http://p1.icloud.com/x", "p1.icloud.com/x"})
        @DisplayName("Toute forme courante devient une adresse HTTPS")
        void shouldNormalize(String link) {
            assertThat(FeedLinks.parse(link)).hasToString("https://p1.icloud.com/x");
        }

        @Test
        @DisplayName("Un texte quelconque est refusé")
        void shouldRejectText() {
            assertThat(catchThrowableOfType(FeedException.class, () -> FeedLinks.parse("mon calendrier")).failure())
                    .isEqualTo(FeedFailure.INVALID_LINK);
        }
    }
}
