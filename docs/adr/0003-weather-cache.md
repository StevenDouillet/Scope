# ADR 0003 — Exception au « zéro cache » : la météo

- Statut : acceptée (14/12/2026)

## Contexte
Le cahier des charges interdit tout cache applicatif. La page Nouvel onglet est pourtant ouverte très souvent et doit afficher la météo instantanément. Sans cache, chaque ouverture attendrait Open-Meteo et multiplierait les appels.

## Décision
- **Seule la météo** est mise en cache. Toutes les autres données (tâches, projets, candidatures, raccourcis, dashboard) sont lues directement depuis le backend, sans cache.
- Le cache reste **côté client** : dernier relevé (lieu + prévision + horodatage) en `localStorage` (site) ou `chrome.storage.local` (extension), affiché immédiatement puis rafraîchi s'il a plus de **20 minutes**.
- Côté backend : pas de Spring Cache, Caffeine ni Redis. Le endpoint `GET /api/v1/weather?lat=&lon=` appelle Open-Meteo à chaque requête.
- Le cache est isolé dans un composable unique (`useWeather`) et documenté comme l'exception.

## Conséquences
L'exclusion « TanStack Query / cache global » reste valable : il ne s'agit pas d'un mécanisme générique.
