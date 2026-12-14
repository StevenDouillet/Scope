# ADR 0005 — Un code Vue, deux cibles : site web et extension Nouvel onglet

- Statut : acceptée (14/12/2026)

## Décision
- Une seule application Vue 3 + Vite (`frontend/`), deux builds :
  - `npm run build:web` → fichiers statiques servis par Caddy ;
  - `npm run build:extension` → même bundle + `manifest.json` MV3 (`chrome_url_overrides.newtab`, clé publique fixe pour garder l'ID `bfpfnohmenamiidjnhlagnbcpfifkppm`).
- Les différences de plateforme (connexion Google, stockage du refresh token, cache météo, favicons) passent par une petite interface `PlatformAdapter` avec deux implémentations choisies au build (`import.meta.env.VITE_TARGET`).
- Le routage reste par hash (`createWebHashHistory`), obligatoire dans une extension.
- L'URL de l'API vient de `VITE_API_BASE_URL`.

## Conséquences
L'extension s'appelle **Scope** dans le manifest. Sa clé publique fixe lui garde le même ID sur toutes les installations : l'URI de redirection de la connexion Google (`https://<id>.chromiumapp.org/`) en dépend.
