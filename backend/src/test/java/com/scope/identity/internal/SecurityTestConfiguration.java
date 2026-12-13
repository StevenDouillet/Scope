package com.scope.identity.internal;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

/**
 * Importe la configuration de sécurité réelle dans les tests {@code @WebMvcTest}
 * des autres modules, sans exposer {@link SecurityConfiguration} hors de son package.
 */
@TestConfiguration(proxyBeanMethods = false)
@Import(SecurityConfiguration.class)
public class SecurityTestConfiguration {
}
