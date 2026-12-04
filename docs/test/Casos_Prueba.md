# Casos de prueba

Fecha de ejecución: 4/12/2026. Ambientes: local con JDK 21 y MySQL 8.4 en Testcontainers, y arranque contra la base recreada de Clever Cloud con Flyway de V1 a V6 y `ddl-auto: validate`. Resultado: 242 pruebas ejecutadas, 242 pasaron y 0 fallaron (157 unitarias, 26 de API y 59 de integración). Evidencia: `target/surefire-reports/` y la salida de `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./mvnw -B clean test`.

La corrida anterior del 14/11/2026 dejó 96 pruebas en verde con la corrida de CI https://github.com/davguzm20/sigsu-backend/actions/runs/43572208754.

## Unitarias

### Máquina de estados (16)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-SOL-01 | Transición de REGISTRADA a EN_EVALUACION | Verificar que el supervisor puede mover la solicitud de REGISTRADA a EN_EVALUACION. | Origen REGISTRADA; destino EN_EVALUACION; rol SUPERVISOR | La solicitud queda en EN_EVALUACION y se registra una entrada en el historial. | Pasó |
| UT-SOL-02 | Transición de EN_EVALUACION a ASIGNADA | Verificar que el supervisor puede mover la solicitud de EN_EVALUACION a ASIGNADA con una asignación activa. | Origen EN_EVALUACION; destino ASIGNADA; asignación activa | La solicitud queda en ASIGNADA y conserva la asignación activa. | Pasó |
| UT-SOL-03 | Inicio de atención de una solicitud asignada | Verificar que el técnico puede iniciar la atención de una solicitud asignada. | Origen ASIGNADA; destino EN_ATENCION; rol TECNICO | La solicitud queda en EN_ATENCION y conserva la asignación del técnico. | Pasó |
| UT-SOL-04 | Resolución de una solicitud en atención | Verificar que el técnico puede resolver la solicitud con una solución. | Origen EN_ATENCION; destino RESUELTA; solución | La solicitud queda en RESUELTA y se registra la fecha de resolución. | Pasó |
| UT-SOL-05 | Cierre de una solicitud resuelta | Verificar que el supervisor puede cerrar una solicitud resuelta. | Origen RESUELTA; destino CERRADA; rol SUPERVISOR | La solicitud queda en CERRADA y se registra la fecha de cierre. | Pasó |
| UT-SOL-06 | Salto de REGISTRADA a CERRADA | Verificar que el sistema no permite saltar de REGISTRADA a CERRADA. | Origen REGISTRADA; destino CERRADA | El sistema rechaza el salto y conserva el estado original (422). | Pasó |
| UT-SOL-07 | Movimiento de una solicitud CERRADA | Verificar que el sistema no permite mover una solicitud CERRADA. | Origen CERRADA; destino EN_EVALUACION | El sistema rechaza la transición porque CERRADA es el estado final (422). | Pasó |
| UT-SOL-08 | Retroceso de RESUELTA a EN_ATENCION | Verificar que el sistema no permite retroceder de RESUELTA a EN_ATENCION. | Origen RESUELTA; destino EN_ATENCION | El sistema rechaza el retroceso y conserva el estado RESUELTA (422). | Pasó |
| UT-SOL-09 | Salto de EN_EVALUACION a EN_ATENCION | Verificar que el sistema no permite saltar de EN_EVALUACION a EN_ATENCION. | Origen EN_EVALUACION; destino EN_ATENCION | El sistema rechaza el salto y conserva el estado EN_EVALUACION (422). | Pasó |
| UT-SOL-10 | Transición del supervisor ejecutada por un técnico | Verificar que el técnico no puede ejecutar la transición del supervisor. | Origen REGISTRADA; destino EN_EVALUACION; rol TECNICO | El sistema rechaza la operación porque el rol no corresponde y no registra historial (403). | Pasó |
| UT-SOL-11 | Transición del técnico ejecutada por un supervisor | Verificar que el supervisor no puede ejecutar la transición del técnico. | Origen ASIGNADA; destino EN_ATENCION; rol SUPERVISOR | El sistema rechaza la operación porque el rol no corresponde y no registra historial (403). | Pasó |
| UT-SOL-12 | Cierre ejecutado por el administrador | Verificar que el administrador no puede cerrar una solicitud. | Origen RESUELTA; destino CERRADA; rol ADMINISTRADOR | El sistema rechaza el cierre porque el administrador no puede ejecutarlo (403). | Pasó |
| UT-SOL-13 | Resolución sin solución registrada | Verificar que no se puede resolver una solicitud sin registrar la solución. | Origen EN_ATENCION; destino RESUELTA; solución nula | El sistema rechaza la resolución porque falta la solución y conserva el estado (422). | Pasó |
| UT-SOL-14 | Asignación sin asignación activa | Verificar que no se puede asignar una solicitud sin una asignación activa. | Origen EN_EVALUACION; destino ASIGNADA; sin asignación | El sistema rechaza la asignación porque no hay una asignación activa (422). | Pasó |
| UT-SOL-15 | Resolución con solución registrada | Verificar que la solución y la fecha de resolución se guardan al resolver. | Origen EN_ATENCION; destino RESUELTA; solución válida | La solicitud queda en RESUELTA con la solución y la fecha de resolución registradas. | Pasó |
| UT-SOL-16 | Cierre con historial completo | Verificar que el cierre exige una solicitud resuelta y deja el historial completo. | Origen RESUELTA; destino CERRADA; actor supervisor | La solicitud queda en CERRADA con la fecha de cierre y el historial con origen, destino y actor. | Pasó |

