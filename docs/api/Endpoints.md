# API de SIGSU

Documentación de los 52 endpoints del backend y de las reglas de contrato de la ERS 1.2. La referencia interactiva está en `/swagger-ui.html` y el documento OpenAPI en `/v3/api-docs`.

## Autenticación

El login devuelve un JWT en `Authorization: Bearer <token>`. El token no lleva el rol: se carga de la base en cada petición. `POST /api/auth/registro` es público y siempre crea una cuenta con rol `SOLICITANTE`, aunque el cuerpo incluya otro rol.

## Endpoints

### Acceso y usuarios

| Método y ruta | Rol | Descripción |
|---|---|---|
| `POST /api/auth/login` | Público | Inicia sesión y devuelve el token |
| `POST /api/auth/registro` | Público | Crea una cuenta de solicitante con su vínculo |
| `POST /api/auth/logout` | Autenticado | Responde 204 sin invalidar el token |
| `GET /api/auth/perfil` | Autenticado | Devuelve el usuario autenticado |
| `POST /api/usuarios` | Administrador | Alta administrativa con rol |
| `GET /api/usuarios` | Administrador | Lista todos los usuarios |
| `GET /api/usuarios/tecnicos` | Supervisor, administrador | Lista técnicos activos |
| `GET /api/usuarios/roles` | Autenticado | Lista los roles |
| `PUT /api/usuarios/{id}` | Administrador | Actualiza los datos |
| `DELETE /api/usuarios/{id}` | Administrador | Elimina un usuario sin actividad |
| `PUT /api/usuarios/{id}/rol` | Administrador | Cambia el rol |

### Solicitudes

| Método y ruta | Rol | Descripción |
|---|---|---|
| `POST /api/solicitudes` | Solicitante | Registra la solicitud, aplica la política y el calendario vigentes y busca duplicados |
| `GET /api/solicitudes` | Autenticado | Lista según el rol y los filtros |
| `GET /api/solicitudes/{id}` | Autenticado | Detalle con plazos, calificación y reapertura |
| `GET /api/solicitudes/codigo/{codigo}` | Autenticado | Detalle por código |
| `PUT /api/solicitudes/{id}/clasificacion` | Supervisor | Clasifica y pasa a `EN_EVALUACION` |
| `PUT /api/solicitudes/{id}/estado` | Supervisor, técnico | Aplica una transición válida |
| `PUT /api/solicitudes/{id}/duplicado` | Supervisor | Confirma la principal y cierra la duplicada |
| `GET /api/solicitudes/{id}/historial` | Autenticado | Historial de estados |
| `GET /api/solicitudes/estados` | Autenticado | Lista los estados |
| `POST /api/solicitudes/{id}/seguimientos` | Autenticado | Agrega un comentario o una acción |
| `GET /api/solicitudes/{id}/seguimientos` | Autenticado | Lista los seguimientos |
| `POST /api/solicitudes/{id}/evidencias` | Autenticado | Adjunta una evidencia |
| `GET /api/solicitudes/{id}/evidencias` | Autenticado | Lista las evidencias |

### Asignaciones, calidad y reapertura

| Método y ruta | Rol | Descripción |
|---|---|---|
| `POST /api/solicitudes/{id}/asignaciones` | Supervisor | Asigna o reasigna un técnico |
| `POST /api/solicitudes/{id}/calificacion` | Solicitante dueño | Registra la primera nota |
| `GET /api/solicitudes/{id}/calificacion` | Solicitante dueño, supervisor | Nota vigente e historial |
| `PUT /api/solicitudes/{id}/calificacion` | Solicitante dueño | Edita dentro del plazo |
| `POST /api/solicitudes/{id}/reaperturas` | Solicitante dueño | Pide la reapertura |
| `PUT /api/solicitudes/{id}/reaperturas/{reaperturaId}` | Supervisor | Aprueba o rechaza con motivo |
| `GET /api/revisiones` | Supervisor | Revisiones abiertas por nota baja |
| `PUT /api/revisiones/{id}` | Supervisor | Cierra la revisión con causa y acción |

### Notificaciones

