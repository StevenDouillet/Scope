# ADR 0011 — Activation des modules par l'utilisateur

- Statut : acceptée (27/12/2026)

## Contexte
Scope regroupe des modules indépendants (météo, calendrier, tâches, projets, emploi, garage, énergie, raccourcis). Chacun doit pouvoir n'afficher que ceux qui lui servent, sans perdre ses données.

## Décision
- **Une préférence d'affichage, pas un droit d'accès** : désactiver un module masque ses pages, ses cartes, ses indicateurs, ses compteurs et ses raccourcis clavier. Les routes de l'API restent ouvertes à leur propriétaire et aucune donnée n'est modifiée.
- **Tout est activé par défaut** : seul un choix explicite est enregistré (table `module_settings`, une ligne par utilisateur et par module). Un nouveau module apparaît donc sans migration de données.
- **La vue d'ensemble et les réglages ne sont pas des modules** : ils restent toujours accessibles.
- **Déclaration centralisée** : `AppModule` côté serveur, `src/features/modules/moduleRegistry.ts` côté interface (nom, description, icône). Une page se rattache à son module par `meta.module` dans `src/router/routes.ts` ; le menu et le garde de navigation s'en servent.
- **Vues qui croisent plusieurs modules** (échéances du mois, indicateurs, étiquettes) : le serveur ignore les modules désactivés, via l'interface publique `ModuleActivation`.
- **Échéances recalculées à la lecture** : rien n'est à remettre à jour à la réactivation d'un module.

## Ajouter un module
1. Une valeur dans `AppModule`.
2. Une entrée dans `moduleRegistry.ts` et ses textes dans les deux catalogues.
3. `meta.module` sur ses routes ; `modules.isEnabled(...)` autour de sa carte de la vue d'ensemble s'il en a une.

## Conséquences
- Nouvelles routes : `GET /api/v1/modules`, `PUT /api/v1/modules/{id}`.
- Si l'état des modules ne peut pas être lu, l'interface affiche tout : une panne ne masque aucune page.
