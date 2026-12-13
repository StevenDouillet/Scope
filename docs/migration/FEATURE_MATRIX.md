# Matrice de migration des fonctionnalités

Légende du statut : ⬜ à migrer · 🟨 en cours · ✅ migré et validé (parité fonctionnelle + visuelle).

Colonnes cibles : **Backend** = module Spring Modulith et endpoint ; **Front** = feature Vue.

## Navigation et coque

| ID | Fonctionnalité existante | Source Svelte | Backend | Front | Statut |
|---|---|---|---|---|---|
| F-01 | Barre latérale avec logo et menu à glyphes | `layout/Sidebar`, `NavMenu` | — | `components/layout/AppSidebar.vue` | 🟨 (coque migrée ; compteurs du menu avec les tâches et les candidatures) |
| F-02 | Barre repliable, mémorisée par appareil (`localStorage`), touche `B` | `stores/ui`, `App.svelte` | — | `stores/useLayoutStore` (Pinia) | ✅ |
| F-03 | Routage par hash : `#/`, `#/meteo`, `#/taches`, `#/projets`, `#/emploi`, `#/raccourcis` | `stores/router` | — | Vue Router, `createWebHashHistory`, chemins anglais (`/weather`, `/tasks`…) avec **redirections** depuis les anciens chemins | ✅ |
| F-04 | Raccourcis clavier : `Alt+1..9` (raccourcis), `/` (recherche), `t` (saisie tâche), `b` (barre) — désactivés pendant la saisie ou une modale | `App.svelte` | — | `composables/useKeyboardShortcuts.ts` | 🟨 (`B` et `T` migrés) |
| F-05 | Toast de confirmation | `ui/Toast`, `stores/ui` | — | `components/ui/AppToast.vue` + `useToast` | ✅ |
| F-06 | Transition d'entrée de page (`pagein 0.25s`) | `App.svelte` | — | `<Transition>` | ✅ |

## Vue d'ensemble

| ID | Fonctionnalité | Source | Backend | Front | Statut |
|---|---|---|---|---|---|
| F-07 | Titre « {Bonjour/Bon après-midi/Bonsoir} Steven » | `OverviewPage`, `domain/…greeting` | `GET /api/v1/me` (prénom issu du compte Google) | `features/dashboard` | ✅ |
| F-08 | Bandeau de raccourcis colorés (teinte stable par hôte, favicon ou initiale, « ＋ ») | `shortcuts/ShortcutStrip` | `GET /shortcuts` | `ShortcutStrip.vue` | ⬜ |
| F-09 | Recherche Google (focus `/`) | `search/SearchBar` | — | `SearchBar.vue` | ⬜ |
| F-10 | Indicateurs (tâches ouvertes, projets en cours, candidatures actives…) | `overview/MetricsRow` | `GET /dashboard` (agrégat) | `MetricsRow.vue` | ⬜ |
| F-11 | « Deadlines du mois » : tâches/projets/candidatures à ≤ 31 j, retards d'abord, exclusions (terminés, refusés), clic → édition | `overview/DeadlinesCard`, `domain/deadlines` | `dashboard` via contrat `workitems` (`GET /api/v1/work-items/deadlines`) | `DeadlinesCard.vue` | 🟨 (backend prêt : `GET /api/v1/work-items/deadlines`) |
| F-12 | Carte météo pleine largeur | `weather/WeatherCard` | voir F-24 | réutilise F-24 | ⬜ |
| F-13 | Aperçu des tâches (liste, statut cliquable, édition double-clic) | `tasks/TasksCard`, `TaskItem` | `tasks` | `TaskListCard.vue` | ⬜ |
| F-14 | Projets actifs + résumé candidatures | `projects/ActiveProjectsCard`, `jobs/JobsSummaryCard` | `dashboard` | cartes dédiées | ⬜ |

## Tâches

