package com.scope;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée du backend Scope.
 *
 * <p>L'application est un monolithe modulaire vérifié par Spring Modulith : chaque
 * sous-package direct de {@code com.scope} est un module métier, dont seules les
 * classes du package racine sont visibles des autres modules. Les implémentations
 * vivent dans des sous-packages {@code internal}.</p>
 *
 * <p>Les modules communiquent exclusivement par appels Java synchrones.</p>
 */
@SpringBootApplication
public class ScopeApplication {

    /**
     * Démarre l'application.
     *
     * @param args arguments de la ligne de commande, transmis à Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(ScopeApplication.class, args);
    }
}
