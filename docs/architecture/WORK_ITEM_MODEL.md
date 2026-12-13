# Modèle commun `WorkItem` — tâches, projets, candidatures

> Issu de l'audit des modèles existants (`src/lib/models/index.ts`, `src/lib/domain/*`). Décisions liées : [ADR 0001](../adr/0001-no-workspaces.md) (pas de workspace), [ADR 0002](../adr/0002-job-search-domain.md) (module `jobsearch`).

## 1. Les trois modèles actuels

| Propriété (Svelte) | Task | Project | JobApplication |
|---|---|---|---|
| `id` | ✓ | ✓ | ✓ |
| titre | `text` | `text` | *aucun* : `company` + `role` (affiché « Entreprise · Poste ») |
| `status` | `todo / doing / waiting / done` | `idea / active / paused / done` | `wishlist / applied / interview / offer / rejected` |
| `created` | ✓ | ✓ | ✓ |
| `deadline` (AAAA-MM-JJ, facultative) | ✓ | ✓ | ✓ |
| `prio` | ✓ | — | — |
| `subtasks` + progression | — | ✓ | — |
| `url`, `notes` | — | — | ✓ |
| `appliedAt`, `updated` (relance) | — | — | ✓ |

## 2. Propriétés réellement communes

Retenues car elles ont **la même signification métier** pour les trois types :

| Propriété | Justification |
|---|---|
| `id` (UUID) | identité |
| `ownerId` | propriétaire (pas de workspace, ADR 0001) |
| `title` | libellé affiché partout (cartes, deadlines, étiquettes). Pour une candidature : **dérivé** `company · role`, non stocké. |
| `deadline` (`LocalDate`, facultative) | même règle d'affichage et même carte « Deadlines du mois » pour les trois |
| `createdAt`, `updatedAt` (`Instant`, UTC) | techniques |
| **état « clos »** | notion commune *derrière* des statuts différents : tâche `done`, projet `done`, candidature `rejected`. Sert à exclure des deadlines et à barrer le badge. |
| étiquettes | calculées sur `title`. Comme dans l'application existante, l'index porte sur les **tâches et les projets** (`TagIndexService.TAGGED_TYPES`) ; les candidatures n'en font pas partie (choix validé le 14/12/2026) |

