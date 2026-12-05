# Datos de prueba

| Set | Escenario | Datos asignados |
|---|---|---|
| SD-01 | ESC-01 | Credenciales válidas de supervisor; contraseña incorrecta; usuario inactivo; token ausente y token alterado. |
| SD-02 | ESC-02 | Título `Falla de red en el laboratorio 3`; descripción `No hay conexión en los equipos del laboratorio`; ubicación `Laboratorio 3`; título de 151 caracteres; título vacío. |
| SD-03 | ESC-02 | `evidencia.png` válido de 120 KB; `evidencia.pdf` válido; `evidencia.txt`; `falso.png` con contenido de texto; archivo de 6 MB. |
| SD-04 | ESC-03 | `categoriaId` de REDES; `prioridadId` de ALTA; `areaId` de SISTEMAS; categoría inexistente; solicitud ya asignada. |
| SD-05 | ESC-04 y ESC-16 | `solicitudId` de `SOL-2026-000002`; `tecnicoId` de `tecnico@sigsu.local`; técnico inexistente; técnico desactivado; reasignación en `ASIGNADA` y `EN_ATENCION`. |
| SD-06 | ESC-05 | Estado de destino; observación; solución; solicitud sin solución; salto de estado no permitido. |
| SD-07 | ESC-04 | Solicitudes de `solicitante` y de `solicitante2`; asignaciones de `tecnico` y `tecnico2`. |
| SD-08 | ESC-07 | `desde=2026-11-01`; `hasta=2026-11-30`; `categoriaId` de REDES; `prioridadId` de ALTA; sin filtros. |
| SD-09 | ESC-09 | Solicitud en `EN_EVALUACION` creada hace 25 horas; prioridad ALTA; política 1 y calendario 1; viernes 26/06/2026 a las 16:00 con el lunes 29/06 feriado. |
| SD-10 | ESC-10 | `solicitante` con tres solicitudes: la actual y dos anteriores. |
| SD-11 | ESC-11 | Solicitud `RESUELTA` o `CERRADA` con `tipoCierre=RESUELTA`; `nota=2`; `comentario=La atención demoró`; edición dentro de las 168 horas; fuera de plazo; duplicada. |
| SD-12 | ESC-01 | `JWT_SECRET` de prueba en Base64; expiración de 3600000 ms; token con expiración negativa; token firmado con otra clave; cadena sin formato JWT; usuario inactivo. |
| SD-13 | ESC-08 | Área con código `SISTEMAS`; área con nombre `Sistemas`; prioridad con nivel 3; `id=9999`; correo de otro usuario. |
| SD-14 | ESC-02 | `evidencia.png` válido; `falso.png`; `evidencia.pdf`; cuenta de Cloudinary de prueba o WireMock. |
| SD-15 | ESC-08 | Dos técnicos activos en SISTEMAS y uno inactivo; usuario inexistente `9999`; correo duplicado. |
| SD-16 | ESC-12 | `ana.publica@sigsu.local`; contraseña `secreta123`; vínculo `ESTUDIANTE`; cuerpo con `rol=ADMINISTRADOR` para comprobar que se ignora. |
| SD-17 | ESC-13 | Política completa de 15 plazos con horas hábiles positivas; horario 08:00-12:00 y 13:00-17:00; calendario con 29/06/2026 y 28/07/2026. |
| SD-18 | ESC-14 | Solicitud `RESUELTA` con solución y técnico; reapertura `APROBAR` con motivo; reapertura `RECHAZAR` con motivo; segunda reapertura pendiente. |
| SD-19 | ESC-15 | Avisos de `CAMBIO_ESTADO`, `RESUELTA`, `DUPLICADA`, `REAPERTURA`, `REVISION` y `VENCIMIENTO`; cambio de estado a `EN_ATENCION` con `estado` guardado y mensaje `La solicitud ... pasó a En atención`; usuario ajeno; notificación inexistente. |
| SD-20 | ESC-11 | Nota 1 y nota 2 para abrir la revisión; nota 4 para editar; revisión abierta y revisión cerrada. |
| SD-21 | ESC-10 | Dos solicitudes activas del mismo solicitante con distinto título; un caso con la misma categoría y otro con categoría distinta; principal válida, autorreferencia, principal ajena y ciclo. |
| SD-22 | ESC-17 | Solicitud `RESUELTA` con `resueltaEn` y `limiteRevision` calculados; decisión `APROBAR` a las 23 h, a las 24 h y a las 24 h + 1 s; prioridad sin regla en la política. |
| SD-23 | ESC-18 | Revisión abierta con `venceEn` pasado y futuro; supervisores activos e inactivos; dos corridas del scheduler. |
| SD-24 | ESC-19 | Solicitud con una asignación finalizada y otra activa; técnico, supervisor y fechas de cada una. |
| SD-25 | ESC-20 | Solicitudes en `REGISTRADA`, `EN_EVALUACION`, `ASIGNADA`, `EN_ATENCION`, `RESUELTA` y `CERRADA`; dos responsables; categorías y prioridades distintas. |
| SD-26 | ESC-21 | Solicitud abierta con límite pasado y futuro; resuelta antes y después del límite; cerrada antes y después; duplicada; sin límite. |
| SD-27 | ESC-22 | Calificación inicial y edición por el solicitante dueño; intento de calificación por otro solicitante; historial con dos entradas. |
| SD-28 | ESC-19, ESC-20, ESC-21 y ESC-22 | Usuarios solicitante, técnico y supervisor; categoría, prioridad y área; solicitud con asignación y sin asignación; notificaciones de revisión vencida. |
| SD-29 | ESC-23 | Solicitudes cerradas con `tipoCierre = DUPLICADA` y solicitudes normales; dashboard sin filtros. |
| SD-30 | ESC-24 | Solicitud con reapertura `PENDIENTE` y solicitud sin reapertura; `GET /api/solicitudes?reaperturaPendiente=true`. |
