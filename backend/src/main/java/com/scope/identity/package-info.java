/**
 * Identité et sécurité : utilisateurs, connexion Google SSO et jetons JWT de Scope.
 *
 * <p>Phase 1 : seule la configuration Spring Security est en place. Toute route de
 * l'API est protégée, à l'exception de la santé et de la documentation OpenAPI.
 * La connexion Google et l'émission des jetons arrivent en phase 2 (ADR 0004).</p>
 */
@ApplicationModule(displayName = "Identity")
package com.scope.identity;

import org.springframework.modulith.ApplicationModule;
