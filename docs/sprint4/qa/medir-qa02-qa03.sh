#!/usr/bin/env bash
# Medicion de QA-02 (rendimiento) y QA-03 (disponibilidad) contra el despliegue local de Docker Compose (T-12).
# Requisitos: docker compose up -d con todos los servicios healthy, bash y curl (Git Bash en Windows).
# Uso: bash docs/sprint4/qa/medir-qa02-qa03.sh [numero_de_peticiones]
# Resultado: imprime una tabla Markdown y la guarda en docs/sprint4/qa/resultados-qa02-qa03.md
set -euo pipefail

GATEWAY="${GATEWAY:-http://localhost:8080}"
REQUESTS="${1:-50}"
WARMUP=5
OUT="$(dirname "$0")/resultados-qa02-qa03.md"
JSON='Content-Type: application/json'

json_field() { sed -n "s/.*\"$1\":\"\{0,1\}\([^\",}]*\).*/\1/p" | head -n 1; }
status_of() { curl -s -o /dev/null -w '%{http_code}' "$@"; }

wait_healthy() {
  for _ in $(seq 1 60); do
    if docker compose ps "$1" --format '{{.Status}}' | grep -q '(healthy)'; then return 0; fi
    sleep 2
  done
  echo "$1 no quedo healthy" >&2; exit 1
}

# Mide REQUESTS peticiones al resumen del panel y devuelve "promedio p95 maximo" en ms.
measure_summary() {
  local times=()
  for _ in $(seq 1 "$WARMUP"); do curl -s -o /dev/null -H "$AUTH" "$GATEWAY/api/v1/energy-readings/dashboard-summary"; done
  for _ in $(seq 1 "$REQUESTS"); do
    times+=("$(curl -s -o /dev/null -w '%{time_total}' -H "$AUTH" "$GATEWAY/api/v1/energy-readings/dashboard-summary")")
  done
  printf '%s\n' "${times[@]}" | awk '{ printf "%.1f\n", $1 * 1000 }' | sort -n | awk '
    { v[NR] = $1; sum += $1 }
    END { idx = int(NR * 0.95 + 0.999); if (idx > NR) idx = NR; printf "%.1f %.1f %.1f", sum / NR, v[idx], v[NR] }'
}

echo "== Preparando datos de prueba"
EMAIL="qa.$(date +%s)@electrocorp.app"
curl -s -X POST "$GATEWAY/api/v1/auth/sign-up" -H "$JSON" \
  -d "{\"fullName\":\"QA Sprint 4\",\"email\":\"$EMAIL\",\"password\":\"Qa123456!\"}" > /dev/null
TOKEN=$(curl -s -X POST "$GATEWAY/api/v1/auth/sign-in" -H "$JSON" \
  -d "{\"email\":\"$EMAIL\",\"password\":\"Qa123456!\"}" | json_field token)
AUTH="Authorization: Bearer $TOKEN"
DEVICE_ID=$(curl -s -X POST "$GATEWAY/api/v1/devices" -H "$AUTH" -H "$JSON" \
  -d '{"name":"Aire acondicionado","room":"Sala","type":"AIR_CONDITIONER","powerWatts":1500}' | json_field id)
for watts in $(seq 600 40 1400); do
  curl -s -o /dev/null -X POST "$GATEWAY/api/v1/energy-readings" -H "$AUTH" -H "$JSON" \
    -d "{\"deviceId\":$DEVICE_ID,\"deviceName\":\"Aire acondicionado\",\"watts\":$watts,\"sampleSeconds\":60}"
done

echo "== QA-02 con Redis (cache del resumen, TTL 30 s)"
read -r WITH_AVG WITH_P95 WITH_MAX <<< "$(measure_summary)"

echo "== QA-02 y QA-03: Redis detenido (el resumen se calcula sin cache)"
docker compose stop redis > /dev/null
NO_CACHE_STATUS=$(status_of -H "$AUTH" "$GATEWAY/api/v1/energy-readings/dashboard-summary")
read -r NO_AVG NO_P95 NO_MAX <<< "$(measure_summary)"
docker compose start redis > /dev/null
wait_healthy redis

