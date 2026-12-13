package com.scope.identity.internal.security;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/**
 * Importe la configuration de sécurité réelle dans les tests {@code @WebMvcTest}
 * des autres modules, avec un décodeur JWT basé sur une clé de test.
 *
 * <p>Les tests simulent l'utilisateur connecté avec
 * {@code SecurityMockMvcRequestPostProcessors.jwt()}.</p>
 */
@TestConfiguration(proxyBeanMethods = false)
@Import(SecurityConfiguration.class)
public class SecurityTestConfiguration {

    @Bean
    JwtDecoder testJwtDecoder() {
        return new TestJwtKeys().decoder();
    }
}