### Asignación (8)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-ASG-01 | Asignación de una solicitud sin categoría | Verificar que no se puede asignar una solicitud sin categoría. | Solicitud sin categoría; técnico válido | El sistema rechaza la asignación porque la solicitud no tiene categoría (422). | Pasó |
| UT-ASG-02 | Asignación de una solicitud sin área | Verificar que no se puede asignar una solicitud sin área. | Solicitud sin área; técnico válido | El sistema rechaza la asignación porque la solicitud no tiene área (422). | Pasó |
| UT-ASG-03 | Primera asignación | Verificar que la primera asignación deja la solicitud en `ASIGNADA`. | Solicitud `EN_EVALUACION`; técnico activo; supervisor | La asignación se guarda, la solicitud pasa a `ASIGNADA` y se registra el historial. | Pasó |
| UT-ASG-04 | Asignación de una solicitud inexistente | Verificar que una solicitud inexistente responde 404. | `solicitudId=9999` | El sistema responde que la solicitud no existe (404). | Pasó |
| UT-ASG-05 | Asignación de un técnico inexistente | Verificar que un técnico inexistente responde 404. | `tecnicoId=9999` | El sistema responde que el técnico no existe (404). | Pasó |
| UT-ASG-06 | Asignación de un usuario sin rol de técnico | Verificar que solo un usuario con rol de técnico puede ser asignado. | Usuario con rol SOLICITANTE | El sistema rechaza la asignación porque el usuario no tiene el rol de técnico (422). | Pasó |
| UT-ASG-07 | Asignación de un técnico desactivado | Verificar que un técnico desactivado no puede ser asignado. | Técnico con `activo=false` | El sistema rechaza la asignación porque el técnico está desactivado (422). | Pasó |
| UT-ASG-08 | Asignación válida de un técnico | Verificar que una asignación válida se guarda con su fecha y autor. | Solicitud clasificada; técnico activo; supervisor | La asignación se guarda con la fecha de asignación y el supervisor que la realizó. | Pasó |

### Control de acceso (4)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-ACC-01 | Consulta del solicitante dueño | Verificar que el solicitante dueño puede consultar su solicitud. | Solicitud del solicitante autenticado | El solicitante dueño recibe su solicitud. | Pasó |
| UT-ACC-02 | Consulta de una solicitud ajena por el solicitante | Verificar que un solicitante no puede consultar una solicitud ajena. | Solicitud de otro solicitante | El sistema rechaza la consulta porque la solicitud pertenece a otro solicitante (403). | Pasó |
| UT-ACC-03 | Consulta del técnico asignado | Verificar que el técnico asignado puede consultar la solicitud. | Solicitud con asignación activa al técnico | El técnico asignado recibe la solicitud. | Pasó |
| UT-ACC-04 | Consulta de una solicitud no asignada por el técnico | Verificar que un técnico no asignado no puede consultar la solicitud. | Solicitud asignada a otro técnico | El sistema rechaza la consulta porque el técnico no está asignado a la solicitud (403). | Pasó |