| ID | Fonctionnalité | Source | Backend | Front | Statut |
|---|---|---|---|---|---|
| F-15 | Kanban 4 colonnes (À faire / En cours / En attente / Terminée), glisser-déposer entre colonnes, tri (statut, prioritaire, récence) | `TasksBoard`, `ui/Kanban`, `domain/tasks` | module `tasks` : `GET/POST /tasks`, `PATCH /tasks/{id}` (statut) | `features/tasks`, `components/ui/KanbanBoard.vue` | ✅ (comparaison visuelle : `npm run test:visual`) |
| F-16 | Création (Entrée), prioritaire, renommage double-clic, suppression | `TaskForm`, `TaskCard` | `POST`, `PATCH`, `DELETE /tasks/{id}` | idem | ✅ (`PUT /tasks/{id}` : l'état complet est envoyé) |
| F-17 | Étiquettes automatiques + filtre par étiquette (réinitialisé au changement de page) | `domain/tags`, `stores/tags`, `TagBar` | calcul dans `workitems` (index sur les titres des 3 types), renvoyé dans les DTO | `features/workitems/TagBar.vue` | ✅ sur la page Tâches (index tâches + projets, comme l'existant) |
| F-18 | Tâches par défaut au premier lancement | `defaultTasks` | création à la première connexion de l'utilisateur | — | ✅ (via `identity.NewUserInitializer`) |

## Projets

| ID | Fonctionnalité | Source | Backend | Front | Statut |
|---|---|---|---|---|---|
| F-19 | Kanban 4 colonnes (Idée / En cours / En pause / Fini) | `ProjectsBoard` | module `projects` | `features/projects` | ⬜ |
| F-20 | Sous-tâches (ajout, cochage, renommage, suppression) + barre de progression | `ProjectCard`, `domain/projects` | `POST/PATCH/DELETE /projects/{id}/subtasks/{subtaskId}` ; progression calculée côté serveur | idem | ⬜ |
| F-21 | Suppression avec confirmation | `ProjectCard` (`confirm()`) | `DELETE /projects/{id}` | conserver le `confirm()` (parité) | ⬜ |

## Candidatures (« Emploi »)

| ID | Fonctionnalité | Source | Backend | Front | Statut |
|---|---|---|---|---|---|
| F-22 | Kanban 5 colonnes (À postuler / Postulé / Entretien / Offre / Refusé) ; date de candidature posée au premier passage hors « À postuler » | `JobsBoard`, `domain/jobs.withStatus` | module `jobsearch` | `features/jobsearch` | ⬜ |
| F-23 | Relance conseillée après 7 jours sans mouvement (postulé/entretien), action « relancé », statistiques (envoyées, actives, entretiens, offres, relances, taux de réponse) | `domain/jobs`, `JobStats` | règles dans `jobsearch` ; `GET /job-applications/stats` | `JobStats.vue` | ⬜ |

## Édition et deadlines (communs)

| ID | Fonctionnalité | Source | Backend | Front | Statut |
|---|---|---|---|---|---|
| F-24b | Modale d'édition (✎) par type : tâche (titre, statut, deadline, prioritaire), projet (titre, statut, deadline), candidature (entreprise, poste, lien, statut, deadline, notes) ; Échap / clic extérieur ferme | `edit/EditDialog`, `ui/Modal` | `PATCH` spécifiques à chaque module | `WorkItemEditDialog.vue` + 3 sous-formulaires spécifiques | ⬜ |
| F-25 | Badge deadline rouge avec horloge (« Demain », « J-3 », « En retard de 2 j »), plein si dépassé, barré si terminé ; bordure rouge de carte | `ui/DeadlineBadge`, `domain/deadlines` | libellé **calculé côté client** (dépend de la date locale) ; date `LocalDate` côté serveur | `DeadlineBadge.vue` | ⬜ |

## Météo

| ID | Fonctionnalité | Source | Backend | Front | Statut |
|---|---|---|---|---|---|
| F-24 | Conditions actuelles, graphique 24 h, liste 7 jours, avis de pluie, bascule 24 h / 7 j | `weather/*`, `services/weather` | module `integrations` : `GET /weather?lat=&lon=` (Open-Meteo via `RestClient`, timeouts) | `features/weather` | ⬜ |
| F-26 | Position : géolocalisation navigateur → repli IP (GeoJS → ipwho.is) ; nom de ville (BigDataCloud) ; mention « approximatif » | `services/location`, `ip-location`, `geocoding` | géocodage inverse côté backend ; géoloc + IP restent client | `composables/useLocation.ts` | ⬜ |
| F-27 | Cache météo 20 min + affichage immédiat du dernier relevé | `stores/weather` | aucun cache serveur | **conservé côté client**, 20 min (ADR 0003) | ⬜ |

## Raccourcis

| ID | Fonctionnalité | Source | Backend | Front | Statut |
|---|---|---|---|---|---|
| F-28 | Page Raccourcis : ajout, suppression, réordonnancement par glisser-déposer, raccourcis par défaut | `ShortcutsPage`, `ShortcutsCard`, `domain/shortcuts` | module `shortcuts` : CRUD + `PUT /shortcuts/order` | `features/shortcuts` | ⬜ |

## Données et transverse

| ID | Fonctionnalité | Source | Backend | Front | Statut |
|---|---|---|---|---|---|
| F-29 | Synchro entre PC et entre onglets ouverts | `storage.onChanged` | backend = source de vérité | **rechargement au focus de l'onglet** (`visibilitychange`), pas de temps réel (§21) | ⬜ |
| F-30 | Paramètres (`baseName`, `firstName`) | `stores/settings` | `identity` / profil | — | ⬜ |
| F-31 | Migration v1 (`done: boolean` → statut) | `migrateTask` | gérée une fois dans l'import (F-32) | — | ⬜ |
| F-32 | *Nouveau, technique* : export JSON depuis l'extension actuelle, import idempotent côté backend | — | `POST /api/v1/imports/homebase` (admin, une fois) | bouton d'export ajouté à l'extension **Svelte** | ⬜ |

## Nouveautés techniques imposées par la migration

| ID | Élément | Backend | Front | Statut |
|---|---|---|---|---|
| T-01 | Connexion Google SSO, jetons JWT (ADR 0004) | module `identity` : `POST /auth/google`, `/auth/refresh`, `/auth/logout` | écran de connexion minimal au thème Forge, `PlatformAdapter` web / extension | ✅ (reste à tester avec un vrai client Google) |
| T-02 | Deux builds : site et extension (ADR 0005) | — | `build:web`, `build:extension` | ✅ |
| T-03 | Environnements local / prod (ADR 0006) | profils `dev` / `prod` | `.env` Vite | ✅ |

## Fonctionnalités retirées récemment (ne pas réintroduire)

Import de liste texte, section « Journée », bouton « Voir la météo », groupes perso/pro de raccourcis, réglages, fil d'Ariane, bloc profil Chrome, bouton « Effacer les terminées ».
