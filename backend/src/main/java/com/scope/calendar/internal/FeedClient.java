package com.scope.calendar.internal;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.stereotype.Component;

/** Télécharge un calendrier iCalendar, avec une durée, une taille et des redirections limitées. */
@Component
class FeedClient {

    /** Taille maximale : plusieurs dizaines de milliers d'événements. */
    static final int MAX_BYTES = 10 * 1024 * 1024;
    private static final int MAX_REDIRECTS = 3;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    /** Durée totale d'une requête, corps compris : un serveur trop lent ne bloque pas la page. */
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    private final FeedAddressPolicy policy;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    FeedClient(FeedAddressPolicy policy) {
        this.policy = policy;
    }

    /**
     * Lit un calendrier. Chaque redirection est suivie à la main, après le même contrôle que
     * l'adresse de départ.
     *
     * @param address adresse du calendrier
     * @return contenu iCalendar
     * @throws FeedException si le calendrier n'est pas lisible
     */
    String fetch(URI address) {
        var uri = address;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            policy.check(uri);
            var response = send(uri);
            int status = response.statusCode();
            if (status >= 300 && status < 400) {
                uri = redirection(uri, response);
                continue;
            }
            if (status == 429 || status >= 500) {
                throw new FeedException(FeedFailure.UNREACHABLE);
            }
            if (status != 200) {
                throw new FeedException(FeedFailure.REFUSED);
            }
            return calendarOf(response.body());
        }
        throw new FeedException(FeedFailure.UNREACHABLE);
    }

    private HttpResponse<byte[]> send(URI uri) {
        var request = HttpRequest.newBuilder(uri)
                .header("Accept", "text/calendar, */*;q=0.1")
                .header("User-Agent", "Scope-Calendar/1.0")
                .GET()
                .build();
        var call = http.sendAsync(request, BodyHandlers.limiting(BodyHandlers.ofByteArray(), MAX_BYTES));
        try {
            return call.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            call.cancel(true);
            throw new FeedException(FeedFailure.UNREACHABLE);
        } catch (InterruptedException e) {
            call.cancel(true);
            Thread.currentThread().interrupt();
            throw new FeedException(FeedFailure.UNREACHABLE);
        } catch (ExecutionException e) {
            throw new FeedException(isTooLarge(e.getCause()) ? FeedFailure.TOO_LARGE : FeedFailure.UNREACHABLE);
        }
    }

    private static boolean isTooLarge(Throwable cause) {
        return cause instanceof IOException && String.valueOf(cause.getMessage()).contains("exceeds capacity");
    }

    private static URI redirection(URI from, HttpResponse<?> response) {
        try {
            return from.resolve(response.headers().firstValue("Location")
                    .orElseThrow(() -> new FeedException(FeedFailure.UNREACHABLE)));
        } catch (IllegalArgumentException e) {
            throw new FeedException(FeedFailure.UNREACHABLE);
        }
    }

    /** Vérifie que le contenu est un calendrier ; PostgreSQL refuse le caractère nul. */
    private static String calendarOf(byte[] body) {
        var content = new String(body, StandardCharsets.UTF_8).replace("\0", "").replace("\uFEFF", "").strip();
        if (!content.regionMatches(true, 0, "BEGIN:VCALENDAR", 0, "BEGIN:VCALENDAR".length())) {
            throw new FeedException(FeedFailure.NOT_A_CALENDAR);
        }
        return content;
    }
}
