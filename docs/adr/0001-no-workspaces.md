# ADR 0001 — Pas de notion de workspace

- Statut : acceptée (14/12/2026)

## Contexte
Le cahier des charges (§15) proposait un modèle `User → WorkspaceMembership → Workspace` pour séparer perso et pro. L'application actuelle n'a qu'un seul espace et l'utilisateur ne veut pas de cette gestion.

## Décision
- Aucun module `workspaces`, aucune table `workspaces`, aucun sélecteur dans l'interface.
- Les données (tâches, projets, candidatures, raccourcis) appartiennent directement à un **utilisateur** : colonne `owner_id` (FK `users.id`).
- L'identifiant du propriétaire est toujours tiré du jeton JWT, **jamais** d'un paramètre envoyé par le client.
- Les endpoints n'ont pas de préfixe `/workspaces/{id}` : `GET /api/v1/tasks`, `GET /api/v1/projects`…

## Conséquences
- Modèle plus simple ; le contrat `WorkItem` expose `getOwnerId()` à la place de `getWorkspaceId()`.
- Les tests d'isolation portent sur deux utilisateurs : un élément d'un autre utilisateur répond 404.
- Ajouter des workspaces plus tard demandera une migration (`owner_id` → `workspace_id`), jugée acceptable.
