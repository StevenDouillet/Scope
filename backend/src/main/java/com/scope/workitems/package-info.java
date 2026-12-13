/**
 * Éléments de travail : ce qui est commun aux tâches, projets et candidatures.
 *
 * <p>Contrat public : {@link com.scope.workitems.WorkItem}, la super-classe JPA
 * {@link com.scope.workitems.WorkItemEntity}, la stratégie
 * {@link com.scope.workitems.WorkItemHandler} implémentée par chaque module métier,
 * et les services transverses {@link com.scope.workitems.UpcomingDeadlineService}
 * (« Deadlines du mois ») et {@link com.scope.workitems.TagIndexService}
 * (étiquettes automatiques).</p>
 *
 * <p>Ce module ne dépend d'aucun module métier : il ne connaît que les handlers
 * qu'on lui injecte (voir {@code docs/architecture/WORK_ITEM_MODEL.md}).</p>
 */
@ApplicationModule(displayName = "Work items")
package com.scope.workitems;

import org.springframework.modulith.ApplicationModule;
