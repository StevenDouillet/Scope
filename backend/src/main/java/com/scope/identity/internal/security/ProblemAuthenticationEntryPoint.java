package com.scope.identity.internal.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * Répond 401 au format {@code application/problem+json} quand une route protégée
 * est appelée sans authentification valide.
 *
 * <p>Le corps est volontairement constant : il ne révèle ni la raison précise du
 * refus ni l'existence de la ressource demandée.</p>
 */
class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint {

    static final String BODY = """
            {"type":"about:blank","title":"Authentification requise","status":401,\
            "detail":"Connecte-toi pour accéder à cette ressource."}""";

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(BODY);
    }
}
