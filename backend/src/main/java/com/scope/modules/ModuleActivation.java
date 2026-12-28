package com.scope.modules;

import java.util.Set;
import java.util.UUID;

/** Modules activés par un utilisateur, relus en base à chaque appel. */
@FunctionalInterface
public interface ModuleActivation {

    /**
     * @param ownerId utilisateur
     * @return ses modules activés ; un module sans choix enregistré est activé
     */
    Set<AppModule> enabledFor(UUID ownerId);
}
