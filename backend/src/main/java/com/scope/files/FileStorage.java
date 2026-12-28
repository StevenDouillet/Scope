package com.scope.files;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Fichiers d'un utilisateur, à rattacher aux données d'un module. */
public interface FileStorage {

    /**
     * Décrit les fichiers de l'utilisateur parmi les identifiants donnés.
     *
     * @param ownerId utilisateur
     * @param ids identifiants recherchés
     * @return fichiers trouvés, par identifiant ; un fichier inconnu ou d'un autre utilisateur est absent
     */
    Map<UUID, StoredFile> describe(UUID ownerId, Collection<UUID> ids);

    /**
     * Supprime définitivement des fichiers de l'utilisateur ; les inconnus sont ignorés.
     *
     * @param ownerId utilisateur
     * @param ids fichiers à supprimer
     */
    void delete(UUID ownerId, Collection<UUID> ids);
}
