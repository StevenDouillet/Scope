/**
 * Recherche d'emploi : candidatures, kanban À postuler / Postulé / Entretien /
 * Offre / Refusé, relances (ADR 0002).
 *
 * <p>Implémente {@link com.scope.workitems.WorkItemHandler} pour le type
 * {@code JOB_APPLICATION}. L'API REST arrive avec la migration de la page
 * Recherche d'emploi.</p>
 */
@ApplicationModule(displayName = "Job search")
package com.scope.jobsearch;

import org.springframework.modulith.ApplicationModule;