| Método y ruta | Rol | Descripción |
|---|---|---|
| `GET /api/notificaciones` | Autenticado | Avisos del usuario autenticado |
| `PUT /api/notificaciones/{id}/leida` | Autenticado dueño | Marca el aviso como leído |

### Catálogos y configuración

| Método y ruta | Rol | Descripción |
|---|---|---|
| `GET /api/areas`, `GET /api/categorias`, `GET /api/prioridades` | Autenticado | Catálogos activos con descripción |
| `POST`, `PUT`, `DELETE` de `/api/areas`, `/api/categorias`, `/api/prioridades` | Administrador | Gestión de catálogos |
| `GET /api/politicas` | Administrador | Política vigente con sus 15 plazos |
| `POST /api/politicas` | Administrador | Crea una versión inmutable |
| `GET /api/feriados` | Administrador | Calendario vigente |
| `POST /api/feriados` | Administrador | Crea una versión con la lista completa |
| `DELETE /api/feriados/{fecha}` | Administrador | Crea una versión sin esa fecha |

### Dashboard

| Método y ruta | Rol | Descripción |
|---|---|---|
| `GET /api/dashboard` | Supervisor, administrador | Indicadores operativos y de satisfacción |

## Duplicados

Al registrar, el sistema normaliza título y ubicación, bloquea la fila del solicitante y busca otra solicitud suya en `REGISTRADA`, `EN_EVALUACION`, `ASIGNADA` o `EN_ATENCION`. Si coincide, responde 409:

```json
{
  "timestamp": "2026-11-27T10:15:30-05:00",
  "status": 409,
  "error": "Conflict",
  "message": "Ya existe una solicitud activa con el mismo título y ubicación",
  "path": "/api/solicitudes",
  "codigo": "SOLICITUD_DUPLICADA",
  "solicitudExistenteId": 12,
  "solicitudExistenteCodigo": "SOL-2026-000012",
  "requestId": "2e253cb1-7e81-4dda-9266-2506952b0071",
  "details": []
}
```

Todas las respuestas de error incluyen `requestId`, el mismo valor del encabezado `X-Request-Id`, para buscar la petición en los logs y trazas.

La confirmación por el supervisor exige una principal del mismo solicitante y, cuando ambas solicitudes ya están clasificadas, la misma categoría. El título puede estar redactado distinto porque el supervisor valida el asunto con el motivo. Rechaza autorreferencias, ciclos y principales duplicadas, y cierra la duplicada con `tipoCierre = DUPLICADA` sin borrar evidencias ni historial.

## Plazos, políticas y calendario

- El horario hábil es de lunes a viernes, de 08:00 a 12:00 y de 13:00 a 17:00, en `America/Lima`.
- Se guardan instantes en UTC y se presentan con offset `-05:00`.
- La política activa es la de mayor `version` con `vigenteDesde <= ahora`, y no existe una columna `activa`.
- Cada solicitud guarda `politicaId` y `calendarioVersion` al registrarse. Una política o un calendario nuevos solo afectan a las solicitudes nuevas.
- `limiteRevision` es el vencimiento del estado actual, y en `RESUELTA` es el plazo de revisión de 24 horas hábiles.
- `limiteResolucion` suma los cuatro primeros tramos desde el registro. Antes de clasificar se aplica `MEDIA`.
- `CERRADA` no tiene plazo.

## Satisfacción y participación

- `calificacionPromedio` es `null` cuando no hay calificaciones y se muestra con un decimal cuando existe al menos una.
- `totalCalificaciones` cuenta las solicitudes con nota vigente y cada solicitud aporta solo su última fila.
- `porcentajeParticipacion` es `null` cuando `totalAtendidas` es cero y vale `0.0` si hay atendidas y ninguna calificación.
- `calificacionPorResponsable` agrupa por el técnico que resolvió y usa la nota vigente.
- Las solicitudes con `tipoCierre = DUPLICADA` se excluyen de todos los indicadores.

## Verificación

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./mvnw -B clean test
```

La corrida del 4/12/2026 dejó 245 pruebas en verde. La aplicación arrancó contra la base recreada de Clever Cloud, Flyway aplicó V1 a V6 y `ddl-auto: validate` pasó.
