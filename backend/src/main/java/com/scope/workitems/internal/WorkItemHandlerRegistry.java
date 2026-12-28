package com.scope.workitems.internal;

import com.scope.modules.ModuleActivation;
import com.scope.workitems.WorkItemHandler;
import com.scope.workitems.WorkItemType;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Registre des {@link WorkItemHandler}, un par type d'élément.
 *
 * <p>Échoue au démarrage de l'application s'il manque un type ou si deux
 * handlers revendiquent le même : une erreur de câblage ne doit pas attendre
 * la première requête pour apparaître.</p>
 */
@Component
class WorkItemHandlerRegistry {

    private final Map<WorkItemType, WorkItemHandler> handlers = new EnumMap<>(WorkItemType.class);

    private final ModuleActivation activation;

    WorkItemHandlerRegistry(ModuleActivation activation, List<WorkItemHandler> handlers) {
        this.activation = activation;
        for (var handler : handlers) {
            var previous = this.handlers.putIfAbsent(handler.getSupportedType(), handler);
            if (previous != null) {
                throw new IllegalStateException("Plusieurs handlers pour le type " + handler.getSupportedType());
            }
        }
        for (var type : WorkItemType.values()) {
            if (!this.handlers.containsKey(type)) {
                throw new IllegalStateException("Aucun handler pour le type " + type);
            }
        }
    }

    /**
     * @param type type d'élément
     * @return son handler
     */
    WorkItemHandler handlerFor(WorkItemType type) {
        return handlers.get(type);
    }

    /** Tous les handlers, dans l'ordre de {@link WorkItemType}. */
    Collection<WorkItemHandler> all() {
        return handlers.values();
    }

    /**
     * Handlers des modules activés par l'utilisateur : les vues transverses (deadlines,
     * étiquettes, statistiques) ignorent les autres, sans toucher à leurs données.
     *
     * @param ownerId utilisateur
     * @return handlers dans l'ordre de {@link WorkItemType}
     */
    List<WorkItemHandler> enabledFor(UUID ownerId) {
        var enabled = activation.enabledFor(ownerId);
        return handlers.values().stream()
                .filter(handler -> enabled.contains(handler.getSupportedType().module()))
                .toList();
    }
}
