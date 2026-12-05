# Plan de pruebas

Plan de pruebas del backend de SIGSU, separado por tipo. Cada documento conserva el mismo formato de tabla: ID, título, objetivo, datos de entrada, resultado esperado y estado.

| Tipo | Documento | Casos | Estado |
|---|---|---|---|
| Unitarias | `Pruebas_Unitarias.md` | 160 | Listo |
| API | `Pruebas_API.md` | 26 | Listo |
| Integración | `Pruebas_Integracion.md` | 61 | Listo |
| Funcionales | `Pruebas_Funcionales.md` | 34 | Listo |
| Seguridad | `Pruebas_Seguridad.md` | 35 | Listo con salvedades |
| SAST | `Pruebas_SAST.md` | 6 | Listo |
| DAST | `Pruebas_DAST.md` | 6 | Listo (3 bajos) |
| Carga | `Pruebas_Carga.md` | 5 | Listo con hallazgos |
| Estrés | `Pruebas_Estres.md` | 5 | Listo con hallazgos |
| Escenarios | `Pruebas_Escenarios.md` | 25 | Soporte |
| Observabilidad | `Pruebas_Observabilidad.md` | 25 | Listo |
| Datos | `Pruebas_Datos.md` | 30 | Soporte |
| Trazabilidad | `Pruebas_Trazabilidad.md` | Requisitos | Soporte |

## Resumen

- 272 pruebas automatizadas: 179 unitarias, 26 de API y 67 de integración.
- La base de `develop` aporta 247 pruebas; la rama de observabilidad añade 25 (19 unitarias/API y 6 de integración).
- Última corrida local en verde: rama `f/observabilidad`, merge de `develop` del 04/12/2026.
- La suite funcional, la de concurrencia, la de seguridad y el SAST están listas.
- RF-048 y RN-020: el aviso de cambio de estado incluye el estado nuevo, con la migración `V7`.
- DAST baseline y autenticados de supervisor y solicitante ejecutados: 0 altos, 0 medios, 3 bajos y 1 informativo.
- Carga: humo en verde; la corrida de 45 VUs tuvo 0% de errores, pero p95 de 10,1 s en lectura y 9,3 s en escritura. El límite fue la memoria (475,8/512 MiB antes de la carga, 510/512 durante el estrés) y el listado sin paginar.
- Estrés: 200 VUs, 10,81% de errores, p95 de 54,3 s y 120 iteraciones interrumpidas. El quiebre está entre 45 y 100 VUs. No hubo OOM ni reinicio y la recuperación fue inmediata.
- Aceptación y pruebas de usuario corresponden al frontend.

## Para el informe

Se puede empezar por `Pruebas_Unitarias.md`, `Pruebas_API.md`, `Pruebas_Integracion.md`, `Pruebas_Funcionales.md`, `Pruebas_Seguridad.md` y `Pruebas_SAST.md`. Esas secciones ya tienen casos y resultados.

`Pruebas_DAST.md` ya tiene el baseline y los escaneos autenticados de supervisor y solicitante, con tres hallazgos bajos documentados. `Pruebas_Carga.md` y `Pruebas_Estres.md` ya tienen resultados; CAR-05 y EST-03 quedan pendientes y el seed no incluye asignaciones. `Pruebas_Trazabilidad.md` sirve como índice de requisitos y `Pruebas_Datos.md` como catálogo de datos de entrada.
