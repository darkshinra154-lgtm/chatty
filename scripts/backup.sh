#!/usr/bin/env sh
set -eu
BACKUP_DIR="${BACKUP_DIR:-./backups}"
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"
mkdir -p "$BACKUP_DIR"
pg_dump "${DATABASE_URL:?Set DATABASE_URL}" | gzip > "$BACKUP_DIR/digitalchat_${TIMESTAMP}.sql.gz"
echo "Backup created: $BACKUP_DIR/digitalchat_${TIMESTAMP}.sql.gz"
