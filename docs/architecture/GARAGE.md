# Module « Mon Garage »

> Décisions liées : [ADR 0011](../adr/0011-module-activation.md) (activation des modules), [ADR 0012](../adr/0012-files-in-postgresql.md) (fichiers).

Toute la logique automobile est dans le module `garage`. Il dépend des modules génériques `identity`, `files` et `shared` ; aucun module ne dépend de lui.

## Principe : une saisie, plusieurs vues

| Vue | D'où elle vient |
|---|---|
| Dépenses | dépenses saisies, coût des entretiens, coût des améliorations réalisées, prix d'achat |
| Historique | achat, relevés de kilométrage, entretiens, améliorations, dépenses, documents, vente |
| Alertes et statut | échéances et documents, comparés à la date et au kilométrage |

Ces vues sont **calculées à la lecture**, jamais recopiées : rien ne peut être compté deux fois ni se désynchroniser. Une dépense issue d'un entretien se modifie dans l'entretien.

## Règles

- **Suivis par véhicule** : l'usage (route, circuit, mixte, collection, projet) propose des suivis, modifiables un par un. Un suivi désactivé est masqué et ne produit aucune alerte ; une voiture de circuit n'a donc ni assurance ni contrôle technique à surveiller.
- **Échéance** : un délai en mois ou des kilomètres, ou une date et un kilométrage fixes. Le premier critère atteint déclenche l'alerte.
- **Anticipation** : réglable par échéance ; par défaut, 30 jours ou 1 000 km.
- **Entretien qui répond à une échéance** : dans la même transaction, l'entretien est enregistré, le kilométrage avance, et l'échéance est recalculée si elle est récurrente, close sinon.
- **Report** : masque l'alerte jusqu'à une date sans changer l'échéance.
- **Document** : pour la carte grise, l'assurance et le contrôle technique, seul le plus récent alerte sur son expiration ; les autres documents alertent chacun pour soi.
- **Vendu ou archivé** : plus aucune alerte.
- **Photo** : une seule par véhicule, pour le bandeau et la carte ; en choisir une autre supprime la précédente.
- **Dépenses et améliorations** : consultées véhicule par véhicule ; la page Mon Garage ne montre ni liste ni total commun.
- **Montants** : le prix d'achat est toujours compté à part ; le coût au kilomètre porte sur toutes les autres dépenses depuis l'achat.

## Prévu ensuite (V2)

Suivi de la valeur, statistiques avancées, export PDF, comparaison détaillée du coût de possession.
