/**
 * Modules de l'application que chaque utilisateur peut activer ou désactiver.
 *
 * <p>Contrat public : la liste centralisée {@link com.scope.modules.AppModule} et
 * {@link com.scope.modules.ModuleActivation}, que les vues transverses consultent pour ignorer
 * les modules désactivés. Désactiver un module le masque ; ses données ne sont jamais
 * modifiées (ADR 0011).</p>
 */
@ApplicationModule(displayName = "Modules")
package com.scope.modules;

import org.springframework.modulith.ApplicationModule;
