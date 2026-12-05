# Pruebas de carga

Objetivo: medir el comportamiento del backend con una carga esperada y comparar los resultados contra umbrales definidos.

Alcance: entorno local con Docker, la aplicación construida desde el `Dockerfile`, MySQL 8.4 y Hikari en 4 conexiones. El contenedor de la aplicación se limita a 512 MB para parecerse a Render. No se ejecuta contra Render ni contra la base de la demo.

Datos: 1.000 solicitudes, usuarios y catálogos. El seed no crea asignaciones ni notificaciones, así que la integridad de asignaciones queda como pendiente. La carga de escritura usa solicitudes nuevas y comentarios.

Herramienta: k6. Los escenarios viven en `performance/k6/` y los resultados se guardan en `target/performance/` y como artefacto de CI.

Umbrales propuestos:

- Menos de 1% de peticiones fallidas.
- p95 menor a 500 ms en lecturas y menor a 1 s en escrituras.
- p99 menor a 1 s en lecturas y menor a 2 s en escrituras.
- Más de 99% de comprobaciones correctas.

Resultado: humo en verde. La carga de 45 VUs terminó con 0% de errores, pero incumplió los umbrales de latencia: p95 de 10,1 s en lectura y 9,3 s en escritura. La app estaba en 475,8 MiB de 512 MiB antes de la corrida y el listado devolvía 1.842 solicitudes.

Ejecución local:

```bash
docker compose -f performance/docker-compose.perf.yml down -v
docker compose -f performance/docker-compose.perf.yml up -d --build mysql app
docker compose -f performance/docker-compose.perf.yml run --rm wait
docker compose -f performance/docker-compose.perf.yml run --rm perf-seed
docker compose -f performance/docker-compose.perf.yml run --rm --no-deps k6 run /scripts/smoke.js
```

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| CAR-01 | Humo | Verificar que los endpoints críticos responden con una sola petición. | 1 VU durante 1 minuto; login, listado, detalle, dashboard y notificaciones. | Todas las peticiones responden 200 o 201 y cero errores. | Pasó (76/76 checks, p95 376 ms) |
| CAR-02 | Lecturas | Medir el rendimiento de los endpoints de consulta. | 30 VUs durante 10 minutos; 70% listado, 20% detalle y 10% dashboard. | Se cumplen los umbrales de p95, p99 y errores para lecturas. | Falló umbrales (p95 10,1 s, p99 12,0 s) |
| CAR-03 | Escrituras | Medir el rendimiento de las operaciones de escritura. | 15 VUs durante 10 minutos; registro de solicitud y comentario. | Se cumplen los umbrales de p95, p99 y errores para escrituras. | Falló umbrales (p95 9,3 s, p99 11,4 s) |
| CAR-04 | Mixta | Medir una mezcla realista de lectura y escritura. | 30 VUs durante 15 minutos; 80% lecturas y 20% escrituras. | Se cumplen todos los umbrales y no aparece un error de base por conexiones. | Parcial (mezcla real de 10 min, no la planificada) |
| CAR-05 | Dashboard filtrado | Medir el indicador más pesado con filtros. | 20 VUs durante 5 minutos; `GET /api/dashboard` con fecha, categoría, prioridad, estado y responsable. | p95 menor a 1 s y menos de 1% de errores. | Pendiente (no ejecutada) |

## Resultados

| Caso | VUs | Duración | p95 | p99 | Errores | RPS | Observaciones |
|---|---:|---:|---:|---:|---:|---:|---|
| CAR-01 | 1 | 30 s | 375 ms | — | 0% | 2,43 | 76/76 checks. |
| CAR-02 | 30 | 10 min | 10.105 ms | 11.954 ms | 0% | 7,95 global | Umbrales p95<500 ms y p99<1.000 ms incumplidos. |
| CAR-03 | 15 | 10 min | 9.278 ms | 11.379 ms | 0% | 7,95 global | Umbrales p95<1.000 ms y p99<2.000 ms incumplidos. |
| CAR-04 | 45 (30 + 15) | 10 min | 10.105 / 9.278 ms | 11.954 / 11.379 ms | 0% | 7,95 | Mezcla real; no se hicieron los 15 min ni el 80/20. |
| CAR-05 | — | — | — | — | — | — | No ejecutada. |

El RPS es el global de la corrida. k6 no separa lecturas y escrituras en el resumen.
