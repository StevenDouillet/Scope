# Déploiement, sauvegarde et restauration

> Le VPS n'existe pas encore (ADR 0007). Cette procédure décrit la cible ; elle sera validée lors de la première mise en ligne.

## 1. Préparer le serveur (une fois)

1. VPS Linux avec Docker Engine et le plugin Compose.
2. Un nom de domaine dont l'enregistrement DNS `A` pointe vers le VPS (Caddy en a besoin pour obtenir le certificat HTTPS).
3. Pare-feu : seuls les ports 22, 80 et 443 sont ouverts. PostgreSQL n'est **jamais** exposé.
4. Cloner le dépôt, puis créer `.env.prod` à partir de `.env.example` :
   - `SPRING_PROFILES_ACTIVE=prod` ;
   - un `POSTGRES_PASSWORD` long et aléatoire ;
   - `PUBLIC_DOMAIN` = le domaine ;
   - `CORS_ALLOWED_ORIGINS=https://<domaine>,chrome-extension://bfpfnohmenamiidjnhlagnbcpfifkppm` ;
   - `GOOGLE_CLIENT_IDS` et `VITE_GOOGLE_CLIENT_ID` (voir [google-sign-in.md](google-sign-in.md)) ;
   - `APP_PUBLIC_URL=https://<domaine>`, `MAIL_FROM` et les accès SMTP (tant que les comptes par e-mail sont fermés — table `sign_in_settings`, ADR 0010 — aucun e-mail ne part et des valeurs factices suffisent) `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD` d'un service d'envoi d'e-mails (ADR 0010). L'adresse de `MAIL_FROM` doit appartenir à un domaine autorisé chez ce service (SPF et DKIM configurés), sinon les e-mails finissent en indésirables ;
   - `JWT_PRIVATE_KEY` et `JWT_PUBLIC_KEY`, générées par `./infrastructure/scripts/generate-jwt-keys.sh`.
5. `chmod 600 .env.prod`.

## 2. Déployer / mettre à jour

```bash
git pull
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
curl -fsS https://<domaine>/api/v1/health      # attendu : {"status":"UP","database":"UP"}
```

Les migrations Flyway s'appliquent automatiquement au démarrage du backend. **Faire une sauvegarde avant chaque mise à jour** qui contient une nouvelle migration.

## 3. Revenir en arrière

```bash
./infrastructure/scripts/backup-db.sh          # état actuel, par précaution
git checkout <version précédente>
./infrastructure/scripts/restore-db.sh backups/<sauvegarde d'avant la mise à jour>.sql.gz
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

Une migration Flyway ne se défait pas toute seule : c'est la restauration de la sauvegarde prise avant la mise à jour qui ramène le schéma.

## 4. Sauvegardes

- `infrastructure/scripts/backup-db.sh` : `pg_dump` compressé dans `backups/`, 14 dernières conservées.
- Planification quotidienne (crontab du VPS) :

  ```cron
  0 3 * * * cd /opt/scope && ./infrastructure/scripts/backup-db.sh >> backups/backup.log 2>&1
  ```

- Copier régulièrement `backups/` **hors du VPS** (une sauvegarde sur la même machine ne protège pas d'une perte du serveur).
- Tester une restauration au moins une fois par trimestre sur une copie.

## 5. Journaux

```bash
docker compose -f docker-compose.prod.yml logs -f backend
docker compose -f docker-compose.prod.yml logs -f caddy
```

Aucun jeton, mot de passe ou clé n'est journalisé.
