#!/bin/sh
# Esegue i test E2E su uno stack Docker separato (progetto "sidequest-e2e", porta 8082) con un
# database nuovo, che viene cancellato alla fine: i dati di test non finiscono nel database della demo.
set -u
COMPOSE="$(dirname "$0")/../docker-compose.yml"
export FRONTEND_PORT=8082
docker compose -f "$COMPOSE" -p sidequest-e2e up -d --build --wait frontend || exit 1
docker compose -f "$COMPOSE" -p sidequest-e2e --profile e2e run --rm e2e
code=$?
docker compose -f "$COMPOSE" -p sidequest-e2e --profile e2e down -v
exit $code
