package com.scope.identity.internal.security;

import com.scope.identity.CurrentUser;
import java.util.UUID;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Implémentation de {@link CurrentUser} lisant le claim {@code sub} du jeton
 * d'accès de la requête courante.
 */
@Component
class JwtCurrentUser implements CurrentUser {

    @Override
    public UUID id() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken token) {
            return UUID.fromString(token.getName());
        }
        throw new IllegalStateException("Aucun utilisateur authentifié dans la requête courante");
    }
}
