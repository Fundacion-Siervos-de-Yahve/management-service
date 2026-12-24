#!/bin/sh
# The receipts folder comes from the computer and may belong to another user (Docker creates it as root):
# give it to the application and then run it without root.
set -e
chown -R app:app "${RECEIPTS_DIR:-/data/receipts}" || echo "Could not take over the receipts folder"
exec su-exec app java -jar application.jar
