/**
 * Identité et sécurité : utilisateurs, connexion Google SSO et jetons JWT de Scope.
 *
 * <p>Contrat public : {@link com.scope.identity.CurrentUser}, l'utilisateur de la requête
 * en cours, seule source de l'{@code owner_id} des données métier. Tout le reste est
 * interne : connexion Google, jetons d'accès JWT (15 min) et refresh tokens (ADR 0004).</p>
 */
@ApplicationModule(displayName = "Identity")
package com.scope.identity;

import org.springframework.modulith.ApplicationModule;