**Non mutualisées** :
- le **statut** : trois enums distincts, avec des transitions propres (la candidature date `appliedAt` au premier passage hors `WISHLIST` ; le badge de tâche cycle `todo → doing → waiting → todo`). Le contrat commun expose seulement `boolean isClosed()` ;
- la priorité (tâches seulement), la progression (projets seulement), la relance (candidatures seulement) ;
- l'archivage : **n'existe pas** dans l'application → pas d'opération `archive` (le cahier des charges l'illustrait, mais il dit de ne garder que les opérations réellement communes) ;
- description, couleur, dates de début : n'existent pas.

## 3. Contrat backend

```java
package com.scope.workitems;

/** Types d'éléments de travail. */
public enum WorkItemType { TASK, PROJECT, JOB_APPLICATION }

/**
 * Contrat commun d'un élément de travail (tâche, projet ou candidature).
 * Implémenté par les entités de chaque module ; ne porte aucune règle
 * propre à un type.
 */
public interface WorkItem {
    UUID getId();
    UUID getOwnerId();
    WorkItemType getType();
    String getTitle();
    Optional<LocalDate> getDeadline();
    /** Vrai si l'élément est terminé (tâche, projet) ou refusé (candidature). */
    boolean isClosed();
    /** Statut propre au type, sous forme de code (ex. DOING). */
    String getStatusCode();
    Instant getCreatedAt();
    Instant getUpdatedAt();
}

/**
 * Vue commune immuable renvoyée par les handlers. Sans étiquettes : elles
 * dépendent des libellés des trois types, donc calculées ensuite par TagIndexService.
 */
public record WorkItemSnapshot(
    UUID id, WorkItemType type, String title,
    @Nullable LocalDate deadline, boolean closed, String status) {}
```

### Stratégies (`WorkItemHandler`)

Opérations **réellement communes** aux trois domaines, chacune déléguée au service du module :

```java
public interface WorkItemHandler {
    WorkItemType getSupportedType();

    /** Codes des statuts du type, dans l'ordre d'affichage. */
    List<String> getStatuses();

    /** Éléments de l'utilisateur (index d'étiquettes, statistiques). */
    List<WorkItemSnapshot> findAll(UUID ownerId);

    /** Éléments non clos ayant une deadline au plus tard le {@code until}. */
    List<WorkItemSnapshot> findOpenWithDeadlineUntil(UUID ownerId, LocalDate until);

    /** Pose ou retire la deadline, selon les règles de validation du type. */
    void changeDeadline(UUID ownerId, UUID id, @Nullable LocalDate deadline);

    void delete(UUID ownerId, UUID id);
}
```

Implémentations : `TaskWorkItemHandler` (module `tasks`), `ProjectWorkItemHandler` (`projects`), `JobApplicationWorkItemHandler` (`jobsearch`). Toutes étendent `RepositoryWorkItemHandler<E>` (module `workitems`), qui s'appuie sur un `WorkItemRepository<E>` commun (requêtes toujours filtrées par `owner_id`) ; la notion de « clos » reste dans chaque entité. Le registre `WorkItemHandlerRegistry` (module `workitems`) reçoit la `List<WorkItemHandler>` par injection et échoue au démarrage s'il manque un type ou s'il y a un doublon.

Services transverses dans `workitems` qui l'utilisent :
- `UpcomingDeadlineService` : agrège les trois handlers, trie (retards d'abord, puis libellé), fenêtre de 31 jours. La date du jour est celle **de l'utilisateur** : `GET /api/v1/work-items/deadlines?today=AAAA-MM-JJ` (date UTC du serveur par défaut), car l'échéance est une date sans heure ;
- `WorkItemStatsService` : par type, nombre d'éléments, éléments ouverts et décompte par statut (zéros compris), pour les indicateurs de la vue d'ensemble : `GET /api/v1/work-items/stats` ;
- `TagIndexService` : port Java de `domain/tags.ts` (classe `TagIndex`) (premier mot partagé par ≥ 2 éléments, `#tag` explicite, liste de verbes ignorés), appliqué aux titres des tâches et des projets. `GET /api/v1/work-items/tags` renvoie les étiquettes et leur nombre d'éléments (barre de filtre).

## 4. Dépendances Spring Modulith

```text
tasks ──────────┐
projects ───────┼──► workitems
jobsearch ──────┘
```

Il n'y a pas de module `dashboard` : la vue d'ensemble est composée par le front, qui appelle les endpoints des modules ; les « Deadlines du mois » et les indicateurs viennent de `GET /api/v1/work-items/deadlines` et `GET /api/v1/work-items/stats` (voir FEATURE_MATRIX F-10, F-11, F-14).

`workitems` ne dépend d'aucun des trois modules : il ne connaît que l'interface `WorkItemHandler`. Vérifié par `ApplicationModules.of(...).verify()`.

## 5. Persistance

**Trois tables indépendantes**, pas d'héritage JPA, pas de table unique :

- `tasks` (`priority boolean`) ;
- `projects` + `project_subtasks` (FK, `position` pour l'ordre) ;
- `job_applications` (`company`, `role`, `url`, `notes`, `applied_at`, `last_activity_at`).

Colonnes techniques partagées via une `@MappedSuperclass` `WorkItemEntity` (`id`, `owner_id`, `deadline`, `created_at`, `updated_at`, `version` pour le verrouillage optimiste). Statuts stockés en `varchar` + contrainte `CHECK`.

## 6. Frontend

```typescript
export type WorkItemType = 'TASK' | 'PROJECT' | 'JOB_APPLICATION'

interface WorkItemBase {
  id: string
  ownerId: string
  title: string
  deadline: string | null // AAAA-MM-JJ
  closed: boolean
  tags: string[]
  createdAt: string
  updatedAt: string
}

export interface Task extends WorkItemBase { type: 'TASK'; status: TaskStatus; priority: boolean }
export interface Project extends WorkItemBase { type: 'PROJECT'; status: ProjectStatus; subtasks: Subtask[]; progress: Progress }
export interface JobApplication extends WorkItemBase { type: 'JOB_APPLICATION'; status: JobApplicationStatus; company: string; role: string; url: string; notes: string; appliedAt: string | null; followUpDue: boolean }

export type WorkItem = Task | Project | JobApplication
```

Types générés depuis OpenAPI. Composants communs : `KanbanBoard` (générique sur le statut), `DeadlineBadge`, `TagChip`/`TagBar`, `WorkItemEditDialog` (coque commune : titre de modale, deadline, boutons) avec trois formulaires spécifiques injectés par slot. Les cartes restent spécifiques (`TaskCard`, `ProjectCard`, `JobApplicationCard`).

## 7. Tests prévus

- Registre : résolution des 3 types, type manquant, doublon, type non pris en charge.
- Chaque handler : délégation et respect des règles du type (ex. candidature `REJECTED` = close).
- `UpcomingDeadlineService` : reprise des cas de `deadlines.test.ts`.
- `TagIndexService` : reprise des cas de `tags.test.ts` avec la vraie liste de l'utilisateur.
- Isolation : un élément d'un autre utilisateur est introuvable (404, pas 403, pour ne pas révéler son existence).
- `ModularityTest`.

## 8. Données de départ

À la création d'un utilisateur, `identity` appelle les `NewUserInitializer` (interface publique d'`identity`, implémentée par les modules métier) dans la même transaction. Le module `tasks` y crée les deux tâches d'exemple de l'application existante. Le sens des dépendances reste module métier → `identity`.

## 9. Conventions d'API validées (phase 3)

- **Modification par `PUT`** : la modification d'un élément (tâche, projet, candidature) envoie son état complet par `PUT /{type}/{id}`, quelle que soit l'action à l'écran (statut, priorité, renommage, deadline). Pas de `PATCH` champ par champ : un seul chemin à tester, et le retrait d'une deadline (`null`) reste sans ambiguïté.
- **Échec d'enregistrement** : l'interface applique la modification tout de suite, l'envoie au serveur, puis recharge l'état du serveur. En cas d'échec, l'élément revient à son état réel et le message « La modification n'a pas pu être enregistrée. » s'affiche à l'emplacement du toast habituel.
