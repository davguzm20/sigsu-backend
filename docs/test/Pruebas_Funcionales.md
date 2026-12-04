# Pruebas funcionales

Objetivo: verificar de extremo a extremo los flujos de negocio de SIGSU y la cobertura de los endpoints que hoy no tienen caso API.

Alcance: backend con Spring Boot 4.1.1, JDK 21, MySQL 8.4 en Testcontainers y perfil `test`. Los datos de entrada salen de `Sets_Datos.md`.

Resultado: los flujos y la cobertura de endpoints están en `Pasó`. La concurrencia queda en `Pendiente`.

## Flujo end-to-end

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| FUN-01 | Registro público | Verificar que un visitante crea su cuenta y siempre recibe el rol `SOLICITANTE`. | `POST /api/auth/registro` con nombres, apellidos, correo, contraseña y vínculo `ESTUDIANTE`; el cuerpo incluye `rol = ADMINISTRADOR`. | Responde 201 con el usuario creado y el rol `SOLICITANTE`; el rol enviado se ignora. | Pasó (INT-15 e INT-16) |
| FUN-02 | Inicio de sesión | Verificar el login del solicitante recién creado. | `POST /api/auth/login` con el correo y la contraseña de FUN-01. | Responde 200 con `token`, `tipo`, `expiraEn` y los datos del usuario. | Pasó (FunctionalApiIntegrationTest) |
| FUN-03 | Registro de solicitud | Verificar el alta de una solicitud con su código y sus plazos. | `POST /api/solicitudes` con título, descripción y ubicación; token de solicitante. | Responde 201 con código `SOL-2026-...`, estado `REGISTRADA`, sin categoría ni prioridad y con los límites calculados. | Pasó (RegistroDuplicadoIntegrationTest) |
| FUN-04 | Solicitud duplicada | Verificar el bloqueo de un envío idéntico del mismo solicitante. | Mismo título y ubicación que FUN-03; token del mismo solicitante. | Responde 409 con `codigo`, `solicitudExistenteId` y `solicitudExistenteCodigo`; no se crea otra solicitud activa. | Pasó (INT-17 a INT-20) |
| FUN-05 | Clasificación | Verificar que el supervisor clasifica y prioriza la solicitud. | `PUT /api/solicitudes/{id}/clasificacion` con categoría, prioridad y área; token de supervisor. | Responde 200, la solicitud pasa a `EN_EVALUACION` y los plazos se recalculan con la prioridad elegida. | Pasó (INT-22) |
| FUN-06 | Asignación | Verificar que el supervisor asigna un técnico. | `POST /api/solicitudes/{id}/asignaciones` con técnico activo del área; token de supervisor. | Responde 201, la solicitud pasa a `ASIGNADA` y queda una asignación activa. | Pasó (INT-35) |
| FUN-07 | Inicio de atención | Verificar que el técnico asignado inicia la atención. | `PUT /api/solicitudes/{id}/estado` con destino `EN_ATENCION`; token del técnico asignado. | Responde 200 y la solicitud queda en `EN_ATENCION` con el mismo responsable. | Pasó (WorkflowIntegrationTest) |
| FUN-08 | Comentario o acción | Verificar el registro de un seguimiento. | `POST /api/solicitudes/{id}/seguimientos` con contenido y tipo `COMENTARIO`; token del técnico. | Responde 201 con el seguimiento y `GET` lo devuelve en orden cronológico. | Pasó (FunctionalApiIntegrationTest) |
| FUN-09 | Resolución | Verificar que el técnico registra la solución y marca la solicitud como resuelta. | `PUT /api/solicitudes/{id}/estado` con destino `RESUELTA` y solución; token del técnico. | Responde 200, guarda la solución, registra `resueltaEn` y calcula el límite de revisión. | Pasó (WorkflowIntegrationTest) |
| FUN-10 | Calificación | Verificar que el solicitante califica la atención. | `POST /api/solicitudes/{id}/calificacion` con nota 5 y comentario; token del dueño. | Responde 201 con nota, comentario, fecha e historial; el detalle muestra la calificación vigente. | Pasó (INT-27) |
| FUN-11 | Revisión por nota baja | Verificar que una nota de 2 abre una revisión y avisa al supervisor. | `POST /api/solicitudes/{id}/calificacion` con nota 2; token del dueño. | Responde 201, se crea una revisión con vencimiento de 16 horas hábiles y el supervisor recibe el aviso. | Pasó (INT-27) |
| FUN-12 | Cierre de revisión y solicitud | Verificar que el supervisor cierra la revisión y luego la solicitud. | `PUT /api/revisiones/{id}` con causa y acción; `PUT /api/solicitudes/{id}/estado` con destino `CERRADA`. | La revisión queda cerrada y la solicitud queda `CERRADA` con `tipoCierre = RESUELTA`. | Pasó (INT-27 e INT-28) |
| FUN-13 | Solicitud de reapertura | Verificar que el dueño pide la reapertura de una solicitud resuelta. | `POST /api/solicitudes/{id}/reaperturas`; token del dueño. | Responde 201 con estado `PENDIENTE`; los supervisores reciben el aviso y el detalle muestra `reaperturaId`. | Pasó (INT-32) |
| FUN-14 | Decisión de reapertura | Verificar la aprobación y el rechazo de una reapertura dentro del plazo. | `PUT /api/solicitudes/{id}/reaperturas/{reaperturaId}` con `APROBAR` y con `RECHAZAR`; token de supervisor. | Aprobar devuelve la solicitud a `EN_ATENCION` y conserva la solución anterior; rechazar la mantiene en `RESUELTA` con el motivo. | Pasó (INT-32 e INT-33) |
| FUN-15 | Dashboard | Verificar los indicadores operativos y de calidad. | `GET /api/dashboard`; token de supervisor. | Responde 200 con total, pendientes, atendidas, vencidas, duplicadas, promedio, participación y desgloses. | Pasó (INT-08) |
| FUN-16 | Notificaciones | Verificar la consulta y la lectura de los avisos propios. | `GET /api/notificaciones`; `PUT /api/notificaciones/{id}/leida`; token del destinatario. | El listado solo trae los avisos del usuario y la lectura cambia `leida` a `true`. | Pasó (INT-27 e INT-28) |

