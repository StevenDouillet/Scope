package com.scope.identity.internal.security;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.scope.identity.internal.infrastructure.GoogleIdTokenVerifier;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.util.StringUtils;

/**
 * Clés, encodeur et décodeurs JWT.
 *
 * <ul>
 *   <li>{@link JwtEncoder} : signe les jetons d'accès de Scope (RS256).</li>
 *   <li>{@link JwtDecoder} : vérifie ces mêmes jetons sur chaque requête protégée
 *       (signature, émetteur, dates) ; utilisé par le resource server Spring Security.</li>
 *   <li>{@link GoogleIdTokenVerifier} : vérifie les ID tokens Google à la connexion, avec
 *       les clés publiques de Google. Ce décodeur n'est volontairement pas exposé comme bean
 *       pour ne jamais servir à authentifier une requête de l'API.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AuthProperties.class)
class JwtConfiguration {

    private static final Logger LOG = LoggerFactory.getLogger(JwtConfiguration.class);
    private static final String GOOGLE_JWK_SET_URI = "https://www.googleapis.com/oauth2/v3/certs";

    /** Paire de clés effectivement utilisée. */
    record SigningKeys(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
    }

    @Bean
    SigningKeys signingKeys(AuthProperties properties) {
        var jwt = properties.jwt();
        if (StringUtils.hasText(jwt.privateKey()) && StringUtils.hasText(jwt.publicKey())) {
            return new SigningKeys(PemKeys.publicKey(jwt.publicKey()), PemKeys.privateKey(jwt.privateKey()));
        }
        if (!jwt.allowEphemeralKeys()) {
            throw new IllegalStateException(
                    "JWT_PRIVATE_KEY et JWT_PUBLIC_KEY sont obligatoires (voir infrastructure/scripts/generate-jwt-keys.sh)");
        }
        LOG.warn("Clés JWT absentes : paire éphémère générée (dev). Les sessions ne survivront pas au redémarrage.");
        var pair = PemKeys.generate();
        return new SigningKeys((RSAPublicKey) pair.getPublic(), (RSAPrivateKey) pair.getPrivate());
    }

    @Bean
    JwtEncoder jwtEncoder(SigningKeys keys) {
        var jwk = new RSAKey.Builder(keys.publicKey()).privateKey(keys.privateKey()).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
    }

    @Bean
    JwtDecoder jwtDecoder(SigningKeys keys, AuthProperties properties, Clock clock) {
        var timestamps = new JwtTimestampValidator();
        timestamps.setClock(clock);
        var decoder = NimbusJwtDecoder.withPublicKey(keys.publicKey()).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                timestamps, new JwtIssuerValidator(properties.issuer())));
        return decoder;
    }

    @Bean
    GoogleIdTokenVerifier googleIdTokenVerifier(AuthProperties properties, Clock clock) {
        var decoder = NimbusJwtDecoder.withJwkSetUri(GOOGLE_JWK_SET_URI).build();
        return new GoogleIdTokenVerifier(decoder, properties.googleClientIds(), clock);
    }
}
