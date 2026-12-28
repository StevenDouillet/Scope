/**
 * Mon Garage : véhicules, entretiens, échéances, dépenses, améliorations, documents et historique.
 *
 * <p>Toute la logique automobile est interne au module, qui ne publie aucun contrat. Il ne
 * dépend que de {@code identity} (utilisateur courant), {@code files} (photos et documents) et
 * {@code shared}. Dépenses et historique sont <strong>calculés</strong> à partir des
 * opérations, jamais recopiés : voir {@code docs/architecture/GARAGE.md}.</p>
 */
@ApplicationModule(displayName = "Garage")
package com.scope.garage;

import org.springframework.modulith.ApplicationModule;
