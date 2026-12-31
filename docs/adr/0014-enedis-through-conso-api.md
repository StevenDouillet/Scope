# ADR 0014 — Consommation électrique par Conso API

- Statut : acceptée (31/12/2026)

## Contexte
Le module Énergie suit la consommation du logement, mesurée par le compteur Linky. Enedis ne donne pas d'accès direct à ses données pour un particulier : il faut un contrat d'entreprise. [Conso API](https://conso.boris.sh) est une passerelle bénévole et gratuite qui a ce contrat. Le titulaire du compteur y donne son accord et reçoit un jeton.

## Décision
- Les mesures viennent d'**Enedis par Conso API** : consommation quotidienne (tirée des index, la valeur la plus exacte), courbe de charge par demi-heure et puissance maximale quotidienne.
- L'utilisateur ne colle que son **jeton**, qui contient déjà le numéro du compteur. C'est un **secret** : l'API ne le renvoie jamais, il n'est pas journalisé, et seuls les quatre derniers chiffres du compteur sont affichés.
- Un compteur par utilisateur.
- Les mesures sont **enregistrées en base** (`energy_days`, `energy_loads`). Ce n'est pas un cache applicatif : c'est l'historique affiché, gardé même au-delà de ce qu'Enedis conserve.
- Les lectures sont **rares**, car Enedis publie une fois par jour et Conso API bloque les adresses trop insistantes. Le serveur lit à l'ouverture d'une page, une fois par jour à partir de 8 h, puis toutes les deux heures au plus tant que la veille manque. Après un refus ou un blocage, il attend le lendemain. Pas de tâche planifiée.
- Les séries de mesures passent par **JDBC** et non JPA, pour écrire par lots des lignes qui existent peut-être déjà.
- Le serveur calcule totaux, comparaisons et coûts. Un jour va de minuit à minuit, heure de Paris.

## Estimation du coût
Le coût applique le tarif saisi à toute la période, abonnement compris au prorata des jours connus. En heures creuses, la courbe de charge donne la répartition ; un jour sans courbe prend la répartition moyenne de la période.

## Indices sur les usages
Le compteur ne mesure qu'un total. Reconnaître un appareil demanderait des mesures à la seconde ou des prises connectées. Scope décrit donc des comportements, sans nommer d'appareil :
- **consommation permanente** : la puissance dépassée 90 % du temps ;
- **gros appareils** : les demi-heures à plus de 1 kW au-dessus de la consommation permanente ;
- **habitudes** : une même demi-heure au-dessus de ce seuil au moins 7 jours sur 10, sur 5 jours ou plus.

Une moyenne par demi-heure efface les usages brefs : une bouilloire n'apparaît pas comme un gros appareil.

## Conséquences
- Les données ont au moins un jour de retard. Un suivi en temps réel demanderait un module branché sur le compteur (LiXee, par exemple) ; ce serait une autre source pour les mêmes tables.
- Le détail par demi-heure n'existe que si la collecte de la consommation horaire est activée sur le compte Enedis.
- Le module dépend d'un service bénévole. S'il s'arrête, l'historique reste.
- L'autorisation expire au bout de trois ans environ ; la page affiche la date.
- Un seul tarif à la fois : une hausse de prix s'applique aussi au passé. Tempo n'est pas géré.
- Le jeton est dans les sauvegardes de la base.
