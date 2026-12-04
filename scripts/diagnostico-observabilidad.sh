#!/usr/bin/env bash
# Diagnóstico rápido de SIGSU. Uso:
#   ./scripts/diagnostico-observabilidad.sh
#   SIGSU_URL=http://localhost:8080 SIGSU_TOKEN=<jwt-admin> ./scripts/diagnostico-observabilidad.sh
set -euo pipefail

BASE_URL="${SIGSU_URL:-http://localhost:8080}"
TOKEN="${SIGSU_TOKEN:-}"

echo "== Salud =="
curl -sS "$BASE_URL/actuator/health" | jq . 2>/dev/null || curl -sS "$BASE_URL/actuator/health"

echo
echo "== Métricas de negocio y recursos =="
curl -sS "$BASE_URL/actuator/prometheus" \
  | grep -E '^(sigsu_|hikaricp_|jvm_memory_used_bytes|process_cpu_usage)' \
  | head -40 || true

if [[ -n "$TOKEN" ]]; then
  echo
  echo "== Endpoint de métricas HTTP (requiere rol ADMINISTRADOR) =="
  curl -sS -H "Authorization: Bearer $TOKEN" \
    "$BASE_URL/actuator/metrics/http.server.requests" | jq . 2>/dev/null || true

  echo
  echo "== Loggers de la aplicación =="
  curl -sS -H "Authorization: Bearer $TOKEN" \
    "$BASE_URL/actuator/loggers" \
    | jq '.loggers | with_entries(select(.key | startswith("com.sigsu")))' 2>/dev/null || true
fi

if [[ -f logs/sigsu-backend.json ]]; then
  echo
  echo "== Últimos WARN/ERROR estructurados =="
  tail -n 500 logs/sigsu-backend.json \
    | jq -c 'select(.log.level == "ERROR" or .log.level == "WARN")' \
    | tail -n 20 || true

  echo
  echo "== Peticiones más lentas (por durationMs) =="
  tail -n 1000 logs/sigsu-backend.json \
    | jq -r 'select(.durationMs != null) | [.durationMs, .httpMethod, .httpPath, .httpStatus, (.requestId // "-")] | @tsv' \
    | sort -rn | head -10 || true
fi
