# Inventaire du design existant — thème « Forge »

Toutes les valeurs ci-dessous sont **extraites du code Svelte** (`src/styles/tokens.css`, `src/styles/base.css` et les `<style>` des composants). Elles servent de source unique pour les design tokens SCSS de la version Vue. Aucune valeur n'est inventée.

Thème unique : **sombre**. Il n'existe pas de thème clair : le dossier `themes/` du cahier des charges se limitera à `_dark.scss` (pas de `_light.scss`, §12.3 « ne pas créer de thèmes inutilisés »).

## 1. Couleurs

### 1.1 Tokens déjà centralisés (`tokens.css`)

| Variable actuelle | Valeur | Rôle | Token cible proposé |
|---|---|---|---|
| `--bg` | `#0b1019` | fond de page | `--color-background` |
| `--sidebar` | `#101722` | fond barre latérale | `--sidebar-background` |
| `--card` | `#121c2a` | fond des cartes | `--card-background` |
| `--field` | `#111b29` | fond des champs, cases, `.box` | `--input-background` |
| `--btn` | `#1a2535` | fond des boutons | `--button-background` |
| `--node` | `#17283b` | fond des nœuds (kanban, items) | `--color-surface-raised` |
| `--line` | `#263449` | bordure légère | `--color-border` |
| `--line-2` | `#2b394c` | bordure des champs/boutons | `--color-border-strong` |
| `--line-3` | `#34465c` | bordure case à cocher | `--color-border-stronger` |
| `--text` | `#e4e9f2` | texte principal | `--color-text-primary` |
| `--soft` | `#aab8ca` | texte secondaire | `--color-text-secondary` |
| `--muted` | `#8493aa` | texte atténué | `--color-text-muted` |
| `--tag` | `#233348` | fond d'étiquette | `--tag-background` |
| `--tag-text` | `#b8c8dd` | texte d'étiquette | `--tag-text-color` |
| `--nav-active` | `#223448` | élément de menu actif | `--sidebar-active-item-background` |
| `--avatar` | `#26384d` | fond avatar | `--avatar-background` |
| `--avatar-text` | `#8ac8ff` | texte avatar | `--avatar-text-color` |
| `--accent` | `#a58bff` | **accent violet** | `--color-primary` |
| `--accent-light` | `#c4b4ff` | accent clair | `--color-primary-light` |
| `--accent-ink` | `#1b1338` | texte sur accent | `--color-primary-ink` |
| `--accent-bg` | `#2a2350` | fond teinté accent | `--color-primary-subtle` |
| `--accent-tag` | `#cbbcff` | texte étiquette accent | `--color-primary-tag` |
| `--toast` | `#2e2553` | fond du toast | `--toast-background` |
| `--blue` | `#7cb5ff` | info, colonne « En cours » | `--color-info` |
| `--amber` | `#f4c27a` | avertissement, prioritaire | `--color-warning` |

### 1.2 Couleurs codées en dur (à centraliser)

| Valeur | Utilisée dans | Rôle | Token cible |
|---|---|---|---|
| `#e5485d` | `DeadlineBadge`, `DeadlinesCard` | rouge deadline | `--color-danger` |
| `#ff8a9b` | `DeadlineBadge` | texte rouge clair | `--color-danger-text` |
| `#3d1a22` | `DeadlineBadge` | fond badge deadline | `--color-danger-subtle` |
| `#6b2a37` | `DeadlineBadge`, `TaskCard` | bordure deadline / carte datée | `--color-danger-border` |
| `#f19aa8` | `JobCard`, `JobsBoard` | colonne « Refusé » | `--color-rejected` |
| `#3a1f25` | `JobCard` | fond étape refusée | `--color-rejected-subtle` |
| `#6fd3a0` | `TasksBoard`, `ProjectsBoard`, `JobsBoard` | colonne « Terminée / Fini / Offre » | `--color-success` |
| `#8fe0b4` | `JobCard` | texte succès | `--color-success-text` |
| `#1f3a2c` | `JobCard` | fond succès | `--color-success-subtle` |
| `#3a2f1c` | `base.css .tag.warn`, cartes | fond avertissement | `--color-warning-subtle` |
| `#5c4826` | `JobCard` | bordure relance | `--color-warning-border` |
| `#4a3f80` | `JobCard`, `ProjectCard` | bordure accent au survol | `--color-primary-border` |
| `#1d3049` | `JobCard`, `TaskItem` | fond info / survol | `--color-info-subtle` |
| `#161a33` | `Kanban` | colonne survolée pendant le glisser | `--kanban-drop-background` |
| `#0008` / `#000a` | `Modal` | ombre / voile de modale | `--modal-shadow-color` / `--modal-backdrop` |
| `#fff` | `DeadlineBadge` (retard), `HourlyChart` | texte sur rouge plein, ligne du graphe | `--color-on-danger` |
| `hsl(var(--h) …)` | `TagChip`, `ShortcutStrip` | teinte dynamique par étiquette/hôte (teintes 262, 210, 32, 150, 330, 190, 0, 95) | conservé tel quel (variable `--h` inline) |

Couleurs des colonnes kanban : `--muted` (À faire / Idée / À postuler), `--blue` (En cours / Postulé), `--accent` (En attente / En pause / Entretien), `--color-success` (Terminée / Fini / Offre), `--color-rejected` (Refusé).

## 2. Typographie