### Inicio de sesión (5)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-AUTH-01 | Inicio de sesión con correo no registrado | Verificar que un correo no registrado no puede iniciar sesión. | Correo inexistente | El sistema rechaza el acceso con el mensaje de credenciales incorrectas (401). | Pasó |
| UT-AUTH-02 | Inicio de sesión con contraseña incorrecta | Verificar que una contraseña incorrecta no permite iniciar sesión. | Correo válido y contraseña incorrecta | El sistema rechaza el acceso con el mismo mensaje de credenciales incorrectas (401). | Pasó |
| UT-AUTH-03 | Inicio de sesión de un usuario desactivado | Verificar que un usuario desactivado no puede iniciar sesión. | Usuario con `activo=false` | El sistema rechaza el acceso porque el usuario está desactivado (401). | Pasó |
| UT-AUTH-04 | Inicio de sesión con credenciales válidas | Verificar que un usuario activo inicia sesión con credenciales válidas. | Credenciales válidas | El sistema devuelve el token, su tipo, la expiración y los datos del usuario (200). | Pasó |
| UT-AUTH-05 | Login fallido sin emisión de token | Verificar que un login fallido no emite token. | Credenciales inválidas | El sistema no genera ningún token cuando el login falla. | Pasó |

### Guardas del administrador (8)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-USR-01 | Registro de un usuario con correo duplicado | Verificar que no se registra un usuario con un correo duplicado. | Correo ya registrado | El sistema rechaza el alta porque el correo ya está registrado (409). | Pasó |
| UT-USR-02 | Desactivación de la cuenta propia | Verificar que el administrador no puede desactivar su propia cuenta. | Administrador autenticado sobre sí mismo | El sistema rechaza la desactivación de la cuenta propia (422). | Pasó |
| UT-USR-03 | Eliminación de la cuenta propia | Verificar que el administrador no puede eliminar su propia cuenta. | Administrador autenticado sobre sí mismo | El sistema rechaza la eliminación de la cuenta propia (422). | Pasó |
| UT-USR-04 | Retiro del rol de administrador propio | Verificar que el administrador no puede quitarse su propio rol. | Cambio de rol sobre sí mismo | El sistema rechaza quitarse el rol de administrador (422). | Pasó |
| UT-USR-05 | Cambio del rol de otro usuario | Verificar que el administrador puede cambiar el rol de otro usuario. | Administrador y otro usuario | El rol del otro usuario se actualiza sin errores. | Pasó |
| UT-USR-06 | Actualización de un usuario inexistente | Verificar que actualizar un usuario inexistente responde 404. | `userId=9999` | El sistema responde que el usuario no existe (404). | Pasó |
| UT-USR-07 | Actualización con un correo de otro usuario | Verificar que no se puede editar un usuario con un correo de otro. | Correo de otro usuario | El sistema rechaza la edición porque el correo pertenece a otro usuario (409). | Pasó |
| UT-USR-08 | Listado de técnicos activos por área | Verificar que el listado de técnicos por área solo incluye activos. | Área con dos técnicos activos y uno inactivo | El listado incluye solo los técnicos activos del área. | Pasó |

### Evidencias (5)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-EVI-01 | Carga de un archivo nulo o vacío | Verificar que un archivo nulo o vacío se rechaza. | `null` o archivo de 0 bytes | El sistema rechaza el archivo nulo o vacío (422). | Pasó |
| UT-EVI-02 | Carga de un archivo con extensión no permitida | Verificar que una extensión no permitida se rechaza. | `evidencia.txt` | El sistema rechaza la extensión no permitida (422). | Pasó |
| UT-EVI-03 | Carga de un archivo con tipo MIME incoherente | Verificar que un tipo MIME incoherente se rechaza. | `.pdf` con `text/plain` | El sistema rechaza el archivo porque el tipo MIME no corresponde (422). | Pasó |
| UT-EVI-04 | Carga de un archivo con extensión en mayúsculas | Verificar que una extensión en mayúsculas se acepta. | `FOTO.PNG` | El sistema acepta la extensión en mayúsculas y procesa el archivo. | Pasó |
| UT-EVI-05 | Carga de una evidencia válida | Verificar que una evidencia válida se guarda con sus datos. | PNG o PDF válido | La evidencia se guarda con su URL, nombre, tipo y tamaño. | Pasó |

