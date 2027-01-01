package com.scope.identity.internal.application;

import com.scope.identity.internal.domain.Theme;
import com.scope.identity.internal.domain.ThemeStyle;
import java.util.Map;
import java.util.UUID;

/**
 * Profil de l'utilisateur connecté.
 *
 * @param id identifiant Scope
 * @param email adresse e-mail du compte Google
 * @param firstName prénom fourni par Google, éventuellement {@code null}
 * @param displayName nom choisi dans les réglages pour le message d'accueil, éventuellement {@code null}
 * @param language langue de l'interface (« fr » ou « en »)
 * @param theme thème de l'interface
 * @param themeStyles retouches de l'utilisateur, par thème
 */
public record UserProfile(UUID id, String email, String firstName, String displayName, String language,
        Theme theme, Map<Theme, ThemeStyle> themeStyles) {
}
