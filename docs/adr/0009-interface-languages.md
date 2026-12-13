# ADR 0009 — Interface en français et en anglais, sans bibliothèque de traduction

- Statut : **acceptée** (demandée le 14/12/2026)

## Contexte
L'utilisateur veut pouvoir passer l'interface du français à l'anglais depuis une page Réglages, et que ce choix soit enregistré sur son compte (donc suivi d'un PC à l'autre et dans l'extension).

## Décision
- **Langue enregistrée sur l'utilisateur** : colonne `users.language` (`fr` ou `en`, `fr` par défaut, migration V5), modifiée par `PUT /api/v1/me/settings` et renvoyée par `GET /api/v1/me`. Le front l'applique dès que le profil est connu ; avant la connexion, il suit la langue du navigateur.
- **Module maison `src/i18n`** plutôt que `vue-i18n` : deux catalogues TypeScript (`fr.ts` de référence, `en.ts` typé sur sa forme), une fonction `t(clé, paramètres)` dont les clés sont vérifiées à la compilation, `tn()` pour l'accord au nombre et `labelled()` pour les listes statiques (statuts, colonnes, menu). Environ 250 messages : une bibliothèque n'apporterait que du poids au bundle de l'extension.
- La langue courante est un `ref` du module (état global lu aussi hors des composants) ; dates et nombres passent par `Intl` avec `fr-FR` ou `en-US`.

## Conséquences
- Tout nouveau texte visible s'ajoute dans `fr.ts` puis `en.ts` ; un test vérifie que les deux catalogues ont les mêmes clés.
- Les messages d'erreur produits par le backend (`ProblemDetail.detail`) et le nom de ville (géocodage demandé en français) restent en français pour l'instant.
- Les tests unitaires et Playwright tournent en français (`src/testSetup.ts`, `locale: 'fr-FR'`).
