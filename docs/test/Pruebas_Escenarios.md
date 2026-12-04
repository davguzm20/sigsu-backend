# Escenarios de prueba

| ID | Área | Escenario |
|---|---|---|
| ESC-01 | Acceso | Un usuario inicia sesión con sus credenciales, consulta su perfil y cierra sesión. |
| ESC-02 | Registro y consulta | Un solicitante registra una solicitud, adjunta evidencia, la consulta y la comenta. |
| ESC-03 | Clasificación | Un supervisor clasifica la solicitud con categoría, prioridad y área, y consulta las pendientes de asignar. |
| ESC-04 | Asignación | Un supervisor asigna un técnico y el técnico consulta lo que tiene asignado. |
| ESC-05 | Atención y seguimiento | Un técnico inicia la atención, actualiza el estado, comenta, adjunta evidencia y consulta el historial. |
| ESC-06 | Resolución y cierre | Un técnico registra la solución y marca resuelta; el supervisor revisa y cierra. |
| ESC-07 | Dashboard | Un supervisor consulta los indicadores y los filtra por fecha, categoría y prioridad. |
| ESC-08 | Administración | Un administrador gestiona usuarios, roles, categorías, prioridades, estados y áreas. |
| ESC-09 | Vigencia | El sistema calcula el límite del estado actual y el de resolución con horas hábiles, feriados y la política guardada en la solicitud. |
| ESC-10 | Duplicados | Un envío del mismo solicitante con el mismo título y ubicación devuelve 409. El supervisor confirma como duplicada otra solicitud del mismo solicitante, con distinta redacción y la misma categoría si ambas están clasificadas, y la cierra con `tipoCierre = DUPLICADA`. |
| ESC-11 | Calificación | El solicitante califica del 1 al 5 dentro de las 168 horas y una nota baja genera una revisión de 16 horas hábiles. |
| ESC-12 | Registro público | Un visitante crea su cuenta con nombres, apellidos, correo, contraseña y vínculo; el sistema siempre asigna `SOLICITANTE`. |
| ESC-13 | Calendario y política | El administrador crea versiones inmutables de la política y del calendario; las solicitudes viejas conservan las suyas. |
| ESC-14 | Reapertura | El dueño pide la reapertura de una resuelta y el supervisor la aprueba o rechaza con motivo. |
| ESC-15 | Notificaciones | Cada destinatario consulta solo sus avisos y los marca como leídos. El aviso de cambio de estado nombra el estado nuevo, por ejemplo `La solicitud X pasó a En atención`. |
| ESC-16 | Reasignación | El supervisor reasigna un caso en `ASIGNADA` o `EN_ATENCION` sin cambiar estado ni plazos. |
| ESC-17 | Reapertura vencida | El supervisor intenta decidir una reapertura después de las 24 horas hábiles de revisión y el sistema la rechaza. |
| ESC-18 | Revisión vencida | Una revisión por nota baja supera su plazo de 16 horas hábiles y el sistema avisa a los supervisores. |
| ESC-19 | Historial de asignaciones | El supervisor o el técnico consulta el historial y ve los cambios de estado y las asignaciones en orden cronológico. |
| ESC-20 | Dashboard filtrado | El supervisor filtra los indicadores por estado y por responsable, además de fecha, categoría y prioridad. |
| ESC-21 | Plazo incumplido | El detalle de una solicitud indica si se incumplió el plazo de revisión o de resolución, incluso después del cierre. |
| ESC-22 | Autor de la calificación | El historial de calificación muestra quién calificó, la fecha, la nota y el comentario. |
| ESC-23 | Indicador de duplicadas | El supervisor consulta el dashboard y ve el indicador de duplicadas separado de las demás métricas. |
| ESC-24 | Filtro de reapertura pendiente | El supervisor filtra las solicitudes que tienen una reapertura pendiente y las revisa. |
| ESC-25 | Observabilidad | Ante un incidente, el equipo consulta salud, métricas, dashboard, logs con `requestId`, trazas con `traceId` y el runbook de la alerta para identificar causa y mitigación. |

