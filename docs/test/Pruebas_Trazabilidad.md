# Matriz de trazabilidad

Objetivo: relacionar los requisitos del SRS con los casos de prueba y su evidencia.

Los casos existentes están en `Pruebas_Unitarias.md`, `Pruebas_API.md` y `Pruebas_Integracion.md`. Los nuevos se planificaron el 4/12/2026 y sus casos están en `Pasó`.

## Brechas del SRS

| Requisito | Casos nuevos | Evidencia esperada |
|---|---|---|
| RN-016 | UT-REA-10 a UT-REA-13, INT-38, API-28, FUN-14 | Decisión dentro, en el límite y fuera de las 24 horas hábiles |
| RN-017 | UT-CAL-10 a UT-CAL-12, INT-43, API-33, FUN-10 y FUN-11 | Autor, fecha, nota y comentario en el historial de calificación |
| RN-019 | UT-REV-07 a UT-REV-09, UT-NOT-11, UT-NOT-12, INT-39, API-29 | Aviso de revisión vencida a los supervisores |
| RF-022 | UT-HIS-01 a UT-HIS-03, INT-40, API-30, FUN-22 | Historial con estados y asignaciones |
| RF-035 | UT-DSH-07 a UT-DSH-09, INT-41, API-31, FUN-29 | Filtros por estado y responsable |
| RF-043 | UT-SOL-18 a UT-SOL-20, INT-42, API-32 | Booleano de plazo incumplido |
| RF-044 | UT-DUP-07, UT-DUP-11, UT-DUP-12, INT-36, INT-44 | Confirmación manual de duplicados con distinta redacción y misma categoría |
| RF-045 | UT-REA-08, UT-REA-09, WorkflowIntegrationTest, FUN-13 | Id y filtro de reapertura pendiente |
| RF-028 | UT-DSH-10, DashboardServiceTest, DashboardIntegrationTest, FUN-15 | Indicador de duplicadas separado |
| RF-048 y RN-020 | UT-NOT-13, INT-45 | Aviso de cambio de estado con el estado nuevo |

## Cobertura por bloque

| Requisito | Casos existentes o nuevos |
|---|---|
| RF-001 a RF-004 | UT-AUTH, UT-USR, API-01 a API-05, API-13, SEG-01 a SEG-05, FUN-01 y FUN-02 |
| RF-005 a RF-011 | FUN-03, FUN-04, FUN-08, FUN-20, FUN-21, INT-01, INT-03, INT-15 a INT-20, API-14 a API-19 |
| RF-012 a RF-014 | UT-SOL, UT-ASG-01 y UT-ASG-02, INT-22, API-06, FUN-05 |
| RF-015 a RF-017 | UT-ASG-03 a UT-ASG-08, INT-02, INT-07, FUN-06 |
| RF-018 a RF-022 | UT-SOL-01 a UT-SOL-16, FUN-07, FUN-09, FUN-22, UT-HIS-01 a UT-HIS-03, INT-40, API-30 |
| RF-023 a RF-026 | UT-SOL-04, UT-SOL-05, UT-SOL-13, UT-SOL-15, UT-SOL-16, FUN-09, FUN-12, INT-32 a INT-34 |
| RF-027 a RF-035 | UT-DSH-01 a UT-DSH-10, INT-08, INT-26, FUN-15, FUN-29, UT-DSH-07 a UT-DSH-09, INT-41, API-31 |
| RF-036 a RF-041 | UT-USR, UT-CAT, API-05, API-08, API-11, API-12, FUN-26, FUN-27, SEG-04 |
| RF-042 a RF-045 | UT-SLA, UT-POL, UT-FER, UT-REA, INT-21 a INT-25, INT-32 a INT-35, FUN-13, FUN-14 |
| RF-046 a RF-051 | UT-CAL, UT-REV, UT-NOT, UT-NOT-13, INT-27 a INT-31, INT-39, INT-45, FUN-10, FUN-11, FUN-12, FUN-16 |
| RF-052 | FUN-04, INT-17 a INT-20, SEG-14 |
| RF-053 | FUN-01, INT-15, INT-16, API-21, SEG-14 |

## Cobertura por tipo de prueba

| Tipo | Documento |
|---|---|
| Unitarias, API e integración | `Pruebas_Unitarias.md`, `Pruebas_API.md` y `Pruebas_Integracion.md` |
| Funcionales y concurrencia | `Pruebas_Funcionales.md` |
| Seguridad | `Pruebas_Seguridad.md` |
| SAST | `Pruebas_SAST.md` |
| DAST | `Pruebas_DAST.md` |
| Carga | `Pruebas_Carga.md` |
| Estrés | `Pruebas_Estres.md` |

## Estado

- Los seis gaps del SRS están implementados y sus casos están en `Pasó` en los tres documentos de pruebas técnicas.
- La corrida consolidada del 4/12/2026 dejó 272 pruebas en verde (247 base + 25 de observabilidad).
- Queda mapear una a una las 31 historias de usuario contra los casos funcionales.
- Queda agregar la columna de RF y RN a cada fila de los casos técnicos.
- Queda registrar la evidencia de las pruebas de seguridad, SAST, DAST, carga y estrés cuando se ejecuten.
