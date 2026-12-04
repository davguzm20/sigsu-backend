# Runbooks de incidentes

Cada alerta de Prometheus apunta a una sección de este documento. El objetivo es que
cualquier integrante del equipo pueda iniciar la investigación sin conocer la
implementación completa.

Herramientas de apoyo:

- Dashboard: <http://localhost:3000/d/sigsu-observability>
- Prometheus: <http://localhost:9090/alerts>
- Alertmanager: <http://localhost:9093>
- Logs: `logs/sigsu-backend.json`
- Script: `./scripts/diagnostico-observabilidad.sh`

Regla general: primero confirmar impacto, luego acotar el alcance con `requestId` y
`traceId`, después aplicar una mitigación reversible y finalmente registrar el incidente.

---

## SigsuBackendDown

**Severidad:** critical  
**Significado:** Prometheus no puede obtener `/actuator/prometheus` durante más de un minuto.

**Primeros 5 minutos**

```bash
curl -v http://localhost:8080/actuator/health
curl -v http://localhost:8080/actuator/prometheus | head
docker compose -f docker-compose.observability.yml ps
docker compose -f docker-compose.observability.yml logs --tail=100 prometheus
ps -ef | grep sigsu-backend
```

1. Confirmar si el proceso existe y escucha en `8080`.
2. Revisar el log local o el colector de logs del contenedor.
3. Verificar MySQL: si la base no responde, la aplicación puede no arrancar.
4. Revisar disco y memoria del host.

**Causas típicas**

- aplicación detenida por un despliegue o reinicio;
- fallo de conexión a MySQL;
- `OutOfMemoryError` o proceso matado por el sistema operativo;
- puerto `8080` ocupado por otro proceso.

**Mitigación**

- Reiniciar el backend con el mismo artefacto y variables.
- Si falla la base, restaurar MySQL y volver a arrancar.
- Si es un despliegue defectuoso, hacer rollback a la versión anterior.

**Evidencia para el incidente:** hora de inicio, estado de `docker compose ps`, últimas
100 líneas del log, salida de `curl` y `free -m`.

---

## SigsuBackendRestarted

**Severidad:** warning  
**Significado:** `process_start_time_seconds` cambió en los últimos 15 minutos.

**Qué revisar**

```bash
docker compose -f docker-compose.observability.yml logs --tail=200 prometheus
grep -i "started sigsu\|outofmemory\|shutdown" logs/sigsu-backend.json | tail -20
```

Comparar con despliegues, reinicios del host, límites de memoria del contenedor y
reinicios automáticos. Si fue un despliegue planificado, silenciar la alerta durante la
ventana. Si no, tratarlo como posible crash loop.

---

## SigsuBusinessMetricsMissing

**Severidad:** warning  
**Significado:** el backend responde, pero las métricas `sigsu_*` no aparecen.

**Diagnóstico**

```bash
curl -s http://localhost:8080/actuator/prometheus | grep '^sigsu_'
curl -s http://localhost:8080/actuator/metrics/sigsu.solicitudes.open | jq
```

1. Verificar que el `MeterRegistry` sea Prometheus y no un registry de test.
2. Revisar errores en el refresco programado de `SigsuMetrics`.
3. Confirmar que el perfil activo no sea `test`.
4. Revisar que `micrometer-registry-prometheus` esté en el classpath.

Si el endpoint funciona pero no hay gauges, revisar el log del scheduler de métricas y
reiniciar el contexto.

---

## SigsuErrorRate

**Severidad:** warning (>2 %) / critical (>10 %)  
**Significado:** proporción alta de respuestas 5xx.

**Diagnóstico**

```promql
# Rutas con más errores
sum by (uri, status) (
  rate(http_server_requests_seconds_count{job="sigsu-backend",status=~"5.."}[5m])
)
```

```bash
# Errores recientes con requestId
jq -c 'select(.log.level=="ERROR")' logs/sigsu-backend.json | tail -20
```

1. Identificar la ruta y el `requestId` afectado.
2. Buscar el `traceId` en Tempo y revisar el span JDBC.
3. Revisar `DataIntegrityViolationException`, timeouts de MySQL o fallos de Cloudinary.
4. Confirmar si empezó después de un despliegue.

**Mitigación**

