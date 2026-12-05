#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
mkdir -p zap

trap 'docker compose -f docker-compose.dast.yml down -v >/dev/null 2>&1 || true' EXIT

docker compose -f docker-compose.dast.yml down -v >/dev/null 2>&1 || true
docker compose -f docker-compose.dast.yml up -d --build mysql app
docker compose -f docker-compose.dast.yml run --rm wait
docker compose -f docker-compose.dast.yml run --rm seed

docker compose -f docker-compose.dast.yml run --rm --no-deps zap-baseline
docker compose -f docker-compose.dast.yml run --rm --no-deps auth
docker compose -f docker-compose.dast.yml run --rm --no-deps zap-auth
docker compose -f docker-compose.dast.yml run --rm --no-deps auth-solicitante
docker compose -f docker-compose.dast.yml run --rm --no-deps zap-auth-solicitante

echo "Reportes en $(pwd)/zap"
