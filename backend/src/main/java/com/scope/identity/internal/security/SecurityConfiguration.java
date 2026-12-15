package com.scope.identity.internal.security;

import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Configuration Spring Security de l'API.
 *
 * <ul>
 *   <li><strong>Sans état</strong> : aucune session HTTP ; chaque requête protégée porte
 *       un jeton d'accès Scope dans {@code Authorization: Bearer}, vérifié par le
 *       resource server OAuth2 (signature, émetteur, expiration).</li>
 *   <li><strong>Sans CSRF</strong> : aucun cookie d'authentification n'est utilisé,
 *       la protection CSRF n'a donc pas d'objet (ADR 0004).</li>
 *   <li><strong>CORS restrictif</strong> : seules les origines de {@link CorsProperties}.</li>
 *   <li>Routes publiques : santé, documentation OpenAPI et {@code /api/v1/auth/**}
 *       (connexion, renouvellement, déconnexion). Tout le reste exige un jeton valide
 *       et répond 401 au format {@code ProblemDetail}.</li>
 *   <li>Sur {@code /api/v1/auth/**}, l'en-tête {@code Authorization} est ignoré : un client
 *       dont le jeton d'accès vient d'expirer doit pouvoir le renouveler même s'il le
 *       renvoie encore.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CorsProperties.class)
class SecurityConfiguration {

    /** Routes accessibles sans authentification. */
    static final String[] PUBLIC_PATHS = {
        "/api/v1/health",
        "/api/v1/auth/**",
        "/api/v1/openapi/**",
        "/api/v1/docs/**",
        "/swagger-ui/**",
        "/error",
    };

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        var entryPoint = new ProblemAuthenticationEntryPoint();
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(errors -> errors.authenticationEntryPoint(entryPoint))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(bearerTokenResolver())
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(entryPoint))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        .anyRequest().authenticated())
                .build();
    }

    /**
     * Lit le jeton d'accès dans {@code Authorization: Bearer}, sauf sur les routes
     * d'authentification. Sans cela, un jeton expiré envoyé avec la demande de
     * renouvellement ferait refuser cette demande (401) avant d'atteindre le contrôleur,
     * et l'utilisateur serait déconnecté au lieu d'être reconnecté en silence.
     *
     * @return résolveur utilisé par le resource server
     */
    static BearerTokenResolver bearerTokenResolver() {
        var authRoutes = PathPatternRequestMatcher.withDefaults().matcher("/api/v1/auth/**");
        var header = new DefaultBearerTokenResolver();
        return request -> authRoutes.matches(request) ? null : header.resolve(request);
    }

    /**
     * Règles CORS appliquées à toute l'API.
     *
     * @param properties origines autorisées
     * @return source de configuration CORS utilisée par Spring Security
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
        var configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(properties.allowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
