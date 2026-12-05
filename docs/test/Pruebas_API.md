# Pruebas de API

Objetivo: verificar contratos HTTP, códigos de estado, validación y autorización en la capa web.

Alcance: 26 pruebas de API con `@WebMvcTest` y `@MockitoBean`, sobre JDK 21. Los contratos de Fase IV que se validan con integración se incluyen al final.

Fecha de ejecución: 4/12/2026. Resultado: 26 pruebas de API, 0 fallos.

## API

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| API-01 | Petición protegida sin token | Verificar que un endpoint protegido rechaza una petición sin token. | `GET /api/solicitudes`; cabecera `Authorization` ausente. | El sistema rechaza la petición porque no hay token (401). | Pasó |
| API-02 | Petición con token malformado | Verificar que un token malformado no autentica. | `GET /api/solicitudes`; `Authorization: Bearer token-invalido`. | El sistema rechaza la petición porque el token está malformado (401). | Pasó |
| API-03 | Petición con token de otra firma | Verificar que un token firmado con otra clave no autentica. | `GET /api/solicitudes`; token firmado con otra clave. | El sistema rechaza la petición porque la firma no corresponde (401). | Pasó |
| API-04 | Petición con usuario desactivado | Verificar que un usuario desactivado no autentica. | `GET /api/solicitudes`; token de un usuario con `activo=false`. | El sistema rechaza la petición porque el usuario está desactivado (401). | Pasó |
| API-05 | Alta de usuario por un técnico | Verificar que solo el administrador puede crear usuarios. | `POST /api/usuarios`; rol `TECNICO`; cuerpo de alta válido. | El sistema rechaza el alta porque el rol no tiene permiso (403). | Pasó |
| API-06 | Clasificación por un solicitante | Verificar que solo el supervisor puede clasificar. | `PUT /api/solicitudes/{id}/clasificacion`; rol `SOLICITANTE`; categoría, prioridad y área. | El sistema rechaza la clasificación porque el rol no tiene permiso (403). | Pasó |
| API-07 | Registro de solicitud por un técnico | Verificar que solo el solicitante puede registrar solicitudes. | `POST /api/solicitudes`; rol `TECNICO`; cuerpo válido. | El sistema rechaza el registro porque el rol no tiene permiso (403). | Pasó |
| API-08 | Creación de categoría por un supervisor | Verificar que solo el administrador puede crear catálogos. | `POST /api/categorias`; rol `SUPERVISOR`; código y nombre. | El sistema rechaza la creación del catálogo porque el rol no tiene permiso (403). | Pasó |
| API-09 | Dashboard consultado por un solicitante | Verificar que el dashboard es solo para supervisor y administrador. | `GET /api/dashboard`; rol `SOLICITANTE`. | El sistema rechaza la consulta del dashboard porque el rol no tiene permiso (403). | Pasó |
| API-10 | Asignación por un solicitante | Verificar que solo el supervisor puede asignar técnicos. | `POST /api/solicitudes/{id}/asignaciones`; rol `SOLICITANTE`; técnico válido. | El sistema rechaza la asignación porque el rol no tiene permiso (403). | Pasó |
| API-11 | Eliminación de usuario por un supervisor | Verificar que solo el administrador puede eliminar usuarios. | `DELETE /api/usuarios/{id}`; rol `SUPERVISOR`. | El sistema rechaza la eliminación porque el rol no tiene permiso (403). | Pasó |
| API-12 | Listado de usuarios por un supervisor | Verificar que solo el administrador puede listar usuarios. | `GET /api/usuarios`; rol `SUPERVISOR`. | El sistema rechaza el listado porque el rol no tiene permiso (403). | Pasó |
| API-13 | Inicio de sesión público | Verificar que el login devuelve el token y la expiración. | `POST /api/auth/login`; correo y contraseña válidos. | El sistema devuelve el token, su tipo y la expiración (200). | Pasó |
| API-14 | Detalle de una solicitud inexistente | Verificar el 404 y el formato de error. | `GET /api/solicitudes/9999` y `GET /api/solicitudes/abc`; token válido. | El sistema responde que la solicitud no existe (404) o que el identificador no es válido (400), con el mismo formato de error. | Pasó |
| API-15 | Registro con cuerpo inválido | Verificar el rechazo de un cuerpo inválido. | `POST /api/solicitudes`; cuerpo vacío o mal formado; token de solicitante. | El sistema rechaza el cuerpo porque no es válido (400). | Pasó |
| API-16 | Registro con título de 151 caracteres | Verificar el límite del título. | `POST /api/solicitudes`; título de 151 caracteres; token de solicitante. | El sistema rechaza el título porque supera el límite y detalla el campo (400). | Pasó |
| API-17 | Alta de usuario con contraseña de 7 caracteres | Verificar el mínimo de la contraseña. | `POST /api/usuarios`; contraseña de 7 caracteres; token de administrador. | El sistema rechaza la contraseña porque no cumple el mínimo (400). | Pasó |
| API-18 | Listado con estado inexistente | Verificar el rechazo de un estado no válido. | `GET /api/solicitudes?estado=INVENTADO`; token válido. | El sistema rechaza el estado porque no existe (400). | Pasó |
| API-19 | Evidencia con extensión .txt | Verificar el rechazo de una extensión no permitida. | `POST /api/solicitudes/{id}/evidencias`; archivo `evidencia.txt`; token de solicitante. | El sistema rechaza la evidencia porque la extensión no está permitida (422). | Pasó |
| API-20 | Documento OpenAPI | Verificar que la documentación lista todas las operaciones. | `GET /v3/api-docs`; sin token. | El documento OpenAPI lista las 52 operaciones con su descripción. | Pasó |

