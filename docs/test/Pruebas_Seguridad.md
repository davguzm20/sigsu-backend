# Pruebas de seguridad

Objetivo: verificar autenticación, autorización, validación de entradas, configuración, manejo de errores y exposición de la API.

Alcance: los 52 endpoints del backend, los cuatro roles y las rutas públicas. Las pruebas se ejecutan con JUnit 5, MockMvc o TestRestTemplate y MySQL 8.4 en Testcontainers. SAST y DAST se documentan en `Pruebas_SAST.md` y `Pruebas_DAST.md`.

Resultado: pendiente de ejecución. Los casos quedan en `Pendiente` hasta implementar las correcciones necesarias.

## Matriz de autorización

| Recurso u operación | Anónimo | Solicitante | Técnico | Supervisor | Administrador |
|---|---|---|---|---|---|
| `POST /api/auth/login` y `POST /api/auth/registro` | Permitido | Permitido | Permitido | Permitido | Permitido |
| `GET /api/auth/perfil` y `POST /api/auth/logout` | 401 | Permitido | Permitido | Permitido | Permitido |
| `GET /api/usuarios`, `POST`, `PUT`, `DELETE` y `PUT /{id}/rol` | 401 | 403 | 403 | 403 | Permitido |
| `GET /api/usuarios/tecnicos` | 401 | 403 | 403 | Permitido | Permitido |
| `GET /api/usuarios/roles` | 401 | Permitido | Permitido | Permitido | Permitido |
| `POST /api/solicitudes` | 401 | Permitido | 403 | 403 | 403 |
| `GET /api/solicitudes` | 401 | Propias | Asignadas | Todas | Todas |
| `GET /api/solicitudes/{id}` y `/codigo/{codigo}` | 401 | Propias | Asignadas | Todas | Todas |
| `PUT /clasificacion`, `PUT /duplicado`, `POST /asignaciones` | 401 | 403 | 403 | Permitido | 403 |
| `PUT /solicitudes/{id}/estado` | 401 | 403 | Transición de técnico | Transición de supervisor | 403 |
| `POST` y `GET /solicitudes/{id}/seguimientos` | 401 | Propias | Asignadas | Todas | Todas |
| `POST` y `GET /solicitudes/{id}/evidencias` | 401 | Propias | Asignadas | Todas | Todas |
| `POST` y `PUT /solicitudes/{id}/calificacion` | 401 | Propias | 403 | 403 | 403 |
| `GET /solicitudes/{id}/calificacion` | 401 | Propias | 403 | Permitido | 403 |
| `POST /solicitudes/{id}/reaperturas` | 401 | Propias | 403 | 403 | 403 |
| `PUT /solicitudes/{id}/reaperturas/{reaperturaId}` | 401 | 403 | 403 | Permitido | 403 |
| `GET` y `PUT /api/revisiones` | 401 | 403 | 403 | Permitido | 403 |
| `GET /api/notificaciones` y `PUT /{id}/leida` | 401 | Propias | Propias | Propias | Propias |
| `GET /api/areas`, `/categorias` y `/prioridades` | 401 | Permitido | Permitido | Permitido | Permitido |
| `POST`, `PUT` y `DELETE` de catálogos | 401 | 403 | 403 | 403 | Permitido |
| `GET` y `POST /api/politicas`; `GET`, `POST` y `DELETE /api/feriados` | 401 | 403 | 403 | 403 | Permitido |
| `GET /api/dashboard` | 401 | 403 | 403 | Permitido | Permitido |
| `GET /actuator/health`, `/v3/api-docs` y `/swagger-ui` | Permitido | Permitido | Permitido | Permitido | Permitido |

