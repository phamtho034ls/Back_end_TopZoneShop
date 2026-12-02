#!/usr/bin/env bash
# Dump the topzone DB to deploy/backups/topzone-YYYYmmdd-HHMM.sql.gz, keep 14 days.
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p backups
out="backups/topzone-$(date +%Y%m%d-%H%M).sql.gz"
docker compose -f compose.prod.yml --env-file .env exec -T mysql \
  sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --no-tablespaces topzone' \
  | gzip > "$out"
[ -s "$out" ] || { rm -f "$out"; echo "backup failed" >&2; exit 1; }
find backups -name 'topzone-*.sql.gz' -mtime +14 -delete
echo "$out"