## Sesión S13 (27/11/2026)

Los grupos de API de la ERS 1.2 se ejecutaron en la corrida consolidada de 272 pruebas.

### API

| ID | Título | Resultado esperado | Estado |
|---|---|---|---|
| API-21 | Registro público | Responde 201 sin token. | Pasó |
| API-22 y API-23 | Administración | El supervisor recibe 403 en políticas y feriados. | Pasó |
| API-24 y API-25 | Calidad | El técnico recibe 403 en revisiones y el supervisor en calificación. | Pasó |
| API-26 y API-27 | Duplicado y avisos | El técnico recibe 403 al confirmar duplicados; los avisos exigen autenticación. | Pasó |

## Fase IV: brechas del SRS (planificación 4/12/2026)

### Reapertura: ventana de decisión (RN-016)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| API-28 | Contrato de la decisión vencida | Verificar el código y el mensaje de error de la decisión vencida. | Misma petición que INT-38. | Responde 422 con el mismo formato de error y un mensaje sobre el plazo de revisión. | Pasó |

### Revisiones: aviso de vencimiento (RN-019)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| API-29 | Consulta del aviso | Verificar el aviso de revisión vencida por API. | `GET /api/notificaciones` con token de supervisor y de solicitante. | El supervisor recibe `REVISION_VENCIDA`; el solicitante solo recibe sus avisos. | Pasó |

### Historial de asignaciones (RF-022)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| API-30 | Contrato del historial | Verificar los campos nuevos del historial. | Misma consulta que INT-40. | Cada evento incluye `tipo`, `actorId`, `actorNombre`, `cambiadoEn` y, si aplica, `tecnicoId`, `tecnicoNombre`, `asignadaEn` y `finalizadaEn`. | Pasó |

### Dashboard por estado y responsable (RF-035)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| API-31 | Estado inválido | Verificar el rechazo de un estado que no existe. | `GET /api/dashboard?estado=INVENTADO`; token de supervisor. | Responde 400 con el formato de error habitual. | Pasó |

### Plazo incumplido (RF-043)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| API-32 | Contrato del booleano | Verificar el nombre y el tipo del campo. | Detalle de una solicitud con y sin incumplimiento. | El campo `plazoIncumplido` es booleano y siempre está presente. | Pasó |

### Autor de la calificación (RN-017)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| API-33 | Contrato del autor | Verificar los campos nuevos de la calificación. | Misma consulta que INT-43. | Cada entrada incluye `autorId`, `autorNombre`, `nota`, `comentario` y `creadoEn`. | Pasó |
