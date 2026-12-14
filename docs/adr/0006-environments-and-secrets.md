# ADR 0006 — Environnements local / prod et gestion des secrets

- Statut : acceptée (14/12/2026)

## Décision
| | Local (`dev`) | Production (`prod`) |
|---|---|---|
| Profil Spring | `dev` (`application-dev.yml`) | `prod` (`application-prod.yml`) |
| Base | PostgreSQL du `docker-compose.yml` local | PostgreSQL du Compose sur le VPS, non exposé |
| Front | `vite dev` sur `localhost:5173`, proxy `/api` → `localhost:8080` | fichiers statiques derrière Caddy, HTTPS automatique |
| Google | client OAuth « dev » (origines localhost) | client OAuth « prod » (domaine réel + extension) |
| Clés JWT | générées par un script local | générées une fois sur le serveur |

- Tous les secrets viennent de **variables d'environnement**, jamais du code ni du bundle front.
- `.env.example` (versionné) liste chaque variable avec une valeur factice et un commentaire en français. `.env` et `.env.prod` sont dans `.gitignore`.
- En CI/CD, les secrets prod sont des secrets du dépôt distant, injectés au déploiement.
- Le front ne reçoit que des valeurs publiques : `VITE_API_BASE_URL`, `VITE_GOOGLE_CLIENT_ID`.
- `application.yml` n'a aucune valeur par défaut pour un secret : l'application refuse de démarrer s'il manque.

Variables : `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `GOOGLE_CLIENT_IDS`, `JWT_PRIVATE_KEY`, `JWT_PUBLIC_KEY`, `APP_PUBLIC_URL`, `MAIL_FROM`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `CORS_ALLOWED_ORIGINS`, `PUBLIC_DOMAIN`.
