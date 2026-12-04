# Observabilidad de SIGSU

Esta carpeta documenta la implementación de observabilidad del backend. El objetivo no es
solo "ver gráficos", sino poder responder cuatro preguntas en minutos:

1. ¿Qué está fallando?
2. ¿A quién o a qué petición le está afectando?
3. ¿Cuándo empezó y qué cambió?
4. ¿Qué acción concreta lo mitiga?

## Arquitectura

```mermaid
flowchart LR
    U[Cliente / Frontend] -->|HTTP + X-Request-Id| B[Spring Boot SIGSU]
    B -->|Logs JSON ECS| F[(logs/sigsu-backend.json)]
    F --> P[Promtail] --> L[(Loki)]
    B -->|GET /actuator/prometheus| PR[Prometheus]
    B -->|OTLP HTTP 4318| OC[OpenTelemetry Collector] --> T[(Tempo)]
    PR --> G[Grafana]
    L --> G
    T --> G
    PR --> AM[Alertmanager]
    AM -.->|Slack / correo / PagerDuty| O[Equipo de guardia]
```

| Componente | Rol | Puerto local |
|---|---|---|
| Spring Boot Actuator + Micrometer | Expone salud, métricas y trazas | `8080` |
| Prometheus | Recolecta y evalúa métricas y reglas | `9090` |
| Alertmanager | Agrupa, silencia y enruta alertas | `9093` |
| Grafana | Dashboard único para métricas, logs y trazas | `3000` |
| OpenTelemetry Collector | Recibe OTLP y lo envía a Tempo | `4317`, `4318` |
| Tempo | Almacén de trazas distribuidas | `3200` |
| Loki + Promtail | Almacén y recolección de logs JSON | `3100` |
| Promtool / amtool | Validación de configuración en CI | — |

## Inicio rápido

### 1. Requisitos

- Docker con Compose v2.
- MySQL del proyecto (`docker compose up -d mysql`) o una instancia accesible.
- Variables de entorno del backend (`JWT_SECRET`, `MYSQL_*`, etc.).

### 2. Levantar la infraestructura de observabilidad

```bash
docker compose -f docker-compose.observability.yml up -d
docker compose -f docker-compose.observability.yml ps
```

Interfaces:

- Grafana: <http://localhost:3000> (`admin` / `admin`)
- Prometheus: <http://localhost:9090>
- Alertmanager: <http://localhost:9093>
- Tempo: <http://localhost:3200>

### 3. Arrancar el backend con observabilidad

```bash
SPRING_PROFILES_ACTIVE=dev,observability ./mvnw spring-boot:run
```

El perfil `observability` activa:

- trazas OTLP hacia `http://localhost:4318/v1/traces`;
- logs JSON ECS en `logs/sigsu-backend.json`;
- endpoints de depuración (`loggers`, `threaddump`, `heapdump`, `httpexchanges`, `scheduledtasks`);
- muestreo de trazas al 100 %.

Si no se quiere exportar trazas, arrancar solo con `dev`; las métricas y los logs de
correlación siguen funcionando.

### 4. Generar tráfico de demostración

```bash
curl -s http://localhost:8080/actuator/health | jq
curl -s -H "X-Request-Id: demo-001" http://localhost:8080/api/solicitudes | jq
```

Un login y una consulta autenticada producen métricas de autenticación y trazas:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"correo":"admin@ejemplo.com","contrasena":"..."}' | jq -r .token)

curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/dashboard | jq
```

## Variables de configuración

| Variable | Default | Uso |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | — | `dev,observability` para desarrollo completo |
| `SIGSU_ENVIRONMENT` | `local` | Etiqueta `environment` en métricas y logs |
| `SIGSU_TRACING_ENABLED` | `false` | Activa Micrometer Tracing |
| `SIGSU_TRACING_EXPORT_ENABLED` | `false` | Activa el exportador OTLP |
| `SIGSU_OPENTELEMETRY_ENABLED` | `false` | Activa el SDK de OpenTelemetry |
| `SIGSU_TRACING_SAMPLING` | `0.1` | Probabilidad de muestreo (perfil: `1.0`) |
| `SIGSU_OTLP_TRACES_ENDPOINT` | `http://localhost:4318/v1/traces` | Endpoint OTLP HTTP |
| `SIGSU_LOG_FILE` | `logs/sigsu-backend.json` | Archivo JSON que lee Promtail |
| `SIGSU_METRICS_REFRESH_MS` | `30000` | Cada cuánto se recalculan los gauges de negocio |

## Endpoints de actuator

