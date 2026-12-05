# DAST

Objetivo: escanear la aplicación en ejecución para encontrar problemas de configuración, autenticación, inyección y exposición de endpoints.

Alcance: backend local con el `Dockerfile`, MySQL 8.4 y datos semilla. No se ejecuta un escaneo activo contra Render ni contra la base de la demo.

Herramienta: OWASP ZAP, con escaneo baseline y escaneo autenticado sobre el documento OpenAPI. La autenticación usa un token Bearer obtenido con `POST /api/auth/login`.

Resultado: el entorno y el workflow ya están en el repositorio. La primera corrida queda pendiente.

Ejecución local: `bash scripts/dast/run.sh`. Workflow: `.github/workflows/dast.yml`.

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| DAST-01 | Baseline sin autenticación | Verificar la superficie pública. | `zap-baseline.py` contra `http://localhost:8080`; endpoints públicos, Swagger y health. | Sin hallazgos altos o críticos; los informativos quedan documentados. | Pendiente |
| DAST-02 | Escaneo autenticado de supervisor | Verificar los endpoints de supervisión con sesión real. | OpenAPI importado en ZAP; token de supervisor; escaneo pasivo y activo. | Sin hallazgos altos o críticos; los hallazgos de configuración se trian. | Pendiente |
| DAST-03 | Escaneo autenticado de solicitante | Verificar los endpoints del solicitante con sesión real. | Token de solicitante; solicitud propia y recursos asociados. | Sin hallazgos altos o críticos; no se accede a recursos de otros usuarios. | Pendiente |
| DAST-04 | Autenticación y sesión | Verificar el manejo del token y del logout. | Token válido, token expirado, token alterado y logout. | El token alterado o vencido recibe 401; el logout responde 204 y el token vigente se documenta como riesgo aceptado. | Pendiente |
| DAST-05 | Configuración y exposición | Verificar cabeceras, CORS, Swagger y actuator. | Peticiones a `/v3/api-docs`, `/swagger-ui.html`, `/actuator/health` y `/actuator/env`. | Swagger y health responden según la configuración; actuator sensible queda cerrado; CORS solo permite el origen configurado. | Pendiente |
| DAST-06 | Triaje de hallazgos | Verificar que cada hallazgo tiene decisión. | Reporte HTML y JSON de ZAP. | Cada hallazgo queda como corregido, falso positivo o riesgo aceptado con su razón. | Pendiente |

## Hallazgos

| ID | Hallazgo | Severidad | URL o endpoint | Evidencia | Estado |
|---|---|---|---|---|---|
| | | | | | |
