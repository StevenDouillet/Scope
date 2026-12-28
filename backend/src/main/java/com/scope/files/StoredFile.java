package com.scope.files;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * Description d'un fichier, sans son contenu.
 *
 * @param id identifiant
 * @param name nom d'origine
 * @param contentType type vérifié à l'envoi
 * @param size taille en octets
 */
@Schema(description = "Fichier enregistré")
public record StoredFile(UUID id, String name, String contentType, long size) {
}
