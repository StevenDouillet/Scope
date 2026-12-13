package com.scope.shared;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Fournit l'horloge de l'application.
 *
 * <p>Tout code dépendant de l'heure courante (deadlines, relances de candidatures,
 * horodatages) doit recevoir ce {@link Clock} par injection plutôt qu'appeler
 * {@code Instant.now()} : les tests peuvent ainsi figer le temps.</p>
 *
 * <p>L'horloge est en UTC : les instants sont stockés et échangés en UTC. Seules
 * les dates « calendaires » (par exemple une deadline {@code LocalDate}) sont
 * interprétées dans le fuseau de l'utilisateur, côté client.</p>
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfiguration {

    /**
     * Horloge système en UTC.
     *
     * @return horloge partagée par toute l'application
     */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
