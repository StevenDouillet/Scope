# AGENTS.md — conventions permanentes de Scope

Ce fichier s'adresse à toute personne ou agent qui modifie le dépôt. Il résume les règles non négociables. Le détail des choix est dans `docs/adr/`.

## Produit

- **Scope** : espace de travail personnel (tâches, projets, recherche d'emploi, météo, raccourcis).
- « Homebase » désigne uniquement l'ancienne extension dans `legacy/`. Ne pas modifier `legacy/` sauf pour l'export des données avant la bascule.
- La migration est **technique** : design, fonctionnalités et parcours restent identiques. Tout écart visuel ou fonctionnel doit être validé.

## Structure

```text
backend/          Spring Boot 4 + Spring Modulith, Gradle (Kotlin DSL), Java 25
frontend/         Vue 3 + Vite + TypeScript strict + SCSS (site web et extension Chrome)
infrastructure/   Dockerfiles, Caddy, scripts de sauvegarde
docs/             audit, matrice de migration, architecture, ADR (en français)
legacy/           ancienne application, conservée jusqu'à la bascule
mobile/           réservé
```

## Langue

- **Tous les identifiants techniques en anglais** : classes, méthodes, variables, fichiers, dossiers, tables, colonnes, endpoints, propriétés JSON, variables d'environnement, noms de méthodes de test.
- **Toute la documentation en français** : Javadoc, JSDoc, commentaires, README, ADR, descriptions OpenAPI, `@DisplayName`.
- Les textes visibles par l'utilisateur gardent les formulations de l'application existante.
- Javadoc / JSDoc détaillées sur les contrats métier, services publics, composables et fonctions non triviales. Pas de documentation qui répète le nom de la méthode.

## Backend

- Package racine `com.scope`, un sous-package par module métier (package by feature). Implémentations dans `internal/`.
- Les modules communiquent par **appels Java synchrones** vers leurs interfaces publiques. Pas d'événements applicatifs, pas d'`@Async`, pas de HTTP entre modules.
- `ModularityTest` doit toujours passer.
- Injection par constructeur, DTO en `record`, jamais d'entité JPA exposée, `java.time` en UTC, `Clock` injectable.
- Erreurs au format `ProblemDetail` (RFC 9457).
- Migrations Flyway uniquement ; `ddl-auto=validate`.
- Les données appartiennent à un utilisateur (`owner_id`), toujours tiré du jeton, jamais du client. Pas de workspace (ADR 0001).

## Frontend

- Composition API, `<script setup lang="ts">`, TypeScript strict, pas de `any`.
- Pinia seulement pour l'état réellement global (mise en page, session). Pas de copie des données serveur dans des stores.
- Appels HTTP via `src/services/api/httpClient.ts` uniquement.
- Styles en SCSS ; toute valeur visuelle récurrente passe par les tokens (`src/styles/abstracts`, `src/styles/themes/_dark.scss`). Pas de Tailwind, pas de bibliothèque UI.

## Interdits

Cache applicatif (sauf la météo côté client, ADR 0003), Spring Cache, Caffeine, Redis, Micrometer/Prometheus, Kafka/RabbitMQ, événements asynchrones, WebFlux, Maven, Nuxt, TanStack Query, Tailwind, Kubernetes, GraphQL. Remettre en cause une exclusion demande un ADR et une validation.

## Tests

- JUnit Jupiter : `@DisplayName` (en français) sur chaque classe et méthode, `@Nested` par opération ou contexte, AssertJ, structure Given / When / Then.
- Aucun appel réel à une API externe (WireMock).
- Ne jamais désactiver un test pour faire passer un build.

## Commandes

```bash
# Backend
cd backend && ./gradlew check        # tests + modularité + couverture
cd backend && ./gradlew bootRun --args='--spring.profiles.active=dev'

# Frontend
cd frontend && npm run verify        # types, lint, tests, builds web et extension
cd frontend && npm run dev

# Base locale
docker compose up -d postgres
```

## Secrets

Jamais dans le code ni dans le bundle frontend. Variables listées dans `.env.example`. Ne jamais journaliser de jeton ou de clé.
