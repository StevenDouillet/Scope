# Configurer la connexion Google

Scope se connecte avec un compte Google (ADR 0004). Le client obtient un **ID token** sur la page de connexion de Google, le backend le vérifie puis délivre ses propres jetons. Aucune API Google n'est appelée au nom de l'utilisateur : seule l'identité (`openid email profile`) est demandée.

## 1. Créer le client OAuth (une fois)

Dans [Google Cloud Console](https://console.cloud.google.com/) :

1. Créer (ou choisir) un projet, par exemple « Scope ».
2. **API et services → Écran de consentement OAuth** : type *Externe*, nom « Scope », adresse d'assistance. Laisser l'application **en mode Test** et ajouter son adresse Gmail dans *Utilisateurs test* (suffisant pour un usage personnel, aucune validation Google nécessaire).
3. **Identifiants → Créer des identifiants → ID client OAuth**, type **Application Web**.
   - *Origines JavaScript autorisées* :
     - `http://localhost:5173` (développement)
     - `https://<domaine>` (production)
   - *URI de redirection autorisés* :
     - `http://localhost:5173/` (site en développement)
     - `https://<domaine>/` (site en production)
     - `https://bfpfnohmenamiidjnhlagnbcpfifkppm.chromiumapp.org/` (extension Chrome ; l'identifiant est fixé par la clé du manifeste)
4. Copier l'**ID client** (`….apps.googleusercontent.com`). Aucun secret client n'est nécessaire : le flux `id_token` n'en utilise pas.

Le même ID client sert au site et à l'extension.

## 2. Renseigner les variables

| Variable | Où | Valeur |
|---|---|---|
| `VITE_GOOGLE_CLIENT_ID` | `frontend/.env.local` (dev), build du frontend (prod) | l'ID client — public, il finit dans le bundle |
| `GOOGLE_CLIENT_IDS` | backend | le même ID client (liste séparée par des virgules si besoin) |
| `AUTH_ALLOWED_EMAILS` | backend | les adresses autorisées, séparées par des virgules. Vide = personne ne peut se connecter |
| `JWT_PRIVATE_KEY` / `JWT_PUBLIC_KEY` | backend, prod uniquement | sortie de `./infrastructure/scripts/generate-jwt-keys.sh` |

En développement (profil `dev`), si les clés JWT sont absentes, une paire éphémère est générée au démarrage : les sessions sont alors perdues à chaque redémarrage du backend, ce qui est sans conséquence en local.

Exemple de lancement local :

```bash
docker compose up -d postgres
cd backend && GOOGLE_CLIENT_IDS=<id> AUTH_ALLOWED_EMAILS=<adresse> ./gradlew bootRun --args='--spring.profiles.active=dev'
cd frontend && echo "VITE_GOOGLE_CLIENT_ID=<id>" > .env.local && npm run dev
```

## 3. Ce qui est vérifié

Côté backend, à chaque connexion :

- signature de l'ID token avec les clés publiques de Google ;
- émetteur `accounts.google.com`, audience parmi `GOOGLE_CLIENT_IDS`, dates de validité ;
- `email_verified = true` ;
- `nonce` identique à celui généré par le client avant la redirection (anti-rejeu) ;
- adresse présente dans `AUTH_ALLOWED_EMAILS` (sinon 403 « Compte non autorisé »).

Côté client, le paramètre `state` est comparé à celui mémorisé avant la redirection (anti-CSRF).

## 4. Jetons de Scope

| Jeton | Durée | Stockage côté client |
|---|---|---|
| Accès (JWT RS256) | 15 min | mémoire uniquement |
| Refresh (opaque, usage unique) | 30 jours | `localStorage` (site) ou `chrome.storage.local` (extension) |

Le backend ne conserve que l'empreinte SHA-256 des refresh tokens. Chaque renouvellement invalide l'ancien jeton ; si un jeton déjà utilisé est présenté, toutes les sessions de l'utilisateur sont fermées.
