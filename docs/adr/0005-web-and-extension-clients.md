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
L'extension Svelte actuelle (« Homebase ») reste installée jusqu'à la bascule (phase 7). La nouvelle extension, nommée **Scope** dans le manifest, garde le même ID : elle la remplacera sur place sans perdre l'accès aux données `hb_*` à importer.
