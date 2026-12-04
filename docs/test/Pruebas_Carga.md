# Pruebas de carga

Objetivo: medir el comportamiento del backend con una carga esperada y comparar los resultados contra umbrales definidos.

Alcance: entorno local con Docker, la aplicación construida desde el `Dockerfile`, MySQL 8.4 y Hikari en 4 conexiones. El contenedor de la aplicación se limita a 512 MB para parecerse a Render. No se ejecuta contra Render ni contra la base de la demo.

Datos: 1.000 solicitudes como mínimo, con usuarios, catálogos, asignaciones y notificaciones. La carga de escritura usa solicitudes nuevas y comentarios.

Herramienta: k6. Los escenarios viven en `performance/k6/` y los resultados se guardan en `target/performance/` y como artefacto de CI.

Umbrales propuestos:

- Menos de 1% de peticiones fallidas.
- p95 menor a 500 ms en lecturas y menor a 1 s en escrituras.
- p99 menor a 1 s en lecturas y menor a 2 s en escrituras.
- Más de 99% de comprobaciones correctas.

Resultado: los scripts y el entorno están en `performance/`. La primera corrida de humo queda pendiente de registrar.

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
| CAR-01 | Humo | Verificar que los endpoints críticos responden con una sola petición. | 1 VU durante 1 minuto; login, listado, detalle, dashboard y notificaciones. | Todas las peticiones responden 200 o 201 y cero errores. | Pendiente |
| CAR-02 | Lecturas | Medir el rendimiento de los endpoints de consulta. | 30 VUs durante 10 minutos; 70% listado, 20% detalle y 10% dashboard. | Se cumplen los umbrales de p95, p99 y errores para lecturas. | Pendiente |
| CAR-03 | Escrituras | Medir el rendimiento de las operaciones de escritura. | 15 VUs durante 10 minutos; registro de solicitud y comentario. | Se cumplen los umbrales de p95, p99 y errores para escrituras. | Pendiente |
| CAR-04 | Mixta | Medir una mezcla realista de lectura y escritura. | 30 VUs durante 15 minutos; 80% lecturas y 20% escrituras. | Se cumplen todos los umbrales y no aparece un error de base por conexiones. | Pendiente |
| CAR-05 | Dashboard filtrado | Medir el indicador más pesado con filtros. | 20 VUs durante 5 minutos; `GET /api/dashboard` con fecha, categoría, prioridad, estado y responsable. | p95 menor a 1 s y menos de 1% de errores. | Pendiente |

## Resultados

| Caso | VUs | Duración | p95 | p99 | Errores | RPS | Observaciones |
|---|---:|---:|---:|---:|---:|---:|---|
| CAR-01 | | | | | | | |
| CAR-02 | | | | | | | |
| CAR-03 | | | | | | | |
| CAR-04 | | | | | | | |
| CAR-05 | | | | | | | |