### Dashboard (5)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-DSH-01 | Dashboard sin solicitudes | Verificar que el dashboard devuelve cero cuando no hay solicitudes. | Lista vacía | Todos los indicadores quedan en cero, sin división por cero. | Pasó |
| UT-DSH-02 | Conteo de pendientes y atendidas | Verificar que pendientes y atendidas se cuentan según el estado. | Solicitudes en distintos estados | Pendientes excluye CERRADA y atendidas cuenta EN_ATENCION, RESUELTA y CERRADA. | Pasó |
| UT-DSH-03 | Conteo de solicitudes vencidas | Verificar que solo las solicitudes abiertas con plazo vencido cuentan como vencidas. | Fecha pasada y abierta; pasada y cerrada; sin fecha | Solo cuenta la solicitud abierta con plazo vencido; no la cerrada ni la que no tiene fecha. | Pasó |
| UT-DSH-04 | Cálculo de porcentaje resuelto y tiempo promedio | Verificar el porcentaje resuelto y el tiempo promedio de atención. | Dos resueltas de cuatro; una en 10 h y otra en 20 h | El porcentaje resuelto es 50.0 % y el tiempo promedio es 15.0 h, con un decimal. | Pasó |
| UT-DSH-05 | Agrupación por categoría, prioridad y responsable | Verificar los desgloses por categoría, prioridad y responsable. | Solicitudes con categoría, prioridad y responsable | Los conteos por categoría, prioridad y responsable son correctos y están ordenados de mayor a menor. | Pasó |

### JWT (5)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-JWT-01 | Generación de un token con claims | Verificar que el token se firma e incluye los claims esperados. | Usuario activo con id y correo | El token incluye el correo, el id, la fecha de emisión y la expiración. | Pasó |
| UT-JWT-02 | Extracción del correo desde el token | Verificar que el correo se extrae correctamente del token. | Token válido | El sistema devuelve el correo del usuario. | Pasó |
| UT-JWT-03 | Rechazo de un token expirado | Verificar que un token expirado se rechaza. | Token con expiración pasada | El sistema rechaza el token porque está expirado. | Pasó |
| UT-JWT-04 | Rechazo de un token con firma incorrecta | Verificar que un token con otra firma se rechaza. | Token firmado con otra clave | El sistema rechaza el token porque la firma no corresponde. | Pasó |
| UT-JWT-05 | Rechazo de una cadena sin formato JWT | Verificar que una cadena sin formato JWT se rechaza. | Cadena sin formato JWT | El sistema rechaza la cadena porque no tiene formato JWT. | Pasó |

### Filtro JWT (3)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-FIL-01 | Autenticación con un token válido | Verificar que un token válido autentica al usuario con su rol. | `Bearer` con token válido | El sistema autentica al usuario y deja su rol en el contexto. | Pasó |
| UT-FIL-02 | Token inválido sin autenticación | Verificar que un token inválido no autentica y la cadena continúa. | `Bearer` con token alterado | El sistema deja el contexto vacío y continúa la cadena de filtros. | Pasó |
| UT-FIL-03 | Usuario inactivo sin autenticación | Verificar que un usuario inactivo no se autentica. | Token válido de usuario con `activo=false` | El sistema no autentica al usuario porque está inactivo. | Pasó |

### Catálogos (4)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-CAT-01 | Registro de un área con código duplicado | Verificar que no se crea un área con un código duplicado. | Área con código existente | El sistema rechaza el área porque el código ya existe (409). | Pasó |
| UT-CAT-02 | Registro de un área con nombre duplicado | Verificar que no se crea un área con un nombre duplicado. | Área con nombre existente | El sistema rechaza el área porque el nombre ya existe (409). | Pasó |
| UT-CAT-03 | Registro de una prioridad con nivel duplicado | Verificar que no se crea una prioridad con un nivel duplicado. | Prioridad con nivel existente | El sistema rechaza la prioridad porque el nivel ya existe (409). | Pasó |
| UT-CAT-04 | Actualización de un catálogo inexistente | Verificar que actualizar un catálogo inexistente responde 404. | `id=9999` en área, categoría o prioridad | El sistema responde que el catálogo no existe (404). | Pasó |

