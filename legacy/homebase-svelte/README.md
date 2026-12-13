# Homebase — Nouvel onglet Chrome

Dashboard personnel (météo locale, tâches, raccourcis) qui remplace la page « Nouvel onglet ».
Les tâches et raccourcis sont liés au **profil Chrome** via `chrome.storage.sync`.

Stack : [WXT](https://wxt.dev) · Svelte 5 (runes) · TypeScript strict · Vitest · ESLint · Prettier.

## Prérequis

Node.js ≥ 20.

## Commandes

| Commande         | Rôle                                                 |
| ---------------- | ---------------------------------------------------- |
| `npm run dev`    | Ouvre un Chrome de dev avec rechargement automatique |
| `npm run build`  | Build de production dans `.output/chrome-mv3`        |
| `npm run check`  | Vérification des types (svelte-check)                |
| `npm run lint`   | ESLint                                               |
| `npm run format` | Prettier                                             |
| `npm test`       | Tests unitaires (Vitest)                             |
| `npm run verify` | check + lint + tests + build                         |

## Installer dans Chrome

1. `npm run build`
2. `chrome://extensions` → **Mode développeur** → **Charger l'extension non empaquetée**
3. Sélectionner le dossier `.output/chrome-mv3`

Après une modification : `npm run build`, puis ↻ sur la carte de l'extension.

## Architecture

```
src/
  entrypoints/newtab/   Point d'entrée (index.html, main.ts, App.svelte)
  pages/                Une page par entrée de navigation
  components/
    layout/             Sidebar, NavMenu, PageHeader
    ui/                 Composants génériques (Card, Segmented, StatBox, Modal…)
    weather/ tasks/ shortcuts/ status/ search/ settings/
  lib/
    models/             Types du domaine
    domain/             Logique pure (tri des tâches, ordre des raccourcis, codes météo…)
    services/           Accès externes : HTTP, Open-Meteo, géocodage, géoloc (+ repli par IP), stockage
    stores/             État réactif (Svelte 5 runes) utilisé par les composants
    utils/              Dates, URL, debounce
  styles/               Couleurs (tokens) et styles de base
```

Règles : les composants ne parlent qu'aux **stores** ; les stores passent par les **services**
pour tout appel HTTP ou accès au stockage ; la logique pure vit dans `domain/` et est testée.

## Synchronisation

- `manifest.key` (dans `wxt.config.ts`) fige l'identifiant de l'extension
  (`bfpfnohmenamiidjnhlagnbcpfifkppm`) : indispensable pour retrouver les mêmes données sur un autre PC.
- Les listes sont découpées en morceaux (`hb_tasks_n`, `hb_tasks_0`…) pour respecter la limite
  de 8 Ko par élément de `storage.sync`.
- Sur l'autre PC : même profil Chrome, synchronisation activée avec l'option **Extensions**.

## Tâches et projets

- **Quotidien** (`#/taches`) : statuts À faire → En cours → En attente (clic sur le badge), case à cocher pour Terminée, `!` pour prioritaire.
- **Projets** (`#/projets`) : statut Idée / En cours / En pause / Fini, sous-tâches avec progression.
- **Étiquettes automatiques** : premier mot partagé par au moins 2 éléments (« Site », « TT », « Kdo »…), ou `#mot` explicite. Clic sur une étiquette pour filtrer.
- **Import** : bouton « Importer une liste », coller ses notes. `-` élément, `-->` sous-tâche, `OK -` terminé, `TODO :` bascule vers le quotidien (ce qui précède va dans les projets). Les doublons sont ignorés.
- Stockage : `hb_tasks` (quotidien, migré automatiquement depuis l'ancien format `done`) et `hb_projects`, dans `chrome.storage.sync`.