- Si el error es de una ruta concreta, desplegar rollback o feature flag.
- Si es la base, revisar pool, locks y consultas lentas.
- Si es almacenamiento externo, degradar la funcionalidad que sube evidencias.

---

## SigsuHighLatencyP95

**Severidad:** warning (p95 > 2 s) / critical (p99 > 5 s)  
**Significado:** cola de latencia alta.

**Diagnóstico**

```promql
topk(10,
  histogram_quantile(0.95,
    sum by (uri, le) (rate(http_server_requests_seconds_bucket{job="sigsu-backend"}[5m]))
  )
)
```

```bash
jq -r 'select(.durationMs != null) | [.durationMs,.httpMethod,.httpPath,.requestId] | @tsv' \
  logs/sigsu-backend.json | sort -rn | head -20
```

1. Identificar la ruta lenta.
2. Abrir una traza en Tempo y revisar si el tiempo está en:
   - JDBC / MySQL;
   - serialización JSON;
   - llamada a Cloudinary;
   - CPU o GC.
3. Revisar `hikaricp_connections_pending` y `jvm_gc_pause_seconds`.

**Mitigación**

- Añadir índice o corregir consulta si el span JDBC domina.
- Aumentar temporalmente el pool solo si la base lo soporta.
- Reducir el muestreo de trazas no ayuda a la latencia; no confundir con la causa.
- Si hay un pico de tráfico, aplicar rate limiting o cola.

---

## SigsuJvmHeap

**Severidad:** warning (>85 %) / critical (>95 %)  
**Significado:** presión de memoria.

**Diagnóstico**

```bash
curl -s http://localhost:8080/actuator/metrics/jvm.memory.used | jq
curl -s http://localhost:8080/actuator/metrics/jvm.gc.pause | jq
jcmd $(pgrep -f 'sigsu-backend.*jar') GC.heap_info
```

Si se autoriza la descarga:

```bash
curl -s -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/actuator/heapdump -o /tmp/sigsu.hprof
```

Analizar `/tmp/sigsu.hprof` con Eclipse MAT o VisualVM. Buscar:
- colecciones que crecen sin límite;
- entidades JPA retenidas por sesiones largas;
- cachés sin tamaño máximo;
- `ThreadLocal` o MDC sin limpiar.

**Mitigación:** reiniciar para recuperar servicio, recolectar evidencia antes del reinicio,
corregir la fuga y volver a desplegar.

---

## SigsuHikariPool

**Severidad:** warning  
**Significado:** pool de conexiones saturado o con hilos esperando.

**Diagnóstico**

```promql
hikaricp_connections_active{job="sigsu-backend"}
hikaricp_connections_max{job="sigsu-backend"}
hikaricp_connections_pending{job="sigsu-backend"}
```

```sql
SHOW PROCESSLIST;
SHOW ENGINE INNODB STATUS;
```

1. Buscar consultas lentas o transacciones abiertas.
2. Revisar si un endpoint hace N+1 consultas.
3. Confirmar que no haya un lock de una migración o de una prueba.
4. Verificar el límite de conexiones de MySQL.

**Mitigación:** matar consultas bloqueantes, corregir la consulta, reiniciar el pool solo
como último recurso. No aumentar `maximum-pool-size` sin revisar la base.

---

## SigsuGcPause

**Severidad:** warning  
**Significado:** la JVM pasa demasiado tiempo en pausas de GC.

**Diagnóstico**

```bash
curl -s http://localhost:8080/actuator/metrics/jvm.gc.pause | jq
jcmd $(pgrep -f 'sigsu-backend.*jar') GC.heap_info
```

Revisar si el heap está cerca del máximo y si el GC es de tipo `G1 Young Generation` o
`G1 Old Generation`. Un heap alto + pausas altas sugiere fuga o carga excesiva.

---

## SigsuCpu

**Severidad:** warning  
**Significado:** el proceso usa más del 80 % de CPU durante diez minutos.

**Diagnóstico**

```bash
top -H -p $(pgrep -f 'sigsu-backend.*jar')
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/actuator/threaddump | jq
```

1. Identificar el hilo con más CPU en `top -H`.
2. Convertir el `tid` a hexadecimal y buscarlo en el thread dump.
3. Revisar si hay un bucle, una consulta costosa o serialización excesiva.
4. Comparar con `system_cpu_usage` para descartar que el host esté saturado.

---

## SigsuSlaOverdue

