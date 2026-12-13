#!/usr/bin/env sh
# Restaure une sauvegarde produite par backup-db.sh. ÉCRASE les données actuelles.
# Usage : ./infrastructure/scripts/restore-db.sh backups/scope-20261214-030000.sql.gz
set -eu

FILE="${1:?Indique le fichier de sauvegarde à restaurer}"
COMPOSE="docker compose -f docker-compose.prod.yml --env-file .env.prod"

printf 'Restaurer %s et remplacer les données actuelles ? Tape "oui" : ' "$FILE"
read -r ANSWER
[ "$ANSWER" = "oui" ] || { echo "Annulé."; exit 1; }

# Le backend est arrêté pendant la restauration pour éviter les écritures concurrentes.
$COMPOSE stop backend
gunzip -c "$FILE" | $COMPOSE exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" "$POSTGRES_DB"'
$COMPOSE start backend
echo "Restauration terminée."