## Casos de seguridad

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| SEG-01 | Acceso anónimo | Verificar que las rutas protegidas no se abren sin token. | `GET /api/solicitudes`, `/api/dashboard`, `/api/usuarios` y `/api/notificaciones` sin `Authorization`. | Todas responden 401 con el formato de error habitual. | Pasó |
| SEG-02 | Límites del solicitante | Verificar que el solicitante solo accede a lo propio. | Solicitud, seguimiento, evidencia, calificación y notificación de otro solicitante. | Todas las operaciones ajenas responden 403 o 404 sin filtrar datos. | Pasó |
| SEG-03 | Límites del técnico | Verificar que el técnico solo accede a sus asignaciones. | Solicitud asignada a otro técnico y solicitud sin asignar. | El detalle, los seguimientos y las evidencias ajenas responden 403. | Pasó |
| SEG-04 | Límites del supervisor | Verificar que el supervisor no ejecuta acciones de administrador. | `POST /api/usuarios`, catálogos, políticas y feriados con token de supervisor. | Todas responden 403. | Pasó |
| SEG-05 | Límites del administrador | Verificar que el administrador no ejecuta acciones operativas. | `POST /api/solicitudes`, clasificación, asignación, calificación y reapertura con token de administrador. | Todas responden 403. | Pasó |
| SEG-06 | IDOR de solicitud | Verificar que un id ajeno no se puede consultar. | `GET /api/solicitudes/{id}` con el id de otro solicitante. | Responde 403 o 404 sin devolver el detalle. | Pasó |
| SEG-07 | IDOR de seguimientos | Verificar que los seguimientos ajenos no se filtran. | `GET /api/solicitudes/{id}/seguimientos` con una solicitud ajena. | Responde 403 o 404 sin devolver comentarios. | Pasó |
| SEG-08 | IDOR de evidencias | Verificar que las evidencias ajenas no se filtran. | `GET /api/solicitudes/{id}/evidencias` con una solicitud ajena. | Responde 403 o 404 sin devolver archivos ni URLs. | Pasó |
| SEG-09 | IDOR de calificación | Verificar que la calificación solo la ve el dueño o el supervisor. | `GET /api/solicitudes/{id}/calificacion` con otro solicitante y con un técnico. | El otro solicitante y el técnico reciben 403. | Pasó |
| SEG-10 | IDOR de notificaciones | Verificar que un aviso ajeno no se puede marcar como leído. | `PUT /api/notificaciones/{id}/leida` con el id de otro usuario. | Responde 403 y el aviso no cambia. | Pasó |
| SEG-11 | Inyección en filtros | Verificar que los filtros no aceptan SQL. | `estado`, `categoriaId`, `prioridadId`, `responsableId`, `desde` y `hasta` con comillas, `OR 1=1`, `DROP TABLE` y cadenas largas. | Responde 400 o devuelve una lista vacía sin error de base ni cambios en el esquema. | Pasó |
| SEG-12 | Inyección en textos | Verificar que título, descripción y comentario se guardan como texto. | Título y descripción con `' OR 1=1 --`, `<script>alert(1)</script>` y saltos de línea. | La solicitud se guarda o se rechaza por validación, pero no ejecuta SQL ni devuelve HTML sin escapar. | Pasó |
| SEG-13 | XSS reflejado y almacenado | Verificar que los textos no se devuelven como HTML ejecutable. | Título, descripción, comentario y solución con `<img src=x onerror=alert(1)>`. | La respuesta JSON conserva el texto escapado o lo devuelve como dato, sin ejecutarlo en el cliente. | Pasó |
| SEG-14 | Mass assignment | Verificar que el cliente no puede cambiar campos protegidos. | `POST /api/auth/registro` con `rol`, `activo`, `id`, `passwordHash` y `areaId`; `PUT /api/usuarios/{id}` con `rol` y `activo` desde un no administrador. | El registro fuerza `SOLICITANTE`; los campos no permitidos se ignoran o se rechazan; el no administrador recibe 403. | Pasó |
| SEG-15 | Entradas inválidas | Verificar el rechazo de datos fuera de contrato. | Estado inexistente, id negativo, nota 0 y 6, JSON malformado, `Content-Type` incorrecto y texto de 151 caracteres. | Responde 400 o 422 con el mismo formato de error, sin traza ni detalle interno. | Pasó |
| SEG-16 | Token expirado | Verificar que un token vencido no autentica. | Token con `exp` en el pasado. | Responde 401. | Pasó |
| SEG-17 | Firma incorrecta | Verificar que un token firmado con otra clave no autentica. | Token generado con otro `JWT_SECRET`. | Responde 401. | Pasó |
| SEG-18 | Token malformado o `alg=none` | Verificar que no se aceptan tokens alterados. | Cadena sin formato JWT, token con `alg=none` y token con el payload modificado. | Responde 401. | Pasó |
| SEG-19 | Usuario inactivo | Verificar que un usuario desactivado no usa un token vigente. | Token válido de un usuario con `activo = false`. | Responde 401. | Pasó |
| SEG-20 | Cambio de rol | Verificar que el rol se lee de la base y no del token. | Token emitido como técnico; el administrador cambia el rol a supervisor; se reutiliza el mismo token. | La siguiente petición usa el rol nuevo y respeta sus permisos. | Pasó |
| SEG-21 | CORS permitido | Verificar el origen configurado. | `OPTIONS` con `Origin: http://localhost:5173`. | Devuelve `Access-Control-Allow-Origin` y los métodos permitidos. | Pasó |
| SEG-22 | CORS denegado | Verificar que un origen no configurado no recibe permiso. | `OPTIONS` con `Origin: https://ejemplo.invalido`. | No devuelve `Access-Control-Allow-Origin` o responde 403. | Pasó |
| SEG-23 | Cabeceras de seguridad | Verificar las cabeceras por defecto de Spring Security. | `GET /api/auth/perfil` con token válido. | Incluye `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` y `Cache-Control` con `no-store`. | Pasó |
| SEG-24 | Archivo vacío o nulo | Verificar el rechazo de una evidencia sin contenido. | `POST /api/solicitudes/{id}/evidencias` con archivo nulo o de 0 bytes. | Responde 422 y no guarda evidencia. | Pasó (UT-EVI-01) |
| SEG-25 | Archivo demasiado grande | Verificar el límite de tamaño. | Archivo de 6 MB. | Responde 413 o 422 sin guardar el archivo. | Pendiente (requiere contenedor real) |
| SEG-26 | Extensión no permitida | Verificar el filtro de extensiones. | `evidencia.txt`, `script.sh` y archivo sin extensión. | Responde 422 y no guarda evidencia. | Pasó (API-19) |
| SEG-27 | PNG falso | Verificar que el tipo MIME no basta. | Archivo `.png` con contenido de texto. | Responde 502 o 422 y no guarda evidencia. | Pasó (INT-10) |
| SEG-28 | Nombre malicioso | Verificar que el nombre del archivo no se usa como ruta. | `../../etc/passwd.png` y `foto.png.php`. | El nombre se rechaza o se normaliza; no se escribe fuera de la carpeta ni se ejecuta. | No aplica (Cloudinary usa un publicId generado) |
| SEG-29 | Fuga de errores | Verificar que un error inesperado no expone detalles. | Petición que provoca un fallo controlado o una excepción de storage. | Responde 500 sin stack trace, sin SQL, sin rutas internas y con un mensaje genérico. | Pasó |
| SEG-30 | Límites de contraseña | Verificar la política de contraseñas. | Alta con 7, 8, 72 y 73 caracteres ASCII; el límite de 72 bytes se prueba con una cadena ASCII. | 7 y 73 se rechazan con 400; 8 y 72 se aceptan; el hash nunca se devuelve. | Pasó |
| SEG-31 | Logout y token | Verificar el comportamiento acordado del cierre de sesión. | `POST /api/auth/logout` y reutilización del mismo token. | El logout responde 204 y el token sigue vigente hasta expirar; se documenta como riesgo aceptado. | Pasó |
| SEG-32 | Swagger y actuator | Verificar la exposición de las rutas de soporte. | `GET /v3/api-docs`, `/swagger-ui.html` y `/actuator/health`; `GET /actuator/env` sin token. | Swagger y health responden según la configuración; `/actuator/env` responde 401 o 404. | Pasó |
| SEG-33 | Fuerza bruta en login | Verificar si el login limita intentos fallidos. | Diez intentos fallidos seguidos con el mismo correo y luego el intento correcto. | Si no hay límite, se registra como hallazgo y riesgo aceptado; si se implementa, responde 429. | Hallazgo (sin límite de intentos) |
| SEG-34 | Datos sensibles | Verificar que las respuestas y los logs no filtran secretos. | Revisión de respuestas de usuario, error y logs de arranque. | No aparecen contraseñas, hashes, `JWT_SECRET`, credenciales de base ni tokens completos. | Pasó |
| SEG-35 | Dependencias y secretos | Verificar el análisis de componentes y de historial. | Ejecución de Trivy y Gitleaks. | Sin vulnerabilidades altas o críticas con corrección disponible y sin secretos reales en el repositorio. | Pasó (Security 47447737124) |

