# Scope

Espace de travail personnel : tâches, projets, recherche d'emploi, météo et raccourcis, accessible depuis un site web et depuis la page « Nouvel onglet » de Chrome.

Scope remplace l'extension Chrome « Homebase » (conservée dans `legacy/` jusqu'à la bascule).

## Architecture

```text
Site web / extension Chrome (Vue 3)  ──HTTPS / REST──►  Backend Spring Boot (Spring Modulith)  ──►  PostgreSQL
                                                              └──►  API externes (météo, géocodage)
```

Conventions : [AGENTS.md](AGENTS.md). Décisions : [docs/adr](docs/adr/README.md). Audit et plan de migration : [docs/migration](docs/migration/AUDIT.md).

## Prérequis

| Outil | Version |
|---|---|
| JDK | 25 (Gradle peut le télécharger automatiquement) |
| Node.js | 24 ou plus récent |
| Docker Desktop | récent (API ≥ 1.44, requis par Testcontainers) |

## Démarrer en local

```bash
cp .env.example .env                 # puis ajuster les valeurs
docker compose up -d postgres        # base PostgreSQL locale

cd backend
./gradlew bootRun --args='--spring.profiles.active=dev'   # API sur http://localhost:8080

cd ../frontend
npm install
npm run dev                          # site sur http://localhost:5173
```

- Documentation de l'API (profil `dev`) : http://localhost:8080/api/v1/docs
- Santé : `GET http://localhost:8080/api/v1/health`

### Extension Chrome

```bash
cd frontend
npm run build:extension              # produit dist/extension
```

Puis `chrome://extensions` → « Charger l'extension non empaquetée » → `frontend/dist/extension`.

## Vérifier

```bash
cd backend && ./gradlew check        # tests JUnit, test de modularité, couverture JaCoCo
cd frontend && npm run verify        # types, lint, tests unitaires, builds web + extension
cd frontend && npm run test:e2e      # tests Playwright
cd frontend && npm run test:visual   # comparaison visuelle avec l'ancienne extension (build legacy requis)
```

Les tests de persistance (Testcontainers) sont ignorés si Docker n'est pas disponible ; ils tournent toujours en CI.

## Production

Voir [docs/deployment.md](docs/deployment.md).
