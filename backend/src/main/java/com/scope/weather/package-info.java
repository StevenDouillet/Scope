/**
 * Météo : prévisions Open-Meteo (conditions actuelles, 24 heures, 7 jours)
 * pour une position donnée par le client.
 *
 * <p>Aucun cache côté serveur (ADR 0003) : le dernier relevé est gardé par le
 * client pendant 20 minutes. La position (géolocalisation, repli par IP) et le
 * nom de la ville restent calculés par le client, comme dans l'application
 * existante.</p>
 */
@ApplicationModule(displayName = "Weather")
package com.scope.weather;

import org.springframework.modulith.ApplicationModule;
