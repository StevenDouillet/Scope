# ADR 0013 — Calendriers externes par lien iCal, en lecture seule

- Statut : acceptée (31/12/2026)

## Contexte
Le module Calendrier réunit plusieurs agendas, d'abord Google et iPhone (iCloud). Google propose une API OAuth ; Apple n'en a pas, seulement CalDAV avec un mot de passe d'application. Tous deux proposent en revanche un lien iCal (RFC 5545) par calendrier.

## Décision
- Chaque calendrier est suivi par son **lien iCal**, en **lecture seule**. Tout service qui fournit un tel lien fonctionne, sans code propre à Google ou à Apple.
- **Aucun mot de passe** ni jeton d'un autre service n'est conservé.
- Le lien est un **secret** : il suffit pour lire l'agenda. L'API ne le renvoie jamais et il n'est pas journalisé. Il se remplace, il ne se modifie pas.
- La dernière version lue est **enregistrée en base** (`calendar_feeds`). Ce n'est pas un cache applicatif : c'est la donnée affichée, gardée quand la source ne répond plus.
- Le serveur relit un calendrier **à l'ouverture d'une page** si sa dernière lecture a plus de 15 minutes, ou à la demande (30 secondes au moins entre deux lectures). Pas de tâche planifiée.
- Les répétitions, exceptions et fuseaux sont calculés par la bibliothèque **biweekly**, côté serveur. Les écrire nous-mêmes serait long et source d'erreurs.

## Sécurité
Le serveur ouvre une adresse fournie par l'utilisateur. Pour qu'elle ne serve pas à atteindre le réseau interne :
- HTTPS sur le port standard seulement, sans identifiants dans l'adresse ;
- adresses IP publiques seulement ;
- chaque redirection est contrôlée de la même façon, trois au plus ;
- 15 secondes et 10 Mo au plus, et le contenu doit être un calendrier.

Limites : 20 calendriers par utilisateur, 400 jours par lecture. Le nom est résolu une fois au contrôle puis une fois à la connexion ; un DNS malveillant pourrait changer de réponse entre les deux. Le risque est accepté : seul le contenu d'un vrai calendrier, servi en HTTPS avec un certificat valide, serait lisible.

## Conséquences
- Aucun événement ne peut être créé ou modifié depuis Scope.
- Google met lui-même du temps à actualiser son lien iCal : une modification peut n'apparaître qu'après plusieurs heures.
- Sur iCloud, il faut rendre le calendrier « public » : toute personne qui a le lien peut le lire. L'interface le signale.
- Les liens et les événements sont dans les sauvegardes de la base.
