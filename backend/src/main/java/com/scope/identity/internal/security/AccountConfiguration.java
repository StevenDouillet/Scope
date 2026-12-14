package com.scope.identity.internal.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Comptes par e-mail et mot de passe (ADR 0010) : paramètres et hachage des mots de passe. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AccountProperties.class)
class AccountConfiguration {

    /**
     * Encodeur délégant de Spring Security : BCrypt aujourd'hui, avec le préfixe
     * {@code {bcrypt}} stocké devant chaque hachage pour pouvoir changer d'algorithme
     * plus tard sans invalider les mots de passe existants.
     *
     * @return encodeur des mots de passe
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
