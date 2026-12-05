# Pruebas de observabilidad

Fecha de ejecución: 04/12/2026. Entorno local: JDK 25, Podman 5.8 y MySQL 8.4 en
Testcontainers. Entorno de CI: JDK 21 y Docker. Resultado: suite completa **272 pruebas,
272 pasaron, 0 fallaron**.

Comando de la suite completa:

```bash
DOCKER_HOST=unix:///run/user/1000/podman/podman.sock \
TESTCONTAINERS_RYUK_DISABLED=true \
TESTCONTAINERS_HOST_OVERRIDE=localhost \
./mvnw -B clean verify
```

En un entorno con Docker estándar basta `./mvnw -B clean verify`. Las pruebas unitarias y
de API se pueden ejecutar sin Docker con `./mvnw -B -Dtest='!*IntegrationTest' test`.

La suite consolidada suma 272 pruebas: 179 unitarias, 26 de API y 67 de integración.
De ellas, 25 son nuevas de observabilidad (19 unitarias/API y 6 de integración); las otras
247 ya existían en `develop`.

## Unitarias y de API (19)

| ID | Clase | Objetivo | Resultado esperado | Estado |
|---|---|---|---|---|
| UT-OBS-01 | `RequestCorrelationFilterTest` | Generar un `X-Request-Id` cuando el cliente no lo envía. | El encabezado y el MDC contienen el mismo identificador; el MDC se limpia al salir. | Pasó |
| UT-OBS-02 | `RequestCorrelationFilterTest` | Conservar un identificador válido del cliente. | Se devuelve `soporte-2026-0001` sin cambios. | Pasó |
| UT-OBS-03 | `RequestCorrelationFilterTest` | Rechazar un identificador con saltos de línea. | Se genera un UUID y no se propaga el valor malicioso. | Pasó |
| UT-OBS-04 | `RequestCorrelationFilterTest` | Limpiar el MDC cuando la cadena lanza una excepción. | El encabezado queda en la respuesta y el MDC se limpia. | Pasó |
| UT-OBS-05 | `RequestCorrelationFilterTest` | Incluir el `requestId` en el cuerpo de error. | `ApiErrorResponse.getRequestId()` devuelve el valor del MDC. | Pasó |
| UT-OBS-06 | `BusinessMetricsAspectTest` | Contar una solicitud creada. | `sigsu_solicitudes_registered_total = 1`. | Pasó |
| UT-OBS-07 | `BusinessMetricsAspectTest` | Contar una solicitud duplicada. | `sigsu_solicitudes_duplicates_total = 1` y no se cuenta como creada. | Pasó |
| UT-OBS-08 | `BusinessMetricsAspectTest` | Etiquetar una transición con el estado destino. | `target="EN_ATENCION"` incrementa el contador. | Pasó |
| UT-OBS-09 | `BusinessMetricsAspectTest` | Distinguir login exitoso, fallido y deshabilitado. | Tres series con `result` distinto suman uno cada una. | Pasó |
| UT-OBS-10 | `BusinessMetricsAspectTest` | Contar el resultado del barrido. | Se registran `success` y `failure` por separado. | Pasó |
| UT-OBS-11 | `SigsuMetricsTest` | Calcular gauges de negocio sin consultar en cada scrape. | Abiertas=2, vencidas=1, sin asignar=1, sin leer=4, activos=7. | Pasó |
| UT-OBS-12 | `SigsuMetricsTest` | Reflejar el estado del planificador. | La última ejecución y el éxito son positivos; fallos=0. | Pasó |
| UT-OBS-13 | `SchedulerRunTrackerTest` | Registrar éxito y resetear fallos. | `hasRun=true`, fallos=0, duración=125 ms. | Pasó |
| UT-OBS-14 | `SchedulerRunTrackerTest` | Acumular fallos sin perder el último éxito. | Fallos=2 y `lastSuccess` no cambia. | Pasó |
| UT-OBS-15 | `NotificationSchedulerHealthIndicatorTest` | Reportar salud cuando la tarea corrió recientemente. | Estado `UP`. | Pasó |
| UT-OBS-16 | `NotificationSchedulerHealthIndicatorTest` | Reportar tarea atascada. | Estado `DOWN` con motivo de inactividad. | Pasó |
| UT-OBS-17 | `NotificationSchedulerHealthIndicatorTest` | Reportar tres fallos consecutivos. | Estado `DOWN` con `consecutiveFailures=3`. | Pasó |
| UT-OBS-18 | `NotificacionSchedulerObservabilityTest` | Notificar vencimientos y registrar el éxito. | Se crea la notificación y el tracker queda exitoso. | Pasó |
| UT-OBS-19 | `NotificacionSchedulerObservabilityTest` | Registrar el fallo de la consulta. | El tracker acumula un fallo y no se notifica. | Pasó |

## Integración (6)

Estas pruebas usan `@SpringBootTest` con MySQL en Testcontainers y `MockMvc`. El perfil
`test` habilita `management.prometheus.metrics.export.enabled=true` porque Spring Boot
desactiva los exportadores de métricas en pruebas por defecto.

| ID | Clase | Objetivo | Resultado esperado | Estado |
|---|---|---|---|---|
| IT-OBS-01 | `ObservabilityIntegrationTest` | Exponer `/actuator/health`, liveness y readiness sin token. | HTTP 200 y estado `UP`. | Pasó |
| IT-OBS-02 | `ObservabilityIntegrationTest` | Publicar métricas Prometheus. | El texto contiene `sigsu_solicitudes_open`, `sigsu_sla_overdue` y `jvm_memory_used_bytes`. | Pasó |
| IT-OBS-03 | `ObservabilityIntegrationTest` | Proteger los endpoints de gestión. | Sin token: 401; solicitante: 403; administrador: 200. | Pasó |
| IT-OBS-04 | `ObservabilityIntegrationTest` | Propagar el `X-Request-Id` a la respuesta y al error. | Encabezado y `$.requestId` coinciden con `soporte-2026-0001`. | Pasó |
| IT-OBS-05 | `ObservabilityIntegrationTest` | Exponer el estado del scheduler y de la base. | `$.components.notificationScheduler.status=UP` y `$.components.db.status=UP`. | Pasó |
| IT-OBS-06 | `ObservabilityIntegrationTest` | Consultar una métrica de negocio por actuator. | `/actuator/metrics/sigsu.solicitudes.open` responde 200. | Pasó |

## Pruebas de configuración

Además de la suite Java, CI valida:

- sintaxis de `prometheus.yml` con `promtool check config`;
- sintaxis de las reglas con `promtool check rules`;
- sintaxis de `alertmanager.yml` con `amtool check-config`;
- JSON del dashboard de Grafana con `jq empty`.

```bash
docker run --rm --entrypoint=/bin/promtool \
  -v "$PWD/observability/prometheus:/etc/prometheus:ro" \
  prom/prometheus:v3.1.0 check config /etc/prometheus/prometheus.yml

docker run --rm --entrypoint=/bin/promtool \
  -v "$PWD/observability/prometheus:/etc/prometheus:ro" \
  prom/prometheus:v3.1.0 check rules /etc/prometheus/rules/sigsu-alerts.yml

docker run --rm --entrypoint=/bin/amtool \
  -v "$PWD/observability/alertmanager:/etc/alertmanager:ro" \
  prom/alertmanager:v0.28.1 check-config /etc/alertmanager/alertmanager.yml
```

## Evidencia

- `target/surefire-reports/` contiene los reportes XML y TXT por clase.
- `target/site/jacoco` no se genera porque el proyecto no configura JaCoCo.
- La corrida completa no debe tener fallos ni pruebas omitidas.
