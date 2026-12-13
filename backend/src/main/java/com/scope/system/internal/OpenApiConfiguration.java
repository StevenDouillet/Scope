package com.scope.system.internal;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Métadonnées du contrat OpenAPI de Scope.
 *
 * <p>Le contrat est publié sur {@code /api/v1/openapi} (profil {@code dev}) et sert
 * à générer les types TypeScript du frontend, puis plus tard le client mobile.</p>
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

    @Bean
    OpenAPI scopeOpenApi() {
        return new OpenAPI().info(new Info()
                .title("API Scope")
                .version("v1")
                .description("""
                        API REST de Scope : tâches, projets, recherche d'emploi, raccourcis et météo.
                        Les erreurs suivent le format ProblemDetail (RFC 9457). \
                        Les instants sont en UTC (ISO 8601), les dates calendaires au format AAAA-MM-JJ."""));
    }
}
