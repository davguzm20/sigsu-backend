# Pruebas de SIGSU

Este directorio reúne las pruebas del backend separadas por tipo. Cada documento conserva el mismo formato de tabla: ID, título, objetivo, datos de entrada, resultado esperado y estado.

| Tipo | Documento | Casos | Estado |
|---|---|---|---|
| Unitarias | `Pruebas_Unitarias.md` | 159 | Listo |
| API | `Pruebas_API.md` | 26 | Listo |
| Integración | `Pruebas_Integracion.md` | 60 | Listo |
| Funcionales | `Pruebas_Funcionales.md` | 34 | Listo |
| Seguridad | `Pruebas_Seguridad.md` | 35 | Listo con salvedades |
| SAST | `Pruebas_SAST.md` | 6 | Listo |
| DAST | `Pruebas_DAST.md` | 6 | Parcial |
| Carga | `Pruebas_Carga.md` | 5 | Parcial |
| Estrés | `Pruebas_Estres.md` | 5 | Pendiente |
| Escenarios | `Pruebas_Escenarios.md` | 22 | Soporte |
| Datos | `Pruebas_Datos.md` | 28 | Soporte |
| Trazabilidad | `Pruebas_Trazabilidad.md` | Requisitos | Soporte |

## Resumen

- 245 pruebas automatizadas: 159 unitarias, 26 de API y 60 de integración.
- Última corrida de CI en verde: `29274bc`.
- La suite funcional, la de concurrencia, la de seguridad y el SAST están listas.
- El DAST baseline pasó con 0 fallos y 1 advertencia. El escaneo autenticado está en curso.
- La carga tiene el humo ejecutado; falta repetirlo con la optimización y correr la carga completa.
- El estrés no se ha ejecutado.
- Aceptación y pruebas de usuario corresponden al frontend.

## Para el informe

Se puede empezar por `Pruebas_Unitarias.md`, `Pruebas_API.md`, `Pruebas_Integracion.md`, `Pruebas_Funcionales.md`, `Pruebas_Seguridad.md` y `Pruebas_SAST.md`. Esas secciones ya tienen casos y resultados.

Las secciones de `Pruebas_DAST.md`, `Pruebas_Carga.md` y `Pruebas_Estres.md` deben esperar los resultados finales. `Pruebas_Trazabilidad.md` sirve como índice de requisitos y `Pruebas_Datos.md` como catálogo de datos de entrada.