| Endpoint | Acceso | Para qué |
|---|---|---|
| `/actuator/health` | Público | Estado general |
| `/actuator/health/liveness` | Público | ¿El proceso está vivo? |
| `/actuator/health/readiness` | Público | ¿Puede recibir tráfico? Incluye base de datos |
| `/actuator/info` | Público | Nombre y versión |
| `/actuator/prometheus` | Público (red interna) | Scrape de Prometheus |
| `/actuator/metrics` | `ADMINISTRADOR` | Explorar métricas |
| `/actuator/loggers` | `ADMINISTRADOR` | Cambiar nivel de log en caliente |
| `/actuator/threaddump` | `ADMINISTRADOR` | Diagnosticar bloqueos o CPU |
| `/actuator/heapdump` | `ADMINISTRADOR` | Descargar heap para análisis |
| `/actuator/httpexchanges` | `ADMINISTRADOR` | Últimas peticiones HTTP |
| `/actuator/scheduledtasks` | `ADMINISTRADOR` | Ver tareas programadas |
| `/actuator/logfile` | `ADMINISTRADOR` | Descargar el log actual |

`env` y `configprops` **no** se exponen para no filtrar secretos.

## Logs

### Formato

En el perfil `observability` el archivo se escribe con el formato ECS de Spring Boot:

```json
{
  "@timestamp": "2026-12-04T19:21:52.587Z",
  "log": {"level": "INFO", "logger": "com.sigsu.backend.observability.correlation.RequestCorrelationFilter"},
  "process": {"pid": 25870, "thread": {"name": "http-nio-8080-exec-3"}},
  "service": {"name": "sigsu-backend", "environment": "local"},
  "message": "HTTP request completed",
  "ecs": {"version": "8.11"},
  "traceId": "e52d7f6d4e4b702033744e1ab55b1444",
  "spanId": "d5c6c13dcf51f812",
  "requestId": "2e253cb1-7e81-4dda-9266-2506952b0071",
  "httpMethod": "GET",
  "httpPath": "/api/dashboard",
  "httpStatus": 200,
  "durationMs": 18
}
```

### Correlación

- `X-Request-Id`: lo genera el backend o lo reutiliza si el cliente envía uno válido
  (`[A-Za-z0-9._:-]{1,64}`). Se devuelve en la respuesta y se incluye en los errores.
- `traceId` / `spanId`: los inyecta Micrometer Tracing automáticamente en el MDC.
- La consola muestra la correlación como `[sigsu-backend,traceId,spanId,requestId]`.

Flujo de investigación:

```bash
# 1. El usuario reporta un error y entrega el X-Request-Id de la respuesta.
# 2. Buscar todas las líneas de esa petición.
jq -c 'select(.requestId == "2e253cb1-7e81-4dda-9266-2506952b0071")' logs/sigsu-backend.json

# 3. Con el traceId, abrir la traza completa en Grafana → Explore → Tempo.
```

`GlobalExceptionHandler` registra `WARN/ERROR` con método, ruta y `requestId`; nunca
registra contraseñas, tokens ni cuerpos completos.

## Métricas

### Automáticas

| Métrica Prometheus | Origen | Uso |
|---|---|---|
| `http_server_requests_seconds_*` | Instrumentación HTTP | Tráfico, errores, latencia |
| `jvm_memory_used_bytes`, `jvm_memory_max_bytes` | Micrometer JVM | Presión de heap |
| `jvm_gc_pause_seconds_*` | Micrometer JVM | Pausas de GC |
| `hikaricp_connections_*` | HikariCP | Saturación de base de datos |
| `process_cpu_usage`, `process_start_time_seconds` | Micrometer | CPU y reinicios |
| `system_cpu_usage` | Micrometer | CPU del host |
| `logback_events_total` | Logback | Conteo de logs por nivel |

### De negocio

| Métrica Prometheus | Tipo | Etiquetas | Significado |
|---|---|---|---|
| `sigsu_solicitudes_open` | gauge | — | Solicitudes aún no cerradas |
| `sigsu_sla_overdue` | gauge | — | Solicitudes abiertas con SLA vencido |
| `sigsu_solicitudes_unassigned` | gauge | — | Solicitudes abiertas sin asignación activa |
| `sigsu_solicitudes_by_state` | gauge | `state` | Distribución por estado |
| `sigsu_notificaciones_unread` | gauge | — | Notificaciones pendientes de lectura |
| `sigsu_users_active` | gauge | — | Usuarios activos |
| `sigsu_solicitudes_registered_total` | counter | — | Solicitudes creadas |
| `sigsu_solicitudes_duplicates_total` | counter | — | Envíos rechazados por duplicidad |
| `sigsu_solicitudes_transitions_total` | counter | `target` | Transiciones de estado aplicadas |
| `sigsu_auth_logins_total` | counter | `result` (`success`, `failed`, `disabled`, `error`) | Intentos de login |
| `sigsu_evidencias_uploaded_total` | counter | — | Evidencias almacenadas |
| `sigsu_notifications_scheduler_runs_total` | counter | `result` | Ejecuciones del barrido |
| `sigsu_notifications_scheduler_last_run_epoch` | gauge | — | Última ejecución, epoch UTC |
| `sigsu_notifications_scheduler_last_success_epoch` | gauge | — | Última ejecución exitosa |
| `sigsu_notifications_scheduler_consecutive_failures` | gauge | — | Fallos consecutivos |
| `sigsu_observability_metrics_last_refresh_epoch` | gauge | — | Frescura de las métricas de negocio |

