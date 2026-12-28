# ADR 0012 — Fichiers des utilisateurs dans PostgreSQL

- Statut : acceptée (27/12/2026)

## Contexte
Le garage a besoin de photos, de factures et de documents (images et PDF). Aucun stockage de fichiers n'existait. L'application tourne sur un seul VPS, avec une sauvegarde qui ne couvre que la base.

## Décision
- Les fichiers sont stockés **dans PostgreSQL** (table `stored_files`, colonne `BYTEA`), par le module générique `files`, réutilisable par les autres modules.
- **Formats** : PDF, PNG, JPEG et WebP, reconnus par leur contenu et non par leur nom.
- **Limites** : 15 Mo par fichier, 500 Mo par utilisateur.
- L'interface réduit les photos à 1600 px et les convertit en JPEG avant l'envoi, ce qui retire aussi leurs métadonnées (position GPS comprise).
- Un fichier n'est lisible que par son propriétaire, avec le jeton de session : il n'a pas d'adresse publique.

## Pourquoi pas un dossier ou un stockage objet
- Un dossier demanderait une seconde sauvegarde, cohérente avec la base.
- Un stockage objet ajouterait un service, des clés et un coût, pour quelques centaines de fichiers.

## Conséquences
- Les sauvegardes contiennent les fichiers : leur taille augmente d'autant.
- Si le volume devenait gênant, seul le module `files` serait à changer.
- Nouvelles routes : `POST /api/v1/files`, `GET /api/v1/files/{id}/content`.