### Código de solicitud (1)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado (Pasó / Falló) |
|---|---|---|---|---|---|
| UT-SOL-17 | Consecutivo anual del código de solicitud | Verificar que el código de solicitud avanza con el consecutivo del año. | Sin solicitudes del año; luego una `SOL-2026-000001` | La primera alta genera el consecutivo 000001 y la segunda el 000002. | Pasó |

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
| INT-11 | Migraciones Flyway | Verificar que las migraciones se aplican sobre una base vacía. | Base MySQL 8.4 vacía; migraciones `V1` a `V6`. | Flyway aplica V1 a V6 sobre una base vacía y Hibernate valida el esquema. | Pasó |
| INT-12 | Filtro JWT con seguridad real | Verificar el filtro JWT con la cadena de seguridad completa. | `GET /api/auth/perfil` con token válido y con token inválido. | El token válido autentica la petición y el inválido responde 401. | Pasó |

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

La implementación de la ERS 1.2 agregó los siguientes grupos. Todos se ejecutaron en la corrida de 200 pruebas.

### Plazos, políticas y calendario

| ID | Título | Resultado esperado | Estado |
|---|---|---|---|
| UT-SLA-01 | Caso de HU-30 | Viernes 26/06/2026 a las 16:00 con cuatro horas hábiles y el lunes 29/06 feriado vence el martes 30/06 a las 11:00. | Pasó |
| UT-SLA-02 a UT-SLA-10 | Aritmética hábil | Fuera de horario, pausa del mediodía, suma de tramos, revisión de 24 horas, regla por categoría, vencimiento y regla ausente. | Pasó |
| UT-POL-01 a UT-POL-06 | Políticas | Versión `max + 1`, administrador autenticado, política incompleta, horas no positivas, horario inválido y versión vigente. | Pasó |
| UT-FER-01 a UT-FER-06 | Calendario | Alta de versión, `DELETE` semántico, fecha inexistente, calendario vacío y fechas repetidas. | Pasó |
| INT-21 | Plazo de HU-30 | El detalle devuelve `limiteRevision` y `limiteResolucion` calculados con el feriado. | Pasó |
| INT-22 | Clasificación | Pasa a `EN_EVALUACION`, registra historial y recalcula el límite con la prioridad elegida. | Pasó |
| INT-23 | Versiones | Una política nueva no cambia el plazo de las solicitudes viejas; la base conserva `politica_id` y `calendario_version`. | Pasó |
| INT-24 | Política incompleta | Responde 400. | Pasó |
| INT-25 | Calendario | El administrador consulta y crea versiones; el supervisor recibe 403. | Pasó |

### Registro público y duplicados

| ID | Título | Resultado esperado | Estado |
|---|---|---|---|
| UT-DUP-01 a UT-DUP-12 | Normalización y vínculo | Tildes, puntuación, espacios, coincidencia, autorreferencia, otro dueño, principal duplicada, distinta redacción con la misma categoría, categoría distinta, categoría pendiente, ciclo y cierre. | Pasó |
| UT-USR-09 y UT-USR-10 | Registro público | Fuerza `SOLICITANTE`, conserva el vínculo y rechaza el correo repetido. | Pasó |
| INT-15 e INT-16 | Registro público | 201 con rol `SOLICITANTE` aunque se envíe otro rol; 409 con correo repetido. | Pasó |
| INT-17 a INT-20 | Prevención | 409 con `codigo`, `solicitudExistenteId` y `solicitudExistenteCodigo`; normaliza y no bloquea ubicaciones, solicitantes ni solicitudes cerradas distintas. | Pasó |

### Calidad, avisos y dashboard

| ID | Título | Resultado esperado | Estado |
|---|---|---|---|
| UT-CAL-01 a UT-CAL-09 | Calificación | Dueño, ventana de 168 horas, bloqueo en reapertura, exclusión de duplicadas y nota baja con revisión. | Pasó |
| UT-REV-01 a UT-REV-06 | Revisión | 16 horas hábiles, una sola tarea abierta, cierre con causa y acción. | Pasó |
| UT-NOT-01 a UT-NOT-08 | Avisos | Solo el destinatario, lectura propia y deduplicación por `claveEvento`. | Pasó |
| INT-27 a INT-31 | Flujo de calidad | Nota baja con revisión y aviso, privacidad, edición con historial y rechazo fuera de plazo o en duplicadas. | Pasó |
| UT-DSH-01 a UT-DSH-06 | Dashboard | Pendientes, atendidas, vencidas, promedio hábil, satisfacción y participación. | Pasó |
| INT-08 e INT-26 | Dashboard con datos | Excluye duplicadas y devuelve `null` cuando no hay calificaciones o atendidas. | Pasó |

