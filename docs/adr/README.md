# Décisions d'architecture (ADR)

| N° | Décision | Statut |
|---|---|---|
| [0001](0001-no-workspaces.md) | Pas de notion de workspace | Acceptée |
| [0002](0002-job-search-domain.md) | Domaine « emploi » : module `jobsearch`, entité `JobApplication` | Acceptée |
| [0003](0003-weather-cache.md) | Exception au « zéro cache » : la météo | Acceptée |
| [0004](0004-google-sso-jwt.md) | Connexion Google SSO, jetons JWT émis par le backend | Acceptée |
| [0005](0005-web-and-extension-clients.md) | Un code Vue, deux cibles : site web et extension Nouvel onglet | Acceptée |
| [0006](0006-environments-and-secrets.md) | Environnements local / prod et gestion des secrets | Acceptée |
| [0007](0007-hosting-and-repository.md) | Hébergement VPS Docker, dépôt git distant avec CI/CD | Acceptée |
| [0008](0008-junit-jupiter-6.md) | JUnit Jupiter 6 (géré par Spring Boot 4) plutôt que JUnit 5 | Acceptée |
| [0009](0009-interface-languages.md) | Interface en français et en anglais, module de traduction maison | Acceptée |
| [0010](0010-email-password-accounts.md) | Comptes par e-mail et mot de passe, inscription ouverte | Acceptée |
| [0011](0011-module-activation.md) | Activation des modules par l'utilisateur | Acceptée |
| [0012](0012-files-in-postgresql.md) | Fichiers des utilisateurs dans PostgreSQL | Acceptée |
| [0013](0013-external-calendars.md) | Calendriers externes par lien iCal, en lecture seule | Acceptée |
| [0014](0014-enedis-through-conso-api.md) | Consommation électrique par Conso API | Acceptée |
| [0015](0015-interface-themes.md) | Thèmes de l'interface, choisis par utilisateur | Acceptée |

Format : contexte, décision, conséquences. Une décision remplacée n'est pas supprimée : son statut passe à « Remplacée par NNNN ».

## Conventions de nom

- Produit : **Scope**. Packages Java `com.scope.*`, artefact Gradle `scope-backend`, paquet npm `scope-frontend`, conteneurs `scope-*`, base PostgreSQL `scope`.