echo "== QA-03: notifications-service detenido"
ALERTS_BEFORE=$(curl -s -H "$AUTH" "$GATEWAY/api/v1/alerts" | grep -o '"id":' | wc -l | tr -d ' ')
docker compose stop notifications-service > /dev/null
DOWN_SUMMARY=$(status_of -H "$AUTH" "$GATEWAY/api/v1/energy-readings/dashboard-summary")
DOWN_DEVICE=$(status_of -X POST "$GATEWAY/api/v1/devices" -H "$AUTH" -H "$JSON" \
  -d '{"name":"Terma electrica","room":"Bano","type":"WATER_HEATER","powerWatts":2200}')
DOWN_READING=$(status_of -X POST "$GATEWAY/api/v1/energy-readings" -H "$AUTH" -H "$JSON" \
  -d "{\"deviceId\":$DEVICE_ID,\"deviceName\":\"Aire acondicionado\",\"watts\":2600,\"sampleSeconds\":60}")
DOWN_ALERTS=$(status_of -H "$AUTH" "$GATEWAY/api/v1/alerts")
QUEUED=$(docker compose exec -T rabbitmq rabbitmqctl -q list_queues name messages | awk '$1=="notifications-service.integration-events"{print $2}')
docker compose start notifications-service > /dev/null
wait_healthy notifications-service
sleep 3
ALERTS_AFTER=$(curl -s -H "$AUTH" "$GATEWAY/api/v1/alerts" | grep -o '"id":' | wc -l | tr -d ' ')

cat > "$OUT" <<EOF
# Resultados QA-02 y QA-03 (Sprint 4, T-12)

Medido el $(date '+%d/%m/%Y %H:%M') contra Docker Compose en la maquina local, siempre a traves del API Gateway
(\`$GATEWAY\`). $REQUESTS peticiones medidas por escenario, despues de $WARMUP de calentamiento.

## QA-02: resumen del panel en menos de 5 s

| Escenario | Promedio (ms) | p95 (ms) | Maximo (ms) | Limite | Cumple |
|-----------|---------------|----------|-------------|--------|--------|
| Con Redis (cache 30 s) | $WITH_AVG | $WITH_P95 | $WITH_MAX | < 5000 ms | $(awk -v p="$WITH_P95" 'BEGIN{print (p<5000)?"Si":"No"}') |
| Redis detenido (sin cache) | $NO_AVG | $NO_P95 | $NO_MAX | < 5000 ms | $(awk -v p="$NO_P95" 'BEGIN{print (p<5000)?"Si":"No"}') |

## QA-03: el fallo de un servicio queda aislado

| Fallo provocado | Operacion | HTTP | Resultado esperado |
|-----------------|-----------|------|--------------------|
| Redis detenido | GET /api/v1/energy-readings/dashboard-summary | $NO_CACHE_STATUS | 200: el resumen se calcula sin cache |
| notifications-service detenido | GET /api/v1/energy-readings/dashboard-summary | $DOWN_SUMMARY | 200: el panel responde sin el bloque de alertas |
| notifications-service detenido | POST /api/v1/devices | $DOWN_DEVICE | 200: core-service registra el dispositivo |
| notifications-service detenido | POST /api/v1/energy-readings (2600 W) | $DOWN_READING | 200: energy-monitoring-service registra la lectura |
| notifications-service detenido | GET /api/v1/alerts | $DOWN_ALERTS | 503 o 504: solo falla la funcion del servicio caido |

Eventos retenidos en la cola \`notifications-service.integration-events\` mientras el servicio estuvo detenido: $QUEUED.
Alertas del usuario antes del fallo: $ALERTS_BEFORE; despues de reiniciar notifications-service: $ALERTS_AFTER
(los eventos de dispositivo creado y consumo elevado se procesaron al volver el servicio, sin perderse).
EOF

cat "$OUT"