## Cobertura OWASP

| Categoría | Casos |
|---|---|
| A01 Broken Access Control | SEG-01 a SEG-10 |
| A02 Cryptographic Failures | SEG-16 a SEG-20, SEG-30 y DAST-02 |
| A03 Injection | SEG-11 a SEG-13 |
| A04 Insecure Design | SEG-31 a SEG-33 y las reglas de negocio de `Pruebas_Unitarias.md`, `Pruebas_API.md` y `Pruebas_Integracion.md` |
| A05 Security Misconfiguration | SEG-21 a SEG-23 y SEG-32 |
| A06 Vulnerable Components | SAST-02 y SAST-03 |
| A07 Identification and Authentication Failures | SEG-16 a SEG-20, SEG-30 y SEG-33 |
| A08 Software and Data Integrity Failures | SAST-01 a SAST-06 |
| A09 Logging and Monitoring Failures | SEG-29 y SEG-34 |
| A10 SSRF | No hay ingesta de URLs del usuario; se documenta en `Pruebas_DAST.md` |

## Hallazgos

| ID | Hallazgo | Severidad | Evidencia | Estado |
|---|---|---|---|---|
| HAL-01 | El login no limita intentos fallidos y no responde 429. | Media | SEG-33 | Riesgo aceptado; se recomienda implementar un límite por IP o correo. |
| HAL-02 | El logout responde 204 y no invalida el token en el servidor. | Media | SEG-31 | Riesgo aceptado por decisión del equipo; el token vive hasta su expiración. |
| HAL-03 | Swagger y `/v3/api-docs` son públicos. | Baja | SEG-32 | Aceptado para la demostración; revisar antes de producción. |