- Famille : `system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif` (pas de police web, pas d'Inter).
- Base : `14px / 1.45`.
- Chiffres : `font-variant-numeric: tabular-nums` (classe `.tabular`).

| Taille | Occurrences | Usage |
|---|---|---|
| 9px | 1 | compteur minuscule |
| 10px | 3 | méta, compteurs de colonnes |
| 11px | 15 | étiquettes, badges, méta |
| 12px | 11 | texte secondaire des cartes |
| 13px | 11 | texte des cartes, champs compacts |
| 14px | 3 (+ base) | corps |
| 15px | 2 | `h3` |
| 16px, 17px | 1 + `h2` | titres de carte |
| 22px, 23px | 1 + 1 | valeurs de statistiques |
| 29px | `h1` | titre de page (`letter-spacing: -1px`) |
| 32px | 2 | température, grands chiffres |
| 38px | 1 | température principale |

Graisses : 400, **600** (13×), **650** (7×), 700, 800.

## 3. Espacements

Pas d'échelle formalisée aujourd'hui. Valeurs les plus fréquentes :

- `gap` : 4, 6, 8, **10** (17×), 12, 14, 16px.
- `padding` : `2px 7px` et `4px 8px` (badges, étiquettes), `9px 13px` (boutons), `10px` (champs), `14px` (`.box`), `18px` (cartes), `25px` (`.empty`).
- Marges de titres : `h1` 0 0 7px, `h2` 0 0 16px, `h3` 0 0 8px, `p` 6px 0 16px.

Proposition : une échelle SCSS reprenant **exactement** ces valeurs (`$space-2: 2px`, `$space-4: 4px`, `$space-6`, `$space-8`, `$space-10`, `$space-12`, `$space-14`, `$space-16`, `$space-18`, `$space-25`), sans arrondir à une grille de 4 pour ne pas changer le rendu.

## 4. Rayons d'arrondi

| Valeur | Occurrences | Usage |
|---|---|---|
| 5px | 11 | étiquettes, badges, cases à cocher |
| 7px | 1 | champs |
| 8px | 4 | boutons |
| 9px | 6 | `.box`, barre de progression |
| 10px | 3 | colonnes kanban |
| 12px | 8 | cartes |
| 14px | 1 | modale |
| 50% | 1 | avatar / pastille |

## 5. Bordures, ombres, effets

- Épaisseur : 1px partout ; 1,5px pour la case à cocher.
- Une seule ombre : `0 20px 60px #0008` (modale).
- Focus : bordure `--accent` sur champs ; `outline: 2px solid var(--accent); outline-offset: 2px` sur case à cocher.
- Bouton primaire au survol : `filter: brightness(1.08)`.
- SVG : `stroke-width: 1.6`, extrémités arrondies, sans remplissage.
- Barres de défilement fines et sombres ; `input[type=date]` en `color-scheme: dark`.

## 6. Mise en page et dimensions

| Élément | Valeur |
|---|---|
| Largeur barre latérale | 242px (dépliée), 68px (repliée) |
| Largeur max du contenu | 1600px |
| Grille `.split` | `1.5fr 1fr`, gap 16px, une colonne sous 1100px |
| Colonnes kanban | `repeat(var(--cols), minmax(190px, 1fr))` |
| Case à cocher | 16 × 16px |
| Modale | max 600px |

Points de rupture : **600px** (4 fichiers), **900px** (3), **1100px** (1), **1300px** (1).

## 7. Animations et transitions

| Effet | Valeur | Où |
|---|---|---|
| Entrée de page | `pagein 0.25s ease` | `App.svelte` |
| Ouverture de modale | `fade 0.15s ease` | `Modal` |
| Barre de progression | `width 0.6s` | `.bar i` |
| Survol / glisser | `transform 0.12s ease` | cartes kanban |
| Apparition des outils au survol | `opacity 0.15s` | cartes (✎ ✕) |
| Case à cocher | `background, border-color 0.15s` | `base.css` |

## 8. Inventaire des composants visuels

**Génériques (`ui/`)** : Card, Kanban (colonne, compteur, zone de dépôt, état survolé), Modal, DeadlineBadge (normal / retard plein / terminé barré), Segmented (bascule 24 h / 7 j), StatBox, Toast, WeatherIcon (8 icônes SVG : sun, moon, partly, cloud, fog, rain, snow, storm), ProgressBar (inutilisé).

**Métier** : TaskCard, TaskItem, TaskForm, ProjectCard (sélecteur de statut, sous-tâches, progression), JobCard (étape, relance, lien), JobForm, JobStats, ShortcutStrip / ShortcutTile, TagChip / TagBar, DeadlinesCard, MetricsRow, CurrentConditions, HourlyChart (SVG maison), WeekList, RainNotice, SearchBar, Sidebar / NavMenu, PageHeader.

**États interactifs à vérifier** : survol des cartes (bordure accent, outils visibles), carte en cours de glissement, colonne cible survolée, case cochée / non cochée / focus, bouton primaire / normal / survol, champ focus, élément de menu actif, barre repliée (glyphes seuls), modale ouverte, toast visible, badge deadline (3 variantes), étiquette active dans la TagBar.

## 9. Bibliothèques : décision

Aucune bibliothèque visuelle n'est nécessaire pour la parité : icônes en SVG inline, graphique horaire en SVG maison, glisser-déposer HTML5 natif. **PrimeVue et ECharts ne sont pas retenus** (ils changeraient le rendu sans besoin). VueUse est envisageable pour `useLocalStorage` / `useEventListener`, mais pas indispensable.

## 10. Références visuelles

Captures à produire en Phase 1 avec Playwright sur l'extension Svelte (données de test fixes, horloge figée au 14/12/2026), à 1440×900 et 900×900 : vue d'ensemble, météo (24 h et 7 j), tâches, projets, emploi, raccourcis, modale d'édition de chaque type, barre repliée. Elles serviront de référence aux tests de comparaison visuelle (`toHaveScreenshot`).