### Reapertura, reasignación y duplicado

| ID | Título | Resultado esperado | Estado |
|---|---|---|---|
| UT-REA-01 a UT-REA-07 | Reapertura | Solo el dueño en `RESUELTA`, una pendiente, aprobación con copia y rechazo con motivo. | Pasó |
| INT-32 | Aprobar | Conserva solución y técnico anterior, vuelve a `EN_ATENCION` y exige una nueva solución. | Pasó |
| INT-33 | Rechazar | Mantiene `RESUELTA` y permite cerrar con `tipoCierre = RESUELTA`. | Pasó |
| INT-34 | Cierre bloqueado | Una reapertura pendiente impide cerrar. | Pasó |
| INT-35 | Reasignación | Conserva estado y `limiteResolucion`. | Pasó |
| INT-36 e INT-37 | Duplicado | Cierra con `tipoCierre = DUPLICADA`, excluye del dashboard y rechaza autorreferencia o principal ajena. | Pasó |
| INT-44 | Duplicado con distinta redacción | Mismo solicitante y categoría, títulos distintos; responde 200 y cierra como `DUPLICADA`. | Pasó |

### API

| ID | Título | Resultado esperado | Estado |
|---|---|---|---|
| API-21 | Registro público | Responde 201 sin token. | Pasó |
| API-22 y API-23 | Administración | El supervisor recibe 403 en políticas y feriados. | Pasó |
| API-24 y API-25 | Calidad | El técnico recibe 403 en revisiones y el supervisor en calificación. | Pasó |
| API-26 y API-27 | Duplicado y avisos | El técnico recibe 403 al confirmar duplicados; los avisos exigen autenticación. | Pasó |

## Fase IV: brechas del SRS (planificación 4/12/2026)

Los casos de esta sección quedan en `Pendiente` hasta implementar la regla y ejecutar la prueba.

### Reapertura: ventana de decisión (RN-016)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| UT-REA-10 | Decisión dentro de la ventana | Verificar que el supervisor puede aprobar una reapertura dentro de las 24 horas hábiles de revisión. | Solicitud `RESUELTA` con `resueltaEn` 06/07/2026 08:00 y `limiteRevision` 08/07/2026 16:00; decisión `APROBAR` a las 15:00. | La reapertura queda `APROBADA`, la solicitud vuelve a `EN_ATENCION` y conserva la solución anterior. | Pasó |
| UT-REA-11 | Decisión después de la ventana | Verificar que el supervisor no puede aprobar una reapertura vencida. | Misma solicitud; decisión `APROBAR` a las 16:01. | El sistema rechaza la decisión con 422 y la solicitud sigue en `RESUELTA` con la reapertura `PENDIENTE`. | Pasó |
| UT-REA-12 | Decisión en el límite | Verificar el borde de la ventana de 24 horas hábiles. | Misma solicitud; decisión `RECHAZAR` a las 16:00 exactas. | El sistema acepta la decisión porque el límite es inclusivo y la reapertura queda `RECHAZADA`. | Pasó |
| UT-REA-13 | Reapertura inexistente | Verificar que una decisión sobre una reapertura que no existe responde 404. | `reaperturaId = 9999` en una solicitud `RESUELTA`; decisión `APROBAR`. | El sistema responde 404 y no cambia el estado de la solicitud. | Pasó |
| INT-38 | Reapertura vencida por API | Verificar el rechazo de una decisión vencida con la cadena completa. | `PUT /api/solicitudes/{id}/reaperturas/{reaperturaId}` después del límite; token de supervisor. | Responde 422 y la reapertura sigue `PENDIENTE`. | Pasó |
| API-28 | Contrato de la decisión vencida | Verificar el código y el mensaje de error de la decisión vencida. | Misma petición que INT-38. | Responde 422 con el mismo formato de error y un mensaje sobre el plazo de revisión. | Pasó |

