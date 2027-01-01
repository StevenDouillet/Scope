# ADR 0015 — Thèmes de l'interface

- Statut : acceptée (31/12/2026)

## Contexte
Scope n'avait qu'un thème, sombre et violet. Chaque utilisateur doit pouvoir choisir une ambiance qui lui plaît, à commencer par un thème clair, pastel et végétal.

## Décision
- Deux thèmes : **Nuit violette** (`MIDNIGHT`, par défaut) et **Jardin pastel** (`GARDEN`).
- Le thème est **enregistré sur l'utilisateur** : colonne `users.theme` (migration V16), modifiée par `PUT /api/v1/me/settings` et renvoyée par `GET /api/v1/me`. Absent de la requête, il ne change pas : une extension déjà installée, qui ne l'envoie pas, continue de fonctionner.
- Un thème est **un fichier de variables CSS** (`src/styles/themes/`), choisi par l'attribut `data-theme` de la page. Il fixe les couleurs, mais aussi les arrondis, les polices, l'ombre des cartes et le décor. Posé sur un autre élément, l'attribut en donne l'aperçu ; les réglages s'en servent.
- Les couleurs tirées d'une teinte (étiquettes, raccourcis, projets, photos) gardent leur teinte ; le thème fixe leur saturation et leur luminosité.
- Les **pastels** du Jardin (rose, beurre, bleu d'eau, sauge, abricot) sont donnés à tour de rôle aux indicateurs, colonnes, menus et raccourcis (`tint-cycle`). Ils sont décoratifs : aucun sens n'y est attaché. Un thème sans pastels garde ses couleurs habituelles.
- Le Jardin a ses **polices** : Fredoka pour les titres, Nunito pour le texte (licence OFL). Les fichiers sont livrés avec l'application par les paquets `@fontsource-variable`, sans appel à un service externe, et chargés seulement par ce thème. Nuit violette garde la police du système.
- L'appareil **retient le dernier thème affiché** (`localStorage`), pour la page de connexion et pour éviter un éclair de l'autre thème à l'ouverture. Le compte fait foi dès que le profil arrive.

## Personnalisation
- Chaque utilisateur peut retoucher un thème **pour lui seul** : six couleurs, cinq pastels, police des titres et du texte, forme des angles. Les retouches sont gardées à part pour chaque thème et s'effacent d'un clic.
- Elles sont enregistrées dans `users.theme_styles` (JSONB, migration V17) par `PUT /api/v1/me/themes/{theme}`, qui remplace les précédentes. Le serveur n'accepte que des couleurs `#rrggbb` et des valeurs connues : aucun CSS libre.
- L'interface **déduit les autres couleurs** (bordures, survols, textes secondaires) et ajuste les teintes choisies pour garder un contraste d'au moins 4,5:1 (`src/theme/style.ts`). Un thème clair garde donc des fonds clairs, un thème sombre des fonds sombres.
- L'éditeur montre l'effet en direct sur toute l'application ; quitter sans enregistrer ne garde rien.
- L'appareil retient les variables déjà calculées, pour les poser avant le premier affichage.

## Conséquences
- Aucune couleur en dur dans un composant, sauf le losange du logo : elle ne suivrait pas le thème.
- Ajouter un thème : une valeur dans `Theme` (Java et TypeScript), une migration de la contrainte, un fichier de variables, ses textes et son test de contraste.
- Un test vérifie que les thèmes définissent les mêmes variables et que les textes du thème clair ont un contraste d'au moins 4,5:1.
