package com.scope.identity.internal.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Origines autorisées à appeler l'API depuis un navigateur.
 *
 * <p>Alimentée par la variable d'environnement {@code CORS_ALLOWED_ORIGINS}
 * (propriété {@code scope.cors.allowed-origins}). Elle doit lister exactement le
 * domaine du site et l'origine {@code chrome-extension://…} de l'extension ;
 * les jokers ne sont pas acceptés.</p>
 *
 * @param allowedOrigins origines autorisées, sans barre oblique finale
 */
@Validated
@ConfigurationProperties("scope.cors")
record CorsProperties(List<String> allowedOrigins) {

    CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }
}
