#!/bin/sh
set -eu
cd -- "$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
if ! command -v docker >/dev/null 2>&1; then
    printf '%s\n' 'Install Docker Desktop and start it before running this script.' >&2
    exit 1
fi
if [ ! -f .env ]; then
    umask 077
    root_password=$(openssl rand -hex 32)
    app_password=$(openssl rand -hex 32)
    printf 'MYSQL_ROOT_PASSWORD=%s\nDB_PASSWORD=%s\nWEB_PORT=4200\n' "$root_password" "$app_password" > .env
fi
docker compose up --build --detach --wait --wait-timeout 300
printf '%s\n' 'Open http://127.0.0.1:4200 (or WEB_PORT from .env).'
