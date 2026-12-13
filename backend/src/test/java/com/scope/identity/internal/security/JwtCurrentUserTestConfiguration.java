package com.scope.identity.internal.security;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

/** Rend {@link JwtCurrentUser} disponible dans les tests {@code @WebMvcTest}. */
@TestConfiguration(proxyBeanMethods = false)
@Import(JwtCurrentUser.class)
public class JwtCurrentUserTestConfiguration {
}
