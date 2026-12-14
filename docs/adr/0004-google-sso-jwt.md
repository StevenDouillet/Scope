# ADR 0004 — Connexion Google SSO, jetons JWT émis par le backend

- Statut : acceptée (14/12/2026), complétée par l'[ADR 0010](0010-email-password-accounts.md) (comptes par e-mail, fin de la liste blanche)

## Contexte
Il faut authentifier trois clients (site, extension Chrome, futur mobile) sur la même API, sans protocole maison et sans gérer de mots de passe. L'utilisateur veut se connecter avec son compte Google.

## Décision
1. **Google est le fournisseur d'identité (OpenID Connect).** Chaque client obtient un *ID token* Google avec l'outil natif de sa plateforme :
   - site : Google Identity Services ;
   - extension : `chrome.identity.launchWebAuthFlow` ;
   - mobile (plus tard) : le SDK Google Sign-In natif.
2. Le client l'envoie à `POST /api/v1/auth/google`. Le backend vérifie la signature (clés publiques Google), l'émetteur, l'audience (les client IDs autorisés) et l'expiration, puis crée le compte ou le retrouve. ~~Liste blanche `AUTH_ALLOWED_EMAILS`~~ : retirée par l'ADR 0010, tout compte Google peut se connecter.
3. Le backend émet **ses propres jetons** :
   - *access token* JWT signé (RS256), durée **15 min**, envoyé en `Authorization: Bearer` ;
   - *refresh token* opaque, durée **30 jours**, stocké **haché** en base (table `refresh_tokens`), à usage unique (rotation), révocable via `POST /api/v1/auth/logout`.
4. Toutes les autres routes sont protégées par Spring Security en mode **OAuth2 Resource Server** qui valide nos JWT.
5. Pas de cookies d'authentification → pas de CSRF ; CORS limité aux origines connues (domaine du site, `chrome-extension://<id fixe>`, `http://localhost:5173` en local).

## Conséquences
- Même mécanisme pour les trois clients ; le mobile n'impose rien au backend.
- Les jetons Google ne servent qu'une fois, à la connexion.
- Stockage côté client : access token en mémoire ; refresh token en `chrome.storage.local` (extension) ou `localStorage` (site). Risque XSS accepté pour un usage personnel, limité par une CSP stricte.
- Secrets requis : `GOOGLE_CLIENT_IDS`, `JWT_PRIVATE_KEY` / `JWT_PUBLIC_KEY` (voir ADR 0006).