Los gauges de negocio se recalculan cada 30 segundos en un hilo programado, no en cada
scrape. Así Prometheus nunca ejecuta consultas JPA pesadas.

## Trazas

- Micrometer Tracing con puente OpenTelemetry y exportador OTLP.
- Instrumentación automática de peticiones HTTP y JDBC.
- Spans de negocio con `@Observed`:
  - `sigsu.auth.login`
  - `sigsu.solicitudes.register`, `classify`, `change-status`
  - `sigsu.asignaciones.assign`
  - `sigsu.evidencias.upload`
  - `sigsu.reaperturas.request`, `decide`
  - `sigsu.calificaciones.register`
  - `sigsu.notificaciones.scheduler`
- Trace ID y span ID en cada log; enlace directo desde Loki a Tempo.
- En local se muestrea el 100 %; en producción ajustar `SIGSU_TRACING_SAMPLING` (por
  ejemplo, `0.1`).

## Alertas y SLO

El catálogo completo, las expresiones y los SLO están en
[`ALERTAS.md`](ALERTAS.md). Los procedimientos de respuesta están en
[`RUNBOOKS.md`](RUNBOOKS.md).

Resumen de señales:

- disponibilidad: backend caído, reinicios, métricas ausentes;
- HTTP: tasa 5xx, latencia p95/p99;
- JVM: heap, GC, CPU;
- base de datos: pool Hikari;
- negocio: SLA vencido, notificaciones, logins fallidos, duplicados;
- tareas: barrido detenido, fallos, métricas desactualizadas.

## Depuración

### Ver y cambiar niveles de log en caliente

```bash
# Consultar
curl -s -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/actuator/loggers/com.sigsu.backend | jq

# Subir a DEBUG solo el paquete de solicitudes
curl -s -X POST -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"configuredLevel":"DEBUG"}' \
  http://localhost:8080/actuator/loggers/com.sigsu.backend.solicitudes
```

### Diagnóstico rápido

```bash
./scripts/diagnostico-observabilidad.sh
SIGSU_TOKEN=$TOKEN ./scripts/diagnostico-observabilidad.sh
```

### Peticiones lentas

1. Dashboard → panel de latencia → identificar la ruta.
2. Loki: `{job="sigsu-backend"} | json | durationMs > 1000`.
3. Tempo: abrir una traza y revisar el span JDBC o el método `@Observed`.
4. Si el cuello está en MySQL, revisar `hikaricp_connections_pending` y el plan de la consulta.

### Errores 500

1. Prometheus: `sum by (uri) (rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`.
2. Loki: `{job="sigsu-backend", level="ERROR"}`.
3. Copiar `requestId` y buscar todas las líneas asociadas.
4. Abrir `traceId` en Tempo y revisar la excepción del span.

### Fugas de memoria

1. Alertas de heap al 85 % / 95 %.
2. `jcmd <pid> GC.heap_info` o `/actuator/heapdump`.
3. Analizar con Eclipse MAT / VisualVM.
4. Comparar `jvm_memory_used_bytes` después de un GC completo.

## Pruebas

```bash
# Toda la suite (requiere Docker para Testcontainers)
./mvnw -B clean verify

# Solo pruebas unitarias/API, sin Docker
./mvnw -B -Dtest='!*IntegrationTest' test

# Solo observabilidad
./mvnw -B -Dtest='RequestCorrelationFilterTest,BusinessMetricsAspectTest,SigsuMetricsTest,SchedulerRunTrackerTest,NotificationSchedulerHealthIndicatorTest,NotificacionSchedulerObservabilityTest,ObservabilityIntegrationTest' test

# Reglas de Prometheus
docker run --rm --entrypoint=/bin/promtool \
  -v "$PWD/observability/prometheus:/etc/prometheus:ro" \
  prom/prometheus:v3.1.0 check rules /etc/prometheus/rules/sigsu-alerts.yml
```

Las pruebas nuevas están detalladas en
[`docs/test/Pruebas_Observabilidad.md`](../test/Pruebas_Observabilidad.md).

## Limitaciones y siguientes pasos

- El stack es de desarrollo local: Prometheus/Tempo/Loki usan almacenamiento local y
  retención corta.
- `/actuator/prometheus` queda público en la red interna para simplificar el scrape. En
  producción se debe proteger con red privada, mTLS o un reverse proxy.
- Alertmanager usa un receptor `blackhole`; para producción configurar Slack, correo o
  PagerDuty.
- No se envía telemetría desde el frontend todavía. Una siguiente iteración puede añadir
  Web Vitals, errores de React y propagación de `traceparent`.
- El muestreo de trazas debe bajarse en producción para controlar costos.