### Revisiones: aviso de vencimiento (RN-019)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| UT-REV-07 | Aviso de revisión vencida | Verificar que el scheduler avisa a los supervisores cuando una revisión supera su plazo. | Revisión abierta con `venceEn` 06/07/2026 10:00; ejecución a las 11:00; dos supervisores activos. | Cada supervisor activo recibe un aviso `REVISION_VENCIDA` para la solicitud. | Pasó |
| UT-REV-08 | Revisión vigente sin aviso | Verificar que una revisión dentro del plazo no genera aviso. | Revisión abierta con `venceEn` 06/07/2026 12:00; ejecución a las 11:00. | No se crea ningún aviso. | Pasó |
| UT-REV-09 | Aviso idempotente | Verificar que dos ejecuciones no duplican el aviso. | Misma revisión vencida; dos ejecuciones consecutivas del scheduler. | Existe un solo aviso por supervisor y revisión. | Pasó |
| UT-NOT-11 | Contenido del aviso | Verificar el tipo y el mensaje del aviso de revisión vencida. | Aviso generado por UT-REV-07. | El tipo es `REVISION_VENCIDA` y el mensaje identifica la solicitud y la revisión vencida. | Pasó |
| UT-NOT-12 | Destinatarios del aviso | Verificar que solo los supervisores reciben el aviso. | Revisión vencida; solicitante, técnico, supervisor y administrador. | Solo los supervisores activos reciben el aviso. | Pasó |
| INT-39 | Scheduler y notificaciones | Verificar el aviso de revisión vencida con la base real. | Revisión abierta vencida; ejecución del scheduler; consulta de notificaciones. | El supervisor ve el aviso en `GET /api/notificaciones` y el solicitante no. | Pasó |
| API-29 | Consulta del aviso | Verificar el aviso de revisión vencida por API. | `GET /api/notificaciones` con token de supervisor y de solicitante. | El supervisor recibe `REVISION_VENCIDA`; el solicitante solo recibe sus avisos. | Pasó |

### Historial de asignaciones (RF-022)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| UT-HIS-01 | Historial con estados y asignaciones | Verificar que el historial mezcla ambos tipos de evento en orden cronológico. | Solicitud con un cambio de estado, una asignación y una reasignación. | Los eventos aparecen ordenados por fecha e incluyen `tipo = ESTADO` y `tipo = ASIGNACION`. | Pasó |
| UT-HIS-02 | Datos de la asignación | Verificar que cada evento de asignación identifica técnico, supervisor y fechas. | Asignación activa y asignación finalizada. | El evento incluye `tecnicoId`, `tecnicoNombre`, `asignadaEn` y `finalizadaEn`. | Pasó |
| UT-HIS-03 | Historial sin asignaciones | Verificar que una solicitud sin asignaciones solo muestra cambios de estado. | Solicitud `REGISTRADA` sin asignación. | El historial no falla y no contiene eventos de asignación. | Pasó |
| INT-40 | Historial tras reasignar | Verificar el historial con dos asignaciones persistidas. | Asignar, reasignar y consultar `GET /api/solicitudes/{id}/historial`. | Aparecen dos eventos de asignación con sus técnicos y fechas. | Pasó |
| API-30 | Contrato del historial | Verificar los campos nuevos del historial. | Misma consulta que INT-40. | Cada evento incluye `tipo`, `actorId`, `actorNombre`, `cambiadoEn` y, si aplica, `tecnicoId`, `tecnicoNombre`, `asignadaEn` y `finalizadaEn`. | Pasó |

### Dashboard por estado y responsable (RF-035)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| UT-DSH-07 | Filtro por estado | Verificar que los indicadores se recalculan para un estado. | Solicitudes en `EN_ATENCION`, `RESUELTA` y `CERRADA`; filtro `estado=EN_ATENCION`. | Solo cuenta las solicitudes en `EN_ATENCION` y sus indicadores asociados. | Pasó (INT-41) |
| UT-DSH-08 | Filtro por responsable | Verificar que los indicadores se recalculan para un técnico. | Dos técnicos con asignaciones activas; filtro `responsableId` de uno. | Solo cuenta las solicitudes con asignación activa de ese técnico. | Pasó (INT-41) |
| UT-DSH-09 | Filtros combinados | Verificar la intersección de estado, responsable, fecha, categoría y prioridad. | Solicitudes que cumplen solo parte de los filtros; todos los filtros juntos. | Devuelve únicamente las solicitudes que cumplen todos los criterios. | Pasó (INT-41) |
| INT-41 | Dashboard filtrado por API | Verificar los filtros nuevos con datos persistidos. | `GET /api/dashboard?estado=EN_ATENCION&responsableId={id}`; token de supervisor. | Los indicadores corresponden al subconjunto filtrado. | Pasó |
| API-31 | Estado inválido | Verificar el rechazo de un estado que no existe. | `GET /api/dashboard?estado=INVENTADO`; token de supervisor. | Responde 400 con el formato de error habitual. | Pasó |

