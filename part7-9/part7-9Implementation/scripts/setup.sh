#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
if [ -f .env ]; then echo '.env already exists; secrets preserved.'; exit 0; fi
command -v openssl >/dev/null
umask 077
{
 printf 'APP_PORT=4300\nDEMO_DATA=true\nRABBIT_USERNAME=recruitment\n'
 for key in MYSQL_ROOT_PASSWORD RECRUITMENT_DB_PASSWORD NOTIFICATION_DB_PASSWORD RABBIT_PASSWORD INTERNAL_SECRET; do
  printf '%s=%s\n' "$key" "$(openssl rand -hex 24)"
 done
} > .env
echo 'Local secrets created. Run docker compose up --build -d --wait.'
