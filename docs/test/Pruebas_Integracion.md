# Pruebas de integración

Objetivo: verificar el flujo completo con Spring Boot, JPA y MySQL 8.4 en Testcontainers.

Alcance: 61 pruebas de integración base. Cubren persistencia, seguridad real, migraciones Flyway y los flujos de negocio. La rama de observabilidad agrega 6 pruebas de integración, para un total de 67.

Fecha de ejecución: 5/12/2026. Resultado: 61 pruebas de integración, 0 fallos.

## Integración

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| INT-01 | Listado del solicitante | Verificar que el solicitante solo ve sus propias solicitudes. | Solicitante autenticado con dos solicitudes propias y una de otro solicitante. | El listado devuelve solo las solicitudes del solicitante autenticado. | Pasó |
| INT-02 | Listado del técnico | Verificar que el técnico solo ve las solicitudes asignadas activas. | Técnico con dos asignaciones activas y una solicitud sin asignar. | El listado devuelve solo las solicitudes con asignación activa al técnico. | Pasó |
| INT-03 | Código único | Verificar el consecutivo y la restricción de unicidad del código. | Dos altas seguidas y un intento de insertar un código duplicado. | Dos altas seguidas generan códigos distintos y el índice rechaza un duplicado manual. | Pasó |
| INT-04 | Borrado de categoría en uso | Verificar la integridad referencial al borrar un catálogo. | Categoría asociada a una solicitud; `DELETE /api/categorias/{id}`. | El sistema rechaza el borrado porque la categoría está en uso (409). | Pasó |
| INT-05 | Rango de fechas | Verificar que el extremo superior del rango incluye todo el día. | Solicitudes creadas al inicio y al final del día; `desde` y `hasta` de ese día. | El rango incluye las solicitudes del extremo superior durante todo el día. | Pasó |
| INT-06 | Listado con asignaciones | Verificar que el listado no duplica filas por las asignaciones. | Solicitud con una asignación activa y una finalizada. | El listado no duplica filas aunque la solicitud tenga asignaciones. | Pasó |
| INT-07 | Filtro sin asignar | Verificar el filtro de solicitudes sin asignación activa. | Una solicitud sin asignación y otra con asignación activa; `sinAsignar=true`. | El filtro devuelve solo las solicitudes sin asignación activa. | Pasó |
| INT-08 | Dashboard con datos reales | Verificar los nueve indicadores con datos persistidos. | Solicitudes en distintos estados, categorías, prioridades y responsables. | El dashboard devuelve los nueve indicadores con sus valores. | Pasó |
| INT-09 | Subida válida a Cloudinary | Verificar la subida de una evidencia válida. | `POST /api/solicitudes/{id}/evidencias`; PNG válido; almacenamiento simulado. | La subida devuelve una URL dentro de `sigsu/evidencias`. | Pasó |
| INT-10 | PNG falso en Cloudinary | Verificar el rechazo de un archivo que no es una imagen. | `POST /api/solicitudes/{id}/evidencias`; `falso.png` con texto; almacenamiento simulado. | El sistema rechaza el PNG falso y no guarda la evidencia (502). | Pasó |
| INT-11 | Migraciones Flyway | Verificar que las migraciones se aplican sobre una base vacía. | Base MySQL 8.4 vacía; migraciones `V1` a `V7`. | Flyway aplica V1 a V7 sobre una base vacía y Hibernate valida el esquema. | Pasó |
| INT-12 | Filtro JWT con seguridad real | Verificar el filtro JWT con la cadena de seguridad completa. | `GET /api/auth/perfil` con token válido y con token inválido. | El token válido autentica la petición y el inválido responde 401. | Pasó |

## Sesión S13 (27/11/2026)

Los grupos de integración de la ERS 1.2 se ejecutaron en la corrida de 247 pruebas.

### Plazos, políticas y calendario

| ID | Título | Resultado esperado | Estado |
|---|---|---|---|
| INT-21 | Plazo de HU-30 | El detalle devuelve `limiteRevision` y `limiteResolucion` calculados con el feriado. | Pasó |
| INT-22 | Clasificación | Pasa a `EN_EVALUACION`, registra historial y recalcula el límite con la prioridad elegida. | Pasó |
| INT-23 | Versiones | Una política nueva no cambia el plazo de las solicitudes viejas; la base conserva `politica_id` y `calendario_version`. | Pasó |
| INT-24 | Política incompleta | Responde 400. | Pasó |
| INT-25 | Calendario | El administrador consulta y crea versiones; el supervisor recibe 403. | Pasó |

