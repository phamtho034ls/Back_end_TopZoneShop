#!/usr/bin/env bash
# Dump the topzone DB to deploy/backups/topzone-YYYYmmdd-HHMM.sql.gz, keep 14 days.
set -euo pipefail
umask 077 # dumps hold customer data and password hashes
cd "$(dirname "$0")"
mkdir -p backups
out="backups/topzone-$(date +%Y%m%d-%H%M).sql.gz"
tmp="$out.tmp"
# A failed or interrupted dump never leaves a file that looks like a good backup.
trap 'rm -f "$tmp"' EXIT
docker compose -f compose.prod.yml --env-file .env exec -T mysql \
  sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --no-tablespaces topzone' \
  | gzip > "$tmp" || { echo "backup failed" >&2; exit 1; }
mv "$tmp" "$out"
find backups -name 'topzone-*.sql.gz' -mtime +14 -delete
echo "$out"
