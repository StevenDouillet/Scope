#!/usr/bin/env sh
# Génère la paire RSA qui signe les jetons d'accès de Scope (ADR 0004 / 0006)
# et affiche les deux lignes à coller dans .env.prod (format sur une ligne, \n littéraux).
# Usage : ./infrastructure/scripts/generate-jwt-keys.sh
# Ne jamais versionner la clé privée.
set -eu

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$TMP/private.pem" 2>/dev/null
openssl pkey -in "$TMP/private.pem" -pubout -out "$TMP/public.pem"

one_line() {
  awk 'BEGIN { ORS = "\\n" } { print }' "$1"
}

# printf et non echo : le echo de dash (sh sur Debian/Ubuntu) changerait les \n en retours à la ligne.
printf 'JWT_PRIVATE_KEY="%s"\n' "$(one_line "$TMP/private.pem")"
printf 'JWT_PUBLIC_KEY="%s"\n' "$(one_line "$TMP/public.pem")"
