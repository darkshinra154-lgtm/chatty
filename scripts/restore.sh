#!/usr/bin/env sh
set -eu
FILE="${1:?Usage: ./scripts/restore.sh <backup.sql.gz>}"
gunzip -c "$FILE" | psql "${DATABASE_URL:?Set DATABASE_URL}"
echo "Restore complete from $FILE"