### Registro público y duplicados

| ID | Título | Resultado esperado | Estado |
|---|---|---|---|
| INT-15 e INT-16 | Registro público | 201 con rol `SOLICITANTE` aunque se envíe otro rol; 409 con correo repetido. | Pasó |
| INT-17 a INT-20 | Prevención | 409 con `codigo`, `solicitudExistenteId` y `solicitudExistenteCodigo`; normaliza y no bloquea ubicaciones, solicitantes ni solicitudes cerradas distintas. | Pasó |

### Calidad, avisos y dashboard

| ID | Título | Resultado esperado | Estado |
|---|---|---|---|
| INT-27 a INT-31 | Flujo de calidad | Nota baja con revisión y aviso, privacidad, edición con historial y rechazo fuera de plazo o en duplicadas. | Pasó |
| INT-08 e INT-26 | Dashboard con datos | Excluye duplicadas y devuelve `null` cuando no hay calificaciones o atendidas. | Pasó |

### Reapertura, reasignación y duplicado

| ID | Título | Resultado esperado | Estado |
|---|---|---|---|
| INT-32 | Aprobar | Conserva solución y técnico anterior, vuelve a `EN_ATENCION` y exige una nueva solución. | Pasó |
| INT-33 | Rechazar | Mantiene `RESUELTA` y permite cerrar con `tipoCierre = RESUELTA`. | Pasó |
| INT-34 | Cierre bloqueado | Una reapertura pendiente impide cerrar. | Pasó |
| INT-35 | Reasignación | Conserva estado y `limiteResolucion`. | Pasó |
| INT-36 e INT-37 | Duplicado | Cierra con `tipoCierre = DUPLICADA`, excluye del dashboard y rechaza autorreferencia o principal ajena. | Pasó |
| INT-44 | Duplicado con distinta redacción | Mismo solicitante y categoría, títulos distintos; responde 200 y cierra como `DUPLICADA`. | Pasó |

## Fase IV: brechas del SRS (planificación 4/12/2026)

### Reapertura: ventana de decisión (RN-016)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| INT-38 | Reapertura vencida por API | Verificar el rechazo de una decisión vencida con la cadena completa. | `PUT /api/solicitudes/{id}/reaperturas/{reaperturaId}` después del límite; token de supervisor. | Responde 422 y la reapertura sigue `PENDIENTE`. | Pasó |

### Revisiones: aviso de vencimiento (RN-019)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| INT-39 | Scheduler y notificaciones | Verificar el aviso de revisión vencida con la base real. | Revisión abierta vencida; ejecución del scheduler; consulta de notificaciones. | El supervisor ve el aviso en `GET /api/notificaciones` y el solicitante no. | Pasó |

### Historial de asignaciones (RF-022)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| INT-40 | Historial tras reasignar | Verificar el historial con dos asignaciones persistidas. | Asignar, reasignar y consultar `GET /api/solicitudes/{id}/historial`. | Aparecen dos eventos de asignación con sus técnicos y fechas. | Pasó |

### Dashboard por estado y responsable (RF-035)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| INT-41 | Dashboard filtrado por API | Verificar los filtros nuevos con datos persistidos. | `GET /api/dashboard?estado=EN_ATENCION&responsableId={id}`; token de supervisor. | Los indicadores corresponden al subconjunto filtrado. | Pasó |

### Plazo incumplido (RF-043)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| INT-42 | Plazo incumplido por API | Verificar el booleano en el detalle y el listado. | `GET /api/solicitudes/{id}` y `GET /api/solicitudes` con una solicitud vencida. | Ambos devuelven `plazoIncumplido = true`. | Pasó |

### Autor de la calificación (RN-017)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| INT-43 | Autor por API | Verificar el historial de calificación con datos persistidos. | `GET /api/solicitudes/{id}/calificacion`; token del dueño y del supervisor. | El historial devuelve el autor en cada entrada. | Pasó |

### Notificaciones de estado (RF-048 y RN-020)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| INT-45 | Aviso con el estado nuevo | Verificar el mensaje de cambio de estado con la cadena completa. | `PUT /api/solicitudes/{id}/estado` a `EN_EVALUACION`; consulta de `GET /api/notificaciones` con el solicitante. | El aviso es `CAMBIO_ESTADO` y el mensaje dice que la solicitud pasó a `En evaluación`. | Pasó |
