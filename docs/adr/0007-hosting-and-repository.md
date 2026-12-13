# ADR 0007 — Hébergement VPS Docker, dépôt git distant avec CI/CD

- Statut : acceptée (14/12/2026)

## Décision
- Monorepo dans un vrai dossier, versionné avec git, puis poussé sur un dépôt distant par l'utilisateur.
- CI (à chaque push) : `./gradlew check` (dont test de modularité, Testcontainers, JaCoCo) et `npm run verify` (types, lint, tests, build web et extension), tests Playwright.
- CD : construction des images Docker puis déploiement sur un VPS via Docker Compose + Caddy. La mise en place du VPS est faite par l'utilisateur ; le dépôt fournit `docker-compose.prod.yml`, le `Caddyfile` et la procédure.
- Poste de développement : JDK 25 et Docker Desktop récent sont à installer (le PC a aujourd'hui Java 17 et Docker 19.03 hors service).
