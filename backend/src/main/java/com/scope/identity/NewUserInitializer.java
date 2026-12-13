package com.scope.identity;

import java.util.UUID;

/**
 * Point d'extension appelé à la création d'un utilisateur, dans la même
 * transaction que son inscription.
 *
 * <p>Permet à un module métier de préparer des données de départ (par exemple
 * les tâches d'exemple) sans que {@code identity} dépende de ce module :
 * le sens de la dépendance reste module métier → {@code identity}.</p>
 */
public interface NewUserInitializer {

    /**
     * @param userId identifiant du nouvel utilisateur
     */
    void initialize(UUID userId);
}
