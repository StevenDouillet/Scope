# Scope — technologies et conventions

Manifeste technique du projet : ce qui est choisi, ce qui est exclu, et les règles à respecter. Rien de fonctionnel ici. Le détail et la justification de chaque choix sont dans [`adr/`](adr/README.md) ; les règles courtes pour les agents dans [`AGENTS.md`](../AGENTS.md).

## 1. Principes

- **Simple et explicite** : un monorepo, un backend, un frontend, pas d'infrastructure superflue.
- **Pas de cache** : chaque lecture interroge le backend. Seule exception : la météo, côté client (ADR 0003).
- **Synchrone** : pas d'événements applicatifs, pas d'`@Async`, pas de file de messages.
- **Données par utilisateur** : chaque donnée appartient à un utilisateur (`owner_id`), tiré du jeton, jamais du client. Pas de workspace (ADR 0001).
- **Toute exclusion se rediscute par un ADR**, jamais au détour d'un changement.

## 2. Langue

| Élément | Langue |
|---|---|
| Identifiants : classes, méthodes, variables, fichiers, dossiers, tables, colonnes, endpoints, JSON, variables d'environnement, noms de tests | anglais |
| Documentation : Javadoc, JSDoc, commentaires, README, ADR, OpenAPI, `@DisplayName` | français |
| Messages de commit | anglais, Conventional Commits |
| Interface | français et anglais (module maison, ADR 0009) |

Documentation détaillée sur les contrats et le code non trivial ; jamais de commentaire qui répète le nom de la méthode.

## 3. Organisation du dépôt

```text
backend/          API REST
frontend/         site web, application installable (PWA) et extension Chrome
infrastructure/   Dockerfiles, Caddyfile, scripts (sauvegarde, clés JWT)
docs/             architecture, ADR, déploiement, connexion Google
mobile/           réservé
```

Nommage : produit **Scope**, packages `com.scope.*`, artefact `scope-backend`, paquet npm `scope-frontend`, conteneurs `scope-*`, base `scope`.

## 4. Backend

| | Choix |
|---|---|
| Langage | Java 25 (toolchain Gradle) |
| Framework | Spring Boot 4.2, Spring Modulith 2.2 |
| Build | Gradle 9 en Kotlin DSL, versions dans `gradle/libs.versions.toml` ; compilation `-Xlint:all -Werror` |
| Web | Spring MVC (pas de WebFlux), Bean Validation |
| Persistance | PostgreSQL 18, Spring Data JPA, migrations Flyway, `ddl-auto=validate` |
| Calendriers | biweekly (lecture iCalendar, répétitions et fuseaux), ADR 0013 |
| Énergie | Conso API (données Enedis du compteur Linky), ADR 0014 |
| Sécurité | Spring Security, OAuth2 Resource Server (JWT RS256) |
| E-mail | Spring Mail en SMTP, envoi synchrone ; Mailpit en local |
| Documentation API | springdoc-openapi |

**Règles**

- **Package by feature** : un sous-package de `com.scope` par module métier (`identity`, `tasks`, `projects`, `jobsearch`, `shortcuts`, `weather`, `calendar`, `garage`, `energy`, `modules`, `files`, `workitems`, `system`, `shared`). L'implémentation reste dans `internal/`.
- Les modules ne communiquent que par **appels Java synchrones** vers leurs interfaces publiques. `ModularityTest` doit toujours passer.
- Injection par constructeur. DTO en `record`. Une entité JPA n'est jamais exposée par l'API.
- Le temps passe par `java.time` en UTC, avec une `Clock` injectable.
- Les erreurs suivent `ProblemDetail` (RFC 9457), avec un `type` stable (`urn:scope:problem:…`) que l'interface traduit.
- Une migration Flyway appliquée n'est jamais modifiée : tout changement passe par une nouvelle migration.
- Pas de valeur par défaut pour un secret dans `application.yml` : sans lui, l'application refuse de démarrer.
- Un réglage qui doit changer sans redéploiement vit en base (table à une ligne, lue à chaque appel, sans cache), par exemple `sign_in_settings`.

## 5. Frontend

