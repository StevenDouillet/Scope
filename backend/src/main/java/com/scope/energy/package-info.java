/**
 * Énergie : consommation électrique de la maison, lue chaque jour auprès d'Enedis.
 *
 * <p>Les données viennent du compteur Linky par la passerelle Conso API. Le module ne publie
 * aucun contrat et ne dépend que de {@code identity} et {@code shared}. Voir l'ADR 0014.</p>
 */
@ApplicationModule(displayName = "Energy")
package com.scope.energy;

import org.springframework.modulith.ApplicationModule;
