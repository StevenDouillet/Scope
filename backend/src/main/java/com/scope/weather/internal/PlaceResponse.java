package com.scope.weather.internal;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Nom du lieu correspondant à une position.
 *
 * @param name ville (ou, à défaut, commune, département, région)
 * @param country pays, vide s'il est inconnu
 */
@Schema(description = "Ville et pays d'une position")
record PlaceResponse(String name, String country) {
}
