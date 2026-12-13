# Audit de l'existant — Homebase (Svelte), avant migration vers Scope

> Phase 0 du cahier des charges de migration Vue 3 + Spring Boot.
> Date de l'audit : 14/12/2026. Application auditée : `legacy/homebase-svelte/` (extension Svelte actuelle). La version v1 en HTML simple est conservée dans `legacy/homebase-v1/`.
>
> **Nom du produit** : la nouvelle application s'appelle **Scope**. « Homebase » ne désigne plus que l'ancienne extension.

## 1. Synthèse

| Élément | Constat |
|---|---|
| Nature | Extension Chrome Manifest V3 remplaçant la page « Nouvel onglet ». Ce n'est **pas** une application SvelteKit : il n'existe ni serveur, ni `+server.ts`, ni `+page.server.ts`, ni action serveur. |
| Utilisateurs | Un seul utilisateur (le propriétaire du profil Chrome). Aucune authentification, aucun compte. |
| Persistance | `chrome.storage.sync` (données métier, synchronisées par Google entre les PC du profil), `chrome.storage.local` (cache météo, position), `localStorage` (préférence d'affichage). Aucune base de données. |
| API externes | 4 API publiques **sans clé** : Open-Meteo, BigDataCloud, GeoJS, ipwho.is. Aucun secret dans le code. |
| Taille | ~90 fichiers source, ~3 600 lignes de composants Svelte, 9 fichiers de tests (38 tests). |
| État de santé | `npm run verify` vert : svelte-check 0 erreur, ESLint 0 problème, 38/38 tests, build OK (158,8 Ko). `npm audit` : 0 vulnérabilité. |
| Versionnage | Dépôt git initialisé **sans aucun commit**. Le projet vit dans un dossier temporaire lié à une session de travail. |

**Conséquence principale** : la migration n'est pas une simple conversion de framework. Elle fait passer l'application d'un modèle « local-first, sans serveur, mono-utilisateur » à un modèle « client-serveur avec compte ». Plusieurs notions demandées par le cahier des charges (authentification, autorisations, PostgreSQL) n'existent pas aujourd'hui ; les décisions prises sont listées au §7.

## 2. Stack actuelle

| Couche | Technologie | Version |
|---|---|---|
| Framework d'extension | WXT | 0.21.5 |
| Bundler | Vite | 8.1 |
| UI | Svelte 5 (runes) | 5.60.2 |
| Langage | TypeScript strict + `noUncheckedIndexedAccess` | 5.9.3 |
| Tests | Vitest + `fakeBrowser` WXT | 5.1.2 |
| Qualité | svelte-check, ESLint 9 (flat), Prettier 3 | — |
| Styles | CSS natif + custom properties (`tokens.css`, `base.css`) + `<style>` scopés | — |
| Runtime de dev | Node | 26.14 |

Aucune bibliothèque d'UI, d'icônes, de graphiques ni de drag and drop : tout est fait à la main (SVG inline, HTML5 Drag and Drop natif).

## 3. Architecture actuelle

```text
src/
├── entrypoints/newtab/   App.svelte, main.ts, index.html (point d'entrée de l'extension)
├── pages/                6 pages (Overview, Weather, Tasks, Projects, Jobs, Shortcuts)
├── components/           37 composants rangés par fonctionnalité (+ ui/ génériques)
└── lib/
    ├── models/           types partagés
    ├── domain/           logique métier pure et testée (tâches, projets, candidatures, tags, deadlines, raccourcis, codes météo)
    ├── stores/           état réactif (classes .svelte.ts) + persistance
    ├── services/         HTTP, stockage Chrome, météo, géolocalisation, favicons
    └── utils/            dates, debounce, id, URL
```

Les dépendances vont dans un seul sens : composants → stores → domain / services. Ce découpage facilite la migration : `lib/domain/` est **la logique métier à transférer vers le backend** et ses tests servent de spécification exécutable.

### Routage
Routeur maison par hash (`#/`, `#/meteo`, `#/taches`, `#/projets`, `#/emploi`, `#/raccourcis`).

### Persistance (détail)
| Clé | Zone | Contenu |
|---|---|---|
| `hb_settings` | sync | `{ baseName, firstName }` |
| `hb_tasks` | sync, découpée | `Task[]` |
| `hb_projects` | sync, découpée | `Project[]` (sous-tâches imbriquées) |
| `hb_jobs` | sync, découpée | `JobApplication[]` |
| `hb_shortcuts` | sync, découpée | `Shortcut[]` (ordre = ordre d'affichage) |
| `hb_place` | local | dernière position résolue |
| `hb_weather` | local | prévision + horodatage (cache 20 min) |
| `hb_sidebar_collapsed` | localStorage | préférence de barre latérale |

Les listes sont découpées en morceaux de 7 Ko (`key_n`, `key_0…`) à cause de la limite de 8 Ko par clé de `storage.sync`. Écritures regroupées (debounce 400 ms) et forcées sur `pagehide`. Les changements venant d'un autre onglet ou d'un autre PC rechargent l'état via `storage.onChanged`.

### Intégrations externes
| Service | Usage | Clé | Côté |
|---|---|---|---|
| Open-Meteo | prévisions actuelles, 24 h, 7 jours | non | client |
| BigDataCloud | ville à partir des coordonnées | non | client |
| GeoJS → ipwho.is | position approximative par IP (secours) | non | client |
| `chrome://favicon` (`_favicon`) | icônes des raccourcis | non | navigateur |

La position principale vient de `navigator.geolocation` : **c'est une donnée que seul le client possède**. Le backend ne pourra pas géolocaliser l'utilisateur ; le client devra lui transmettre des coordonnées (voir §7, décision D6).

## 4. Fonctionnalités

L'inventaire détaillé et la correspondance cible sont dans [FEATURE_MATRIX.md](FEATURE_MATRIX.md). En résumé : vue d'ensemble, météo, tâches (kanban 4 colonnes), projets (kanban 4 colonnes, sous-tâches, progression), emploi (kanban 5 colonnes, relances, statistiques), raccourcis, étiquettes automatiques, deadlines, édition par modale, barre latérale repliable, raccourcis clavier.

## 5. Tests existants

| Fichier | Couvre |
|---|---|
| `domain/tasks.test.ts` | création, migration v1, filtres, tri |
| `domain/projects.test.ts` | progression, tri |
| `domain/jobs.test.ts` | relance à 7 jours, transitions, tri, statistiques |
| `domain/tags.test.ts` | étiquettes automatiques sur la vraie liste de l'utilisateur |
| `domain/deadlines.test.ts` | libellés, échéances à 31 jours, exclusions |
| `domain/shortcuts.test.ts` | réordonnancement, nettoyage |
| `services/sync-storage.service.test.ts` | découpage en morceaux, nettoyage des morceaux obsolètes |
| `services/weather.service.test.ts` | construction d'URL, mapping Open-Meteo, prochaine pluie |
| `utils/utils.test.ts` | dates, URL, debounce |

Non couverts : stores, composants, glisser-déposer, modale d'édition, parcours de bout en bout.

## 6. Problèmes et risques identifiés

### 6.1 Dans l'application actuelle
| # | Problème | Gravité |
|---|---|---|
| P1 | Aucun commit, projet dans un dossier temporaire | Haute |
| P2 | Données sans schéma versionné ; migration au cas par cas (`migrateTask` a déjà perdu les deadlines une fois) | Moyenne |
| P3 | Quota `storage.sync` de 100 Ko non surveillé | Moyenne |
| P4 | Aucune sauvegarde / export des données | Haute |
| P5 | Composants inutilisés : `ProgressBar.svelte` (la barre est rendue en HTML dans `ProjectCard`), `ShortcutsCard`/`ShortcutTile`/`ShortcutForm` ne servent plus qu'à la page Raccourcis | Basse |
| P6 | Types inutilisés depuis le passage en kanban : `TaskFilter`/`filterTasks`, `JobFilter`/`filterJobs` | Basse |
| P7 | 5 `svelte-ignore` d'accessibilité (double-clic d'édition sur des `span`, fond de modale) | Basse |
| P8 | `confirm()` natif pour les suppressions de projet et de candidature (incohérent avec le thème) | Basse |
| P9 | Couleurs codées en dur hors des tokens (rouge deadline `#e5485d`, vert `#6fd3a0`, fonds `#3a2f1c`…) — voir DESIGN_INVENTORY | Moyenne pour la migration SCSS |
| P10 | Noms mixtes français/anglais dans le code (`PageId = 'taches' \| 'projets'…`, routes `#/meteo`) | Moyenne vis-à-vis de la règle §5.1 |

### 6.2 Risques de la migration
| # | Risque | Mesure proposée |
|---|---|---|
| R1 | **Perte de la synchro « gratuite »** : aujourd'hui Google synchronise sans serveur. Demain il faut héberger, sécuriser et sauvegarder un backend. Si le serveur tombe, le dashboard n'a plus de données. | Décision D1/D2 ; sauvegardes PostgreSQL ; état d'erreur clair dans l'UI |
| R2 | **Latence sur la page Nouvel onglet** : aujourd'hui l'affichage est instantané (lecture locale). Sans aucun cache (exigence §11.4), chaque ouverture d'onglet attend le réseau. | Requête unique d'agrégation pour la vue d'ensemble ; mesurer ; documenter l'écart si perceptible |
| R3 | **Contexte d'exécution** : une extension Chrome a une origine `chrome-extension://…`. CORS et cookies `SameSite` doivent en tenir compte si la SPA reste une extension. | Décision D3 |
| R4 | **Poste de dev** : Java 17 seulement (cible 25), pas de Gradle global (wrapper OK), **Docker 19.03 dont le démon ne répond pas** (`docker info` plante). Testcontainers récent exige une API Docker bien plus récente. | Mettre à jour Docker Desktop ; laisser Gradle télécharger le JDK 25 via toolchain (foojay) |
| R5 | **Hébergement** : Caddy + Docker Compose suppose un serveur (VPS) et un nom de domaine. Aucun n'existe aujourd'hui (une tâche « Prendre un VPS OVH » est d'ailleurs dans la liste de l'utilisateur). | Décision D2 |
| R6 | Migration des données : la source est `chrome.storage.sync`, lisible uniquement depuis l'extension. | Export JSON depuis l'extension actuelle → import côté backend (voir FEATURE_MATRIX, F-28) |
| R7 | Glisser-déposer : le HTML5 DnD natif fonctionne bien et ne dépend d'aucun framework. | Le conserver tel quel en Vue (pas de bibliothèque) |

## 7. Décisions validées (14/12/2026)

| ID | Décision | ADR |
|---|---|---|
| D1 | **Pas de workspace.** Les données appartiennent à l'utilisateur (`owner_id`). | [0001](../adr/0001-no-workspaces.md) |
| D2 | Backend sur un VPS avec Docker Compose + Caddy, mis en place plus tard par l'utilisateur. Environnements local / prod séparés, secrets par variables d'environnement. | [0006](../adr/0006-environments-and-secrets.md), [0007](../adr/0007-hosting-and-repository.md) |
| D3 | Un code Vue, deux cibles : site web et extension Nouvel onglet. | [0005](../adr/0005-web-and-extension-clients.md) |
| D4 | Connexion Google SSO ; le backend émet ses propres JWT (access 15 min + refresh 30 j). | [0004](../adr/0004-google-sso-jwt.md) |
| D5 | Module `jobsearch`, entité `JobApplication`. | [0002](../adr/0002-job-search-domain.md) |
| D6 | **Cache météo conservé** (client, 20 min) : seule exception au « zéro cache ». Géoloc et repli IP côté client, appel Open-Meteo côté backend. | [0003](../adr/0003-weather-cache.md) |
| D7 | Favicons servis par le navigateur. | — |
| D8 | Barre repliée : préférence locale (`localStorage`). | — |
| D9 | Étiquettes et deadlines calculées côté backend (libellés relatifs « Demain », « J-3 » calculés côté client). | — |
| D10 | Monorepo dans un vrai dossier, git, puis dépôt distant avec CI/CD. JDK 25 et Docker Desktop récent à installer sur le PC. | [0007](../adr/0007-hosting-and-repository.md) |

## 8. Plan de migration (résumé)

1. **Phase 0** (ce document) : audit, matrice, inventaire design, modèle WorkItem. → décisions D1–D10 validées le 14/12/2026.
2. **Phase 1** : monorepo, Spring Boot 4 + Modulith 2 + Gradle KTS + JDK 25, Vue 3 + Vite + SCSS, Postgres/Flyway, Compose, CI, test de modularité.
3. **Phase 2** : modules `identity` (Google SSO + JWT) et `workitems` (contrat, registre, deadlines, étiquettes), tests.
4. **Phase 3** : fonctionnalité de référence de bout en bout = **Tâches** (kanban, édition, deadline, étiquettes) + comparaison visuelle Playwright.
5. **Phase 4** : Projets (sous-tâches), Candidatures (relance, stats), Raccourcis, Vue d'ensemble (agrégation dashboard).
6. **Phase 5** : intégrations météo/géocodage côté backend.
7. **Phase 6** : validation globale, parité visuelle.
8. **Phase 7** : export depuis l'extension actuelle → import, bascule, conservation de l'extension Svelte jusqu'à validation.
