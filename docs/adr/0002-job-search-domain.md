# ADR 0002 — Domaine « emploi » : module `jobsearch`, entité `JobApplication`

- Statut : acceptée (14/12/2026)

## Contexte
Le cahier des charges proposait `Employment`. Or la fonctionnalité suit une **recherche d'emploi** : des candidatures (entreprise, poste, lien, étapes, relance à 7 jours). « Employment » désigne un poste occupé.

## Décision
- Module Spring Modulith : `jobsearch` (package `com.scope.jobsearch`). On retient l'anglais idiomatique *job search* plutôt que *job research*.
- Entité et DTO : `JobApplication`, statut `JobApplicationStatus` (`WISHLIST`, `APPLIED`, `INTERVIEW`, `OFFER`, `REJECTED`).
- Endpoint : `/api/v1/job-applications`, statistiques : `/api/v1/job-applications/stats`.
- Type commun : `WorkItemType.JOB_APPLICATION` ; handler : `JobApplicationWorkItemHandler`.
- Front : `features/jobsearch/`. Libellés visibles inchangés (« Emploi », « À postuler »…).

## Conséquences
Le module peut accueillir plus tard d'autres notions de la recherche d'emploi (entreprises suivies, contacts) sans être renommé.
