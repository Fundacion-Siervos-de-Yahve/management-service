#!/usr/bin/env bash
# Puts a backup back:  ./scripts/restore.sh base-2026-12-23.sql.gz
# The current data is saved first, in the same folder, as antes-de-restaurar-*.sql.gz
set -euo pipefail
cd "$(dirname "$0")/.."

file=$(basename "${1:?Say which backup, for example: ./scripts/restore.sh base-2026-12-23.sql.gz}")
backup() { docker compose run --rm --no-deps backup "$@"; }

read -r -p "Everything in the system will be replaced by $file. Type SI to continue: " answer
[[ $answer == SI ]] || { echo "Nothing was changed."; exit 1; }

docker compose up -d --wait mysql
backup safety
# The application must not write while the database is replaced.
running=$(docker compose --profile full ps --status running --services | grep -x backend || true)
docker compose --profile full stop backend backup
backup load "$file"
docker compose up -d backup
[[ -z $running ]] || docker compose --profile full up -d backend
echo "Done."