### Plazo incumplido (RF-043)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| UT-SOL-18 | Plazo de revisión vencido | Verificar el booleano en una solicitud abierta. | Solicitud `REGISTRADA` con `limiteRevision` 06/07/2026 10:00; ahora 11:00. | `plazoIncumplido = true`. | Pasó |
| UT-SOL-19 | Plazo de revisión vigente | Verificar el booleano antes del vencimiento. | Misma solicitud; ahora 09:00. | `plazoIncumplido = false`. | Pasó |
| UT-SOL-20 | Plazo histórico al cerrar | Verificar que el cierre conserva el incumplimiento y que la duplicada no lo hereda. | Cerrada por resolución después del límite; cerrada a tiempo; cerrada como duplicada. | La cerrada tarde devuelve `true`; la cerrada a tiempo y la duplicada devuelven `false`. | Pasó |
| INT-42 | Plazo incumplido por API | Verificar el booleano en el detalle y el listado. | `GET /api/solicitudes/{id}` y `GET /api/solicitudes` con una solicitud vencida. | Ambos devuelven `plazoIncumplido = true`. | Pasó |
| API-32 | Contrato del booleano | Verificar el nombre y el tipo del campo. | Detalle de una solicitud con y sin incumplimiento. | El campo `plazoIncumplido` es booleano y siempre está presente. | Pasó |

### Autor de la calificación (RN-017)

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| UT-CAL-10 | Autor en el historial | Verificar que cada entrada del historial identifica al autor. | Calificación inicial y edición por el solicitante dueño. | Cada entrada incluye `autorId` y `autorNombre` del solicitante. | Pasó |
| UT-CAL-11 | Calificación ajena | Verificar que otro solicitante no puede calificar. | Solicitud de otro solicitante; token de un solicitante distinto. | El sistema rechaza la operación con 403. | Pasó (UT-CAL-02) |
| UT-CAL-12 | Edición conserva el autor | Verificar que editar la nota mantiene el mismo autor y agrega una entrada. | Calificación inicial y edición dentro de las 168 horas. | El historial conserva el autor y registra la nueva nota y fecha. | Pasó |
| INT-43 | Autor por API | Verificar el historial de calificación con datos persistidos. | `GET /api/solicitudes/{id}/calificacion`; token del dueño y del supervisor. | El historial devuelve el autor en cada entrada. | Pasó |
| API-33 | Contrato del autor | Verificar los campos nuevos de la calificación. | Misma consulta que INT-43. | Cada entrada incluye `autorId`, `autorNombre`, `nota`, `comentario` y `creadoEn`. | Pasó |

### Actualización del 4/12/2026

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| UT-REA-08 | Id de la reapertura pendiente | Verificar que el detalle devuelve el id de la reapertura pendiente. | Solicitud `RESUELTA` con reapertura `PENDIENTE`. | `reaperturaPendiente = true` y `reaperturaId` es el id de la reapertura. | Pasó |
| UT-REA-09 | Sin reapertura pendiente | Verificar que el detalle devuelve `null` cuando no hay reapertura. | Solicitud sin reapertura pendiente. | `reaperturaPendiente = false` y `reaperturaId = null`. | Pasó |
| UT-NOT-09 | Aviso a todos los supervisores | Verificar que el scheduler notifica a cada supervisor activo. | Solicitud vencida y dos supervisores activos. | Cada supervisor recibe su aviso. | Pasó |
| UT-NOT-10 | Sin aviso sin vencidas | Verificar que el scheduler no crea avisos sin solicitudes vencidas. | Ninguna solicitud vencida. | No se crea ningún aviso. | Pasó |
| UT-DSH-10 | Indicador de duplicadas | Verificar que el dashboard informa las duplicadas por separado. | Solicitudes normales y una confirmada como duplicada. | `duplicadas` cuenta la duplicada y `total` no la incluye. | Pasó |
