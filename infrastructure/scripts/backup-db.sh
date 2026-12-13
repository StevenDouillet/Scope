#!/usr/bin/env sh
# Sauvegarde la base PostgreSQL de production dans ./backups/scope-AAAAMMJJ-HHMMSS.sql.gz
# et ne garde que les 14 sauvegardes les plus récentes.
# Usage (sur le VPS, depuis la racine du dépôt) : ./infrastructure/scripts/backup-db.sh
set -eu

COMPOSE="docker compose -f docker-compose.prod.yml --env-file .env.prod"
BACKUP_DIR="${BACKUP_DIR:-./backups}"
KEEP="${KEEP:-14}"

mkdir -p "$BACKUP_DIR"
FILE="$BACKUP_DIR/scope-$(date +%Y%m%d-%H%M%S).sql.gz"

# pg_dump au format SQL clair, compressé ; les identifiants viennent du conteneur.
$COMPOSE exec -T postgres sh -c 'pg_dump --clean --if-exists -U "$POSTGRES_USER" "$POSTGRES_DB"' | gzip > "$FILE"
echo "Sauvegarde écrite : $FILE"

# Rotation : supprime les plus anciennes au-delà de $KEEP.
ls -1t "$BACKUP_DIR"/scope-*.sql.gz | tail -n +"$((KEEP + 1))" | xargs -r rm --