## Cobertura de endpoints

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| FUN-17 | Cierre de sesión | Verificar que el logout responde 204 sin tocar el servidor. | `POST /api/auth/logout` con token válido. | Responde 204 sin cuerpo y el token sigue vigente hasta su expiración. | Pasó |
| FUN-18 | Perfil | Verificar la consulta del usuario autenticado. | `GET /api/auth/perfil` con token válido. | Responde 200 con el usuario del token. | Pasó |
| FUN-19 | Lista de roles | Verificar la lista de roles disponible. | `GET /api/usuarios/roles` con token válido. | Responde 200 con `SOLICITANTE`, `TECNICO`, `SUPERVISOR` y `ADMINISTRADOR`. | Pasó |
| FUN-20 | Consulta por código | Verificar el detalle por código de solicitud. | `GET /api/solicitudes/codigo/{codigo}` con token autorizado. | Responde 200 con el mismo detalle que la consulta por id. | Pasó |
| FUN-21 | Seguimientos | Verificar el alta y el listado de comentarios y acciones. | `POST` y `GET /api/solicitudes/{id}/seguimientos` con token autorizado. | El alta responde 201 y el listado devuelve los seguimientos del más antiguo al más nuevo. | Pasó |
| FUN-22 | Historial | Verificar el historial de estados y asignaciones. | `GET /api/solicitudes/{id}/historial` después de asignar y reasignar. | Responde 200 con eventos `ESTADO` y `ASIGNACION` en orden cronológico. | Pasó (INT-40) |
| FUN-23 | Estados | Verificar la lista de estados del ciclo. | `GET /api/solicitudes/estados` con token válido. | Responde 200 con los seis estados en el orden del flujo. | Pasó |
| FUN-24 | Evidencias | Verificar el listado de evidencias de una solicitud. | `GET /api/solicitudes/{id}/evidencias` con token autorizado. | Responde 200 con la lista, vacía o con las evidencias cargadas. | Pasó |
| FUN-25 | Revisiones | Verificar el listado y el cierre de revisiones. | `GET /api/revisiones` y `PUT /api/revisiones/{id}` con causa y acción; token de supervisor. | El listado trae las abiertas y el cierre registra causa, acción, supervisor y fecha. | Pasó |
| FUN-26 | Usuarios | Verificar el CRUD administrativo de usuarios. | `GET`, `POST`, `PUT` y `DELETE /api/usuarios`; `PUT /api/usuarios/{id}/rol`; `GET /api/usuarios/tecnicos`; token de administrador. | Cada operación responde con el código esperado y respeta las guardas del administrador. | Pasó |
| FUN-27 | Catálogos | Verificar el CRUD de áreas, categorías y prioridades. | `GET`, `POST`, `PUT` y `DELETE` de `/api/areas`, `/api/categorias` y `/api/prioridades`; token de administrador. | Las altas responden 201, las ediciones 200, los borrados 204 y los catálogos en uso 409. | Pasó |
| FUN-28 | Lectura de avisos | Verificar el contrato de lectura de una notificación. | `PUT /api/notificaciones/{id}/leida` con el dueño y con otro usuario. | El dueño recibe 200 y el otro usuario recibe 403. | Pasó (INT-28) |
| FUN-29 | Dashboard filtrado | Verificar los filtros de estado y responsable. | `GET /api/dashboard?estado=EN_ATENCION&responsableId={id}`; token de supervisor. | Los indicadores se recalculan sobre el subconjunto filtrado. | Pasó (INT-41) |
| FUN-30 | Políticas y feriados | Verificar la consulta y el alta de configuración. | `GET` y `POST /api/politicas`; `GET`, `POST` y `DELETE /api/feriados`; token de administrador. | Las consultas responden 200, las altas 201 y el borrado de feriado responde 200 con una versión nueva. | Pasó (INT-21 a INT-25) |

## Concurrencia

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| FUN-31 | Registro duplicado concurrente | Verificar el bloqueo del solicitante ante dos envíos idénticos simultáneos. | Dos hilos ejecutan `POST /api/solicitudes` con el mismo título, ubicación y solicitante. | Una operación responde 201 y la otra 409; queda una sola solicitud activa. | Pendiente |
| FUN-32 | Asignación concurrente | Verificar que solo queda una asignación activa. | Dos supervisores asignan técnicos distintos a la misma solicitud al mismo tiempo. | Una operación responde 201 y la otra se rechaza con 409 o 422; queda una sola asignación activa. | Pendiente |
| FUN-33 | Decisión de reapertura concurrente | Verificar que una reapertura se decide una sola vez. | Dos supervisores deciden la misma reapertura al mismo tiempo. | Una operación responde 200 y la otra se rechaza con 409 o 422; la reapertura queda con una sola decisión. | Pendiente |
| FUN-34 | Confirmación de duplicado concurrente | Verificar que una duplicada se cierra una sola vez. | Dos supervisores confirman la misma solicitud como duplicada al mismo tiempo. | Una operación responde 200 y la otra se rechaza con 409 o 422; no se duplica el historial. | Pendiente |