**Severidad:** warning (>10) / critical (>50)  
**Significado:** backlog de solicitudes fuera de plazo.

**Diagnóstico**

```bash
curl -s http://localhost:8080/actuator/prometheus | grep -E 'sigsu_sla_overdue|sigsu_solicitudes_open'
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/dashboard | jq
```

1. Revisar si el barrido de vencimientos está corriendo.
2. Confirmar que las notificaciones a supervisores se están creando.
3. Revisar la política y el calendario activos (feriados, horarios).
4. Verificar si hubo una importación masiva o un cambio de prioridad.

**Mitigación:** priorizar el backlog, revisar la política si es incorrecta y confirmar que
el scheduler vuelve a ejecutarse. No borrar solicitudes para "bajar el número".

---

## SigsuUnreadNotifications

**Severidad:** warning  
**Significado:** más de 100 notificaciones sin leer.

**Diagnóstico**

```bash
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/notificaciones | jq '. | length'
```

Revisar si los supervisores están entrando al sistema, si el scheduler duplica avisos o si
la bandeja no se está marcando como leída. Verificar el índice único `clave_evento`.

---

## SigsuLoginFailures

**Severidad:** warning  
**Significado:** más de 20 logins fallidos en 10 minutos. Posible fuerza bruta o error de
integración del frontend.

**Diagnóstico**

```promql
sum by (result) (increase(sigsu_auth_logins_total{job="sigsu-backend"}[10m]))
```

```bash
grep -i "Solicitud duplicada\|ERROR" logs/sigsu-backend.json | tail -20
```

1. Revisar si el patrón es de un usuario, una IP o todos.
2. Confirmar si hubo un cambio de contraseña o de hash.
3. Si es fuerza bruta, bloquear la IP en el reverse proxy y considerar rate limiting.
4. Si es un error del cliente, corregir el formulario.

---

## SigsuDuplicateSpike

**Severidad:** warning  
**Significado:** más de 10 envíos duplicados en 10 minutos.

**Diagnóstico**

```promql
increase(sigsu_solicitudes_duplicates_total{job="sigsu-backend"}[10m])
```

1. Revisar si el frontend reintenta el POST por timeout.
2. Confirmar que el usuario recibe el `409` con la solicitud existente.
3. Revisar logs de `Solicitud duplicada rechazada` y agrupar por `requestId`.

**Mitigación:** corregir reintentos automáticos o doble clic; no desactivar la validación
de duplicados.

---

## SigsuSchedulerStale

**Severidad:** critical  
**Significado:** el barrido de vencimientos no corre desde hace más de 15 minutos.

**Diagnóstico**

```bash
curl -s http://localhost:8080/actuator/scheduledtasks | jq
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/actuator/health | jq '.components.notificationScheduler'
```

1. Revisar si el hilo del scheduler está bloqueado en una consulta.
2. Revisar `sigsu_notifications_scheduler_consecutive_failures`.
3. Confirmar que el `@EnableScheduling` sigue activo y que el perfil no desactiva la tarea.
4. Revisar el thread dump si el hilo está en `WAITING` o `BLOCKED`.

**Mitigación:** reiniciar el backend si el scheduler quedó atascado; corregir la consulta o
la transacción que lo bloquea.

---

## SigsuSchedulerFailures

**Severidad:** critical  
**Significado:** tres fallos consecutivos del barrido.

**Diagnóstico**

```bash
jq -c 'select(.message=="Falló el barrido de vencimientos")' logs/sigsu-backend.json | tail -5
```

Revisar la excepción: conexión a MySQL, lock timeout, violación de clave única o error de
mapeo. Corregir la causa y confirmar que el gauge de fallos vuelve a cero en la siguiente
ejecución.

---

## SigsuMetricsRefreshStale

**Severidad:** warning  
**Significado:** los gauges de negocio no se actualizan desde hace más de dos minutos.

**Diagnóstico**

```bash
curl -s http://localhost:8080/actuator/metrics/sigsu.observability.metrics.last.refresh.epoch | jq
curl -s http://localhost:8080/actuator/scheduledtasks | jq
```

1. Revisar si `SigsuMetrics.refresh()` está lanzando una excepción.
2. Confirmar que el `@Scheduled` está habilitado.
3. Revisar si la base está lenta y el refresco no termina.
4. Reiniciar el contexto si la tarea quedó bloqueada.
