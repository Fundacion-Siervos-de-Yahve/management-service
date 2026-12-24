#!/usr/bin/env bash
# Backups of the database and the receipt files. Runs inside the "backup" service of docker-compose.
#
#   backup.sh loop            one file per day, refreshed every hour while the computer is on
#   backup.sh once            a backup now
#   backup.sh load FILE       replaces the database with a backup (use scripts/restore.sh)
set -euo pipefail

BACKUPS=${BACKUPS:-/backups}
RECEIPTS=${RECEIPTS:-/receipts}
KEEP_DAYS=30
KEEP_MONTHS=12
EVERY_SECONDS=3600
RETRY_SECONDS=60

export MYSQL_PWD=$MYSQL_ROOT_PASSWORD

log() { echo "$(date '+%F %T') $*"; }

dump_database() {
    local target=$1
    mkdir -p "$BACKUPS/base"
    # Every step is checked by hand: "set -e" does nothing inside the "if" of the loop.
    # A dump cut in the middle must never look like a good backup.
    if mysqldump -h "$MYSQL_HOST" -uroot --single-transaction --routines --hex-blob "$MYSQL_DATABASE" | gzip > "$target.tmp" \
            && gzip -dc "$target.tmp" | tail -n 1 | grep -q "Dump completed"; then
        keep_if_much_bigger "$target" "$target.tmp"
        mv "$target.tmp" "$target"
    else
        rm -f "$target.tmp"
        return 1
    fi
}

# Data does not shrink by half on its own: if it did (deleted by mistake, a new empty database), the copy
# about to be replaced is kept apart.
keep_if_much_bigger() {
    local old=$1 new=$2
    if [[ -f $old ]] && (( $(stat -c %s "$new") * 2 < $(stat -c %s "$old") )); then
        cp "$old" "$BACKUPS/base/antes-de-reducirse-$(date +%F_%H%M%S).sql.gz"
        log "WARNING: the database is much smaller than before. The previous copy was kept apart"
    fi
}

# Receipts are only added: nothing is ever removed or overwritten in the copy.
copy_receipts() {
    shopt -s globstar nullglob
    local file target copied=0
    for file in "$RECEIPTS"/**/*; do
        [[ -f $file && $file != *.tmp ]] || continue
        target="$BACKUPS/comprobantes/${file#"$RECEIPTS"/}"
        [[ -e $target ]] && continue
        mkdir -p "$(dirname "$target")" && cp "$file" "$target.tmp" && mv "$target.tmp" "$target" || return 1
        copied=$((copied + 1))
    done
    log "Receipts copied: $copied"
}

# Keeps every backup of the last days and the first one of each recent month.
prune() {
    local oldest_day oldest_month file day month last_month=""
    oldest_day=$(date -d "$KEEP_DAYS days ago" +%F)
    oldest_month=$(date -d "$KEEP_MONTHS months ago" +%Y-%m)
    shopt -s nullglob
    for file in "$BACKUPS"/base/base-*.sql.gz; do
        day=${file##*/base-}
        day=${day%.sql.gz}
        month=${day%-*}
        if [[ $month != "$last_month" ]]; then
            last_month=$month
            [[ $month < $oldest_month ]] || continue
        fi
        if [[ $day < $oldest_day ]]; then
            rm -f "$file"
            log "Removed old backup ${file##*/}"
        fi
    done
}

backup() {
    local target="$BACKUPS/base/base-$(date +%F).sql.gz"
    # The database first: every receipt it names already exists when the files are copied.
    dump_database "$target" && log "Database saved in ${target##*/}" && copy_receipts && prune
}

case ${1:-loop} in
    loop)
        while true; do
            if backup; then
                sleep "$EVERY_SECONDS"
            else
                log "THE BACKUP FAILED, trying again soon"
                sleep "$RETRY_SECONDS"
            fi
        done
        ;;
    once)
        backup
        ;;
    safety)
        # What there is right now, kept apart before restoring; it is not pruned.
        dump_database "$BACKUPS/base/antes-de-restaurar-$(date +%F_%H%M%S).sql.gz"
        copy_receipts
        ;;
    load)
        file="$BACKUPS/base/${2:?backup file name}"
        gzip -t "$file"
        mysql -h "$MYSQL_HOST" -uroot -e "DROP DATABASE \`$MYSQL_DATABASE\`; CREATE DATABASE \`$MYSQL_DATABASE\`"
        gzip -dc "$file" | mysql -h "$MYSQL_HOST" -uroot "$MYSQL_DATABASE"
        # Only the receipts that are missing are put back.
        shopt -s globstar nullglob
        for saved in "$BACKUPS"/comprobantes/**/*; do
            [[ -f $saved && $saved != *.tmp ]] || continue
            target="$RECEIPTS/${saved#"$BACKUPS"/comprobantes/}"
            [[ -e $target ]] && continue
            mkdir -p "$(dirname "$target")"
            cp "$saved" "$target"
        done
        log "Restored ${file##*/}"
        ;;
    *)
        echo "Unknown order: $1" >&2
        exit 1
        ;;
esac
