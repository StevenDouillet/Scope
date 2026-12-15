# ADR 0010 — Comptes par e-mail et mot de passe, inscription ouverte

- Statut : acceptée (14/12/2026)
- Complète l'[ADR 0004](0004-google-sso-jwt.md).

## Contexte
Jusqu'ici, seule la connexion Google existait, réservée aux adresses de la liste blanche `AUTH_ALLOWED_EMAILS`. Scope s'ouvre à d'autres personnes : il faut pouvoir créer un compte avec une adresse e-mail et un mot de passe, et le récupérer en cas d'oubli.

## Décision
- **Inscription ouverte** : la liste blanche est supprimée, pour Google comme pour l'e-mail.
- **Un compte par adresse** (stockée en minuscules). Google et mot de passe sont deux façons de se connecter au même compte : un compte Google est rattaché au compte e-mail de même adresse. Si cette adresse n'avait jamais été confirmée, le mot de passe est effacé, car il a pu être choisi par un tiers.
- **Confirmation obligatoire** : un compte créé par e-mail n'ouvre de session qu'après le clic sur le lien de confirmation, qui connecte directement.
- **Mots de passe** : au moins 10 caractères, au plus 72 octets (limite de BCrypt), sans règle de composition. Hachage BCrypt via l'encodeur délégant de Spring Security (préfixe `{bcrypt}`, algorithme remplaçable).
- **Liens envoyés par e-mail** (table `email_tokens`) : 256 bits aléatoires, seul le SHA-256 est stocké, usage unique. Confirmation valable 24 h, réinitialisation 1 h. Un nouveau lien invalide les précédents. Un seul e-mail de chaque type par minute et par compte.
- **Pas de fuite d'information** : inscription, renvoi de confirmation et mot de passe oublié répondent toujours 202. Une inscription sur une adresse déjà utilisée prévient son propriétaire par e-mail. La connexion répond « E-mail ou mot de passe incorrect » dans tous les cas d'échec, avec un temps de réponse identique pour une adresse inconnue.
- **Blocage** : 5 échecs consécutifs bloquent la connexion par mot de passe pendant 15 minutes ; une réinitialisation lève le blocage. Une réinitialisation ferme aussi toutes les sessions ouvertes.
- **Envoi des e-mails** : SMTP, synchrone, dans la requête (pas de file ni d'`@Async`, AGENTS.md). Un échec d'envoi annule l'opération (503). Textes en français et en anglais, selon la langue du compte. En local, Mailpit (docker-compose) reçoit les e-mails sans les distribuer.
- **Erreurs** : `ProblemDetail` avec un `type` stable (`urn:scope:problem:invalid-credentials`, `email-not-verified`, `account-locked`, `invalid-link`, `weak-password`, `mail-unavailable`) que l'interface traduit.
- **Réglage en base** (table `sign_in_settings`, migration V7, ajout du 15/12/2026) : les comptes par e-mail peuvent être fermés sans redéploiement. Fermés, toutes les routes ci-dessous répondent 403 `password-accounts-disabled` et l'interface ne propose que Google (`GET /api/v1/auth/options`). **Ils sont fermés au départ** : connexion Google seulement tant qu'aucun service SMTP n'est configuré. Pour les ouvrir : `UPDATE sign_in_settings SET password_accounts_enabled = TRUE, updated_at = now();`
- **« Se souvenir de moi »** (site) : décoché, le refresh token est gardé en `sessionStorage` et disparaît à la fermeture du navigateur. L'extension reste toujours connectée.

## Conséquences
- Nouvelles routes publiques : `POST /api/v1/auth/register`, `/login`, `/verify-email`, `/resend-verification`, `/forgot-password`, `/reset-password`.
- Nouvelles pages : inscription, mot de passe oublié, nouveau mot de passe, confirmation de l'adresse.
- Migration V6 : `users.google_subject` devient facultatif ; colonnes `password_hash`, `email_verified_at`, `failed_login_attempts`, `locked_until` ; table `email_tokens`.
- Nouvelles variables : `APP_PUBLIC_URL`, `MAIL_FROM`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`. `AUTH_ALLOWED_EMAILS` disparaît.
- La production a besoin d'un service d'envoi d'e-mails (SMTP authentifié, STARTTLS) et d'un domaine expéditeur configuré (SPF, DKIM).
- Inscription ouverte sans captcha : les envois sont limités par compte, mais pas les créations de comptes. À revoir si des inscriptions en masse apparaissent.
