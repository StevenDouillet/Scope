package com.scope.energy.internal;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Accès à Conso API (propriétés {@code scope.energy.*}). Les valeurs par défaut conviennent à la
 * production ; les tests pointent l'adresse vers WireMock.
 *
 * @param apiUrl adresse de base de l'API
 * @param readTimeout délai maximal de réponse : Enedis est parfois lent
 */
@ConfigurationProperties("scope.energy")
record EnergyProperties(@Nullable URI apiUrl, @Nullable Duration readTimeout) {

    EnergyProperties {
        apiUrl = apiUrl != null ? apiUrl : URI.create("https://conso.boris.sh/api");
        readTimeout = readTimeout != null ? readTimeout : Duration.ofSeconds(20);
    }

    URI apiUri() {
        return Objects.requireNonNull(apiUrl);
    }

    Duration timeout() {
        return Objects.requireNonNull(readTimeout);
    }
}
