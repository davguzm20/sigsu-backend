# Alertas y SLO de SIGSU

Las reglas viven en
[`observability/prometheus/rules/sigsu-alerts.yml`](../../observability/prometheus/rules/sigsu-alerts.yml)
y se evalúan cada 15 segundos. Alertmanager las agrupa y las muestra en
<http://localhost:9093>. Los procedimientos de respuesta están en
[`RUNBOOKS.md`](RUNBOOKS.md).

## Catálogo

| Alerta | Severidad | Condición | `for` | Runbook |
|---|---|---|---|---|
| `SigsuBackendDown` | critical | `up{job="sigsu-backend"} == 0` | 1m | [Ir](RUNBOOKS.md#sigsubackenddown) |
| `SigsuBackendRestarted` | warning | `changes(process_start_time_seconds[15m]) > 0` | 0m | [Ir](RUNBOOKS.md#sigsubackendrestarted) |
| `SigsuBusinessMetricsMissing` | warning | `absent(sigsu_solicitudes_open)` | 10m | [Ir](RUNBOOKS.md#sigsubusinessmetricsmissing) |
| `SigsuErrorRateWarning` | warning | 5xx / total > 2 % | 5m | [Ir](RUNBOOKS.md#sigsuerrorrate) |
| `SigsuErrorRateCritical` | critical | 5xx / total > 10 % | 2m | [Ir](RUNBOOKS.md#sigsuerrorrate) |
| `SigsuHighLatencyP95` | warning | p95 > 2 s | 5m | [Ir](RUNBOOKS.md#sigsuhighlatencyp95) |
| `SigsuHighLatencyP99` | critical | p99 > 5 s | 5m | [Ir](RUNBOOKS.md#sigsuhighlatencyp95) |
| `SigsuJvmHeapHigh` | warning | heap > 85 % | 10m | [Ir](RUNBOOKS.md#sigsujvmheap) |
| `SigsuJvmHeapCritical` | critical | heap > 95 % | 3m | [Ir](RUNBOOKS.md#sigsujvmheap) |
| `SigsuHikariPoolSaturated` | warning | conexiones activas / máximas > 90 % | 5m | [Ir](RUNBOOKS.md#sigsuhikaripool) |
| `SigsuHikariPending` | warning | conexiones en espera > 5 | 5m | [Ir](RUNBOOKS.md#sigsuhikaripool) |
| `SigsuGcPauseHigh` | warning | pausa GC > 0,5 s/s | 10m | [Ir](RUNBOOKS.md#sigsugcpause) |
| `SigsuCpuHigh` | warning | CPU del proceso > 80 % | 10m | [Ir](RUNBOOKS.md#sigsucpu) |
| `SigsuSlaOverdueHigh` | warning | SLA vencido > 10 | 10m | [Ir](RUNBOOKS.md#siguslaoverdue) |
| `SigsuSlaOverdueCritical` | critical | SLA vencido > 50 | 15m | [Ir](RUNBOOKS.md#siguslaoverdue) |
| `SigsuUnreadNotifications` | warning | notificaciones sin leer > 100 | 15m | [Ir](RUNBOOKS.md#sigsuunreadnotifications) |
| `SigsuLoginFailuresSpike` | warning | > 20 logins fallidos / 10m | 5m | [Ir](RUNBOOKS.md#sigsuloginfailures) |
| `SigsuDuplicateSpike` | warning | > 10 duplicados / 10m | 5m | [Ir](RUNBOOKS.md#sigsuduplicatespike) |
| `SigsuSchedulerStale` | critical | barrido sin correr > 15m | 5m | [Ir](RUNBOOKS.md#siguschedulerstale) |
| `SigsuSchedulerFailures` | critical | 3 fallos consecutivos | 1m | [Ir](RUNBOOKS.md#siguschedulerfailures) |
| `SigsuMetricsRefreshStale` | warning | métricas sin refrescar > 2m | 5m | [Ir](RUNBOOKS.md#sigsumetricsrefreshstale) |

## SLO propuestos

Los SLO permiten discutir el sistema en términos de usuario, no solo de servidor.

### Disponibilidad

- **SLI:** proporción de peticiones HTTP que no terminan en 5xx.
- **SLO:** 99,5 % mensual (error budget ≈ 3 h 39 min al mes).
- **Alerta asociada:** `SigsuErrorRateWarning` / `SigsuErrorRateCritical`.
- **Cálculo:**

```promql
1 - (
  sum(rate(http_server_requests_seconds_count{job="sigsu-backend",status=~"5.."}[30d]))
  /
  clamp_min(sum(rate(http_server_requests_seconds_count{job="sigsu-backend"}[30d])), 0.001)
)
```

### Latencia

- **SLI:** proporción de peticiones que responden en menos de 2 segundos.
- **SLO:** 95 % mensual.
- **Alerta asociada:** `SigsuHighLatencyP95`.
- **Cálculo:**

```promql
histogram_quantile(0.95,
  sum by (le) (rate(http_server_requests_seconds_bucket{job="sigsu-backend"}[30d]))
)
```

### Frescura del negocio

- **SLI:** edad de la última actualización de los gauges de negocio.
- **SLO:** menor a 2 minutos.
- **Alerta asociada:** `SigsuMetricsRefreshStale`.

### Salud del barrido de vencimientos

- **SLI:** edad de la última ejecución del `NotificacionScheduler`.
- **SLO:** menor a 15 minutos.
- **Alertas:** `SigsuSchedulerStale`, `SigsuSchedulerFailures`.

## Silenciar una alerta durante una ventana de mantenimiento

```bash
# 2 horas de silencio para las alertas de un backend concreto
docker compose -f docker-compose.observability.yml exec alertmanager \
  amtool silence add alertname=~"Sigsu.*" \
  --duration=2h \
  --comment="Mantenimiento programado SIGSU"
```

Ver silencios:

```bash
docker compose -f docker-compose.observability.yml exec alertmanager amtool silence query
```

## Probar las reglas

```bash
# Validar sintaxis
docker run --rm --entrypoint=/bin/promtool \
  -v "$PWD/observability/prometheus:/etc/prometheus:ro" \
  prom/prometheus:v3.1.0 check rules /etc/prometheus/rules/sigsu-alerts.yml

# Pruebas unitarias de reglas con series sintéticas
docker run --rm --entrypoint=/bin/promtool \
  -v "$PWD/observability/prometheus:/etc/prometheus:ro" \
  prom/prometheus:v3.1.0 test rules /etc/prometheus/tests/sigsu-alerts.test.yml
```

## Destino de las notificaciones

`alertmanager.yml` usa el receptor `blackhole` para que el laboratorio no dependa de
credenciales externas. En producción:

1. Crear un receptor `slack` o `email`.
2. Enrutar `severity="critical"` a guardia y `severity="warning"` a un canal de equipo.
3. Añadir `inhibit_rules` para no repetir síntomas derivados de una causa raíz.
4. Probar con `amtool alert add` y verificar la entrega.
