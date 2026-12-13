/**
 * Météo : prévisions Open-Meteo (conditions actuelles, 24 heures, 7 jours)
 * pour une position donnée par le client.
 *
 * <p>Aucun cache côté serveur (ADR 0003) : le dernier relevé est gardé par le
 * client pendant 20 minutes. Le nom de la ville est déterminé ici à partir des
 * coordonnées (géocodage inverse OpenStreetMap). La position elle-même
 * (géolocalisation de l'appareil, repli par adresse IP) reste obtenue par le
 * navigateur : seul lui connaît l'appareil et l'adresse IP de l'utilisateur.</p>
 */
@ApplicationModule(displayName = "Weather")
package com.scope.weather;

import org.springframework.modulith.ApplicationModule;
