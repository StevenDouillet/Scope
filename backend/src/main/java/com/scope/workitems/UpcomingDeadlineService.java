package com.scope.workitems;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Échéances à venir, tous types confondus. */
public interface UpcomingDeadlineService {

    /** Fenêtre de la carte « Deadlines du mois », en jours. */
    int DEFAULT_WINDOW_DAYS = 31;

    /**
     * Éléments non clos dont l'échéance tombe dans les {@code windowDays} prochains
     * jours, retards inclus ; triés du plus urgent au plus lointain, puis par libellé.
     *
     * @param ownerId utilisateur
     * @param today date du jour <strong>dans le fuseau de l'utilisateur</strong>
     * @param windowDays taille de la fenêtre en jours
     * @return les échéances triées
     */
    List<UpcomingDeadline> upcoming(UUID ownerId, LocalDate today, int windowDays);
}
