#!/bin/sh
set -eu
app_root=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
config_file="$app_root/.local.env"
if [ -f "$config_file" ]; then
    while IFS= read -r line || [ -n "$line" ]; do
        line=$(printf '%s' "$line" | tr -d '\r')
        case "$line" in
            DB_URL=*|DB_USERNAME=*|DB_PASSWORD=*) export "$line" ;;
        esac
    done < "$config_file"
fi
export CV_STORAGE_DIR="$app_root/storage/cvs"
cd "$app_root/backend"
case "${1:-}" in
    --demo) sh ./mvnw spring-boot:run -Dspring-boot.run.profiles=demo ;;
    --unit-tests) sh ./mvnw test ;;
    --verify) export DB_URL='jdbc:mysql://127.0.0.1:3306/recruitment_platform_test?connectionTimeZone=UTC'; sh ./mvnw verify -Pmysql-it ;;
    '') sh ./mvnw spring-boot:run ;;
    *) printf '%s\n' 'Usage: sh run_backend.sh [--demo|--unit-tests|--verify]' >&2; exit 2 ;;
esac