| | Choix |
|---|---|
| Framework | Vue 3, Composition API, `<script setup lang="ts">` |
| Langage | TypeScript strict, pas de `any` |
| Build | Vite 8 ; trois sorties : site web, PWA (même build web), extension Chrome MV3 |
| Routage | Vue Router, historique par hash (imposé par l'extension) |
| État global | Pinia, seulement pour l'état réellement global (mise en page, session) |
| Styles | SCSS, tokens dans `src/styles/abstracts` et `src/styles/themes/_dark.scss` |
| Traduction | module maison `src/i18n`, clés vérifiées à la compilation |

**Règles**

- Tout appel HTTP passe par `src/services/api/httpClient.ts`. Les données du serveur ne sont jamais recopiées dans un store.
- **Le backend porte les règles métier** : filtres, tris et calculs viennent d'endpoints dédiés ; le front ne les recalcule pas.
- Toute valeur visuelle récurrente (couleur, espacement, taille, rayon, durée, point de rupture) est un token. Pas de Tailwind, pas de bibliothèque de composants.
- Les différences entre plateformes passent par l'interface `PlatformAdapter` (site ou extension), choisie au build.
- Le design et les parcours existants font référence : tout changement visuel est validé avant d'être livré.

**Mobile et application installable**

- Points de rupture : mobile 600 px, tablette 900 px. Le mixin `touch` (`hover: none` et `pointer: coarse`) vise les écrans tactiles.
- Sous 600 px : barre d'onglets en bas, barre de titre compacte en haut, marges de sécurité (`env(safe-area-inset-*)`).
- Sur écran tactile, rien n'est accessible seulement au survol. Les zones tactiles font au moins 32 à 40 px, et les champs 16 px minimum, pour qu'iOS ne zoome pas.
- PWA : manifeste web, icônes générées par `npm run icons`, balises iOS, ajoutées au build web seulement. **Pas de service worker**, donc pas de mode hors ligne (règle « zéro cache »).

## 6. Authentification et sessions

- **Fournisseurs** : Google (OpenID Connect) et e-mail avec mot de passe. Les comptes e-mail s'activent ou se coupent en base ; ils sont coupés tant que le SMTP n'est pas configuré.
- **Jetons** : le backend émet ses propres jetons.
  - Jeton d'accès : JWT RS256 de 15 minutes, gardé en mémoire et envoyé en `Authorization: Bearer`.
  - Jeton de renouvellement (refresh token) : opaque, 30 jours, à usage unique (rotation), seul son haché est stocké.
  - Un jeton de renouvellement déjà utilisé qui revient ferme toutes les sessions de l'utilisateur.
- **Stockage du jeton de renouvellement** :
  - site : `localStorage`, ou `sessionStorage` si « Se souvenir de moi » est décoché ;
  - extension : `chrome.storage.local`.
- **Routes d'authentification** (`/api/v1/auth/**`) : le client n'y envoie pas de jeton d'accès, et le serveur ignore l'en-tête `Authorization`. Un jeton expiré ne doit jamais empêcher le renouvellement.
- **Renouvellement** : un seul à la fois, dans un onglet comme entre onglets (Web Locks).
- **Requêtes** : pas de cookie d'authentification, donc pas de CSRF. CORS restreint aux origines connues : site, extension (identifiant fixe), `localhost:5173` en local.
- **Mots de passe** : BCrypt via l'encodeur délégant de Spring Security. Les liens envoyés par e-mail sont aléatoires, hachés, à usage unique et limités dans le temps.

## 7. Tests et qualité

| | Outil |
|---|---|
| Backend | JUnit Jupiter 6, AssertJ, Mockito, Testcontainers (PostgreSQL), WireMock, JaCoCo |
| Frontend | Vitest + jsdom, Vue Test Utils, Playwright (bout en bout), ESLint, Prettier, `vue-tsc` |

- **Backend**
  - `@DisplayName` en français sur chaque classe et chaque méthode, `@Nested` par opération ou contexte, structure Given / When / Then.
  - Aucun appel réel à une API externe : WireMock fait le serveur distant.
- **Désactivation interdite** : un test n'est jamais désactivé pour faire passer un build.
- **Commandes de validation** :
  - `cd backend && ./gradlew check`
  - `cd frontend && npm run verify` (types, lint, format, tests unitaires, builds web et extension)
  - `cd frontend && npm run test:e2e`
- **CI GitHub Actions** : `./gradlew check`, `npm run verify` et les tests Playwright à chaque push.

## 8. Infrastructure et déploiement

| | Choix |
|---|---|
| Hébergement | VPS Linux (OVH), Docker Engine et Docker Compose |
| Conteneurs | `postgres:18-alpine`, backend `eclipse-temurin:25-jre`, front et proxy `caddy:2-alpine` (build `node:24-alpine`) |
| Proxy | Caddy : HTTPS automatique, HSTS, en-têtes de sécurité, `/api/*` vers le backend, le reste en fichiers statiques |
| Exposition | seuls 80 et 443 sont ouverts au public ; PostgreSQL et le backend restent sur le réseau Docker interne |
| Serveur | SSH par clé uniquement, connexion root interdite, pare-feu ufw (22, 80, 443), mises à jour de sécurité automatiques |
| Déploiement | le serveur suit `origin/main` : mise à jour du dépôt, puis `docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build` |
| Données | sauvegarde de la base avant toute opération sur les données de production (`infrastructure/scripts/backup-db.sh`) |
| Local | `docker compose up -d postgres mailpit`, backend en profil `dev`, `npm run dev` (proxy `/api` vers `localhost:8080`) |

**Extension Chrome**

- Elle est construite avec `VITE_API_BASE_URL` pointant vers l'API de production, puis chargée non empaquetée.
- Sa clé publique fixe lui garde le même identifiant : l'URI de retour Google et le CORS en dépendent.

## 9. Secrets

- Jamais dans le code, le dépôt, le bundle front ou les journaux.
- Ils passent par des variables d'environnement, listées dans `.env.example` avec des valeurs factices.
- `.env`, `.env.local` et `.env.prod` ne sont jamais versionnés.
- Le `.env.prod` est généré sur le serveur (droits 600), avec des clés JWT propres à la production.
- Le front ne reçoit que des valeurs publiques : `VITE_API_BASE_URL` et `VITE_GOOGLE_CLIENT_ID`.
- Aucun jeton, mot de passe ou clé n'est journalisé.

## 10. Exclus

Cache applicatif (hors météo côté client), Spring Cache, Caffeine, Redis, Micrometer et Prometheus, Kafka et RabbitMQ, événements asynchrones et `@Async`, WebFlux, Maven, Nuxt, TanStack Query, Tailwind, bibliothèque de composants UI, `vue-i18n`, service worker, Kubernetes, GraphQL, hébergement mutualisé sans Docker.

## 11. Git

- Branche principale `main`.
- Messages de commit en anglais, au format Conventional Commits (`feat(scope): …`, `fix(session): …`, `chore: …`).
- Un commit ou un push se fait seulement sur demande explicite. Aucun fichier de secrets n'est jamais commité.
