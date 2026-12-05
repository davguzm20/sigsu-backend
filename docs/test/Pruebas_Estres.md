# Pruebas de estrés

Objetivo: encontrar el punto de quiebre del backend, medir el comportamiento bajo saturación y verificar la recuperación.

Alcance: el mismo entorno de `Pruebas_Carga.md`, con la aplicación limitada a 512 MB, Hikari en 4 conexiones y MySQL 8.4. La carga se genera con k6 desde la misma máquina o desde el VPS si la laptop se convierte en el cuello de botella.

Datos: 1.000 solicitudes, usuarios y catálogos. El seed no crea asignaciones, así que la comprobación de integridad de asignaciones queda parcial. La carga de escritura crea solicitudes y comentarios.

Señales a medir: p95, p99, errores, RPS, conexiones activas y pendientes de Hikari, CPU y memoria del contenedor, y conexiones de MySQL.

Resultado: estrés ejecutado con rampa a 200 VUs. El sistema se saturó: 10,81% de errores, p95 de 54,3 s y 120 iteraciones interrumpidas. No hubo OOMKill ni reinicio; la memoria se mantuvo en 508-510 MiB de 512 MiB. La recuperación fue inmediata.

Ejecución local:

```bash
docker compose -f performance/docker-compose.perf.yml down -v
docker compose -f performance/docker-compose.perf.yml up -d --build mysql app
docker compose -f performance/docker-compose.perf.yml run --rm wait
docker compose -f performance/docker-compose.perf.yml run --rm perf-seed
docker compose -f performance/docker-compose.perf.yml run --rm --no-deps k6 run /scripts/stress.js
```

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| EST-01 | Punto de quiebre | Encontrar la carga en la que el sistema deja de cumplir los umbrales. | Rampa de 0 a 200 VUs en 15 minutos, 5 minutos en el máximo y bajada gradual. | Se identifica el número de VUs y el RPS en el que los errores superan 5% o el p95 supera 2 s. | Pasó (200 VUs, 10,81% errores, p95 54,3 s) |
| EST-02 | Agotamiento del pool | Verificar el comportamiento con más concurrencia que conexiones. | 100 VUs durante 5 minutos; Hikari en 4. | Se observan conexiones pendientes o timeouts, el error queda documentado y no se corrompen datos. | Parcial (100 VUs cubiertos en la rampa; sin timeout de Hikari) |
| EST-03 | Memoria | Verificar que la aplicación no se queda sin memoria. | 50 VUs durante 30 minutos. | La aplicación sigue respondiendo, el heap se mantiene estable y no hay `OutOfMemoryError`. | Parcial (13 min, 510/512 MiB, sin OOM) |
| EST-04 | Recuperación | Verificar que el sistema vuelve a operar después de la saturación. | Detener la carga, esperar 5 minutos y ejecutar el humo de CAR-01. | El health check responde `UP`, el humo pasa y las conexiones vuelven al nivel base. | Pasó (health `UP`, listado 1,95 s) |
| EST-05 | Integridad posterior | Verificar que la saturación no rompe los datos. | Consultas de control después de EST-01 y EST-02. | No hay códigos duplicados, asignaciones activas múltiples, historial huérfano ni totales inconsistentes en el dashboard. | Parcial (sin asignaciones en el seed) |

## Resultados

| Caso | VUs máximos | RPS máximo | p95 máximo | Errores máximos | Punto de quiebre | Recuperación |
|---|---:|---:|---:|---:|---|---|
| EST-01 | 200 | 3,38 | 54.295 ms | 10,81% | Entre 45 y 100 VUs | Health `UP`; listado 1,95 s. |
| EST-02 | 100 | — | — | — | Sin timeout de Hikari; el límite fue memoria. | Parcial. |
| EST-03 | 50 | — | — | — | 13 min con 510 MiB de 512 MiB; sin OOM. | Parcial. |
| EST-04 | — | — | — | — | — | Pasó. |
| EST-05 | — | — | — | — | 0 duplicados, 0 asignaciones múltiples y 0 huérfanos. | Parcial: el seed no creó asignaciones. |
