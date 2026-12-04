# SAST

Objetivo: analizar estáticamente el código, las dependencias y los secretos del backend antes de cada entrega.

Alcance: repositorio `sigsu-backend`, rama `test`, historial completo de Git y dependencias de Maven.

Herramientas: CodeQL para Java, Trivy para dependencias, secretos y configuración, y Gitleaks para el historial. Los reportes se publican como SARIF y se guardan como artefactos de GitHub Actions.

Resultado: el workflow `security.yml` ya está en el repositorio. Los casos quedan en `Pendiente` hasta la primera corrida en GitHub Actions.

| ID | Título | Objetivo | Datos de entrada | Resultado esperado | Estado |
|---|---|---|---|---|---|
| SAST-01 | CodeQL Java | Verificar que el código no tiene hallazgos altos o críticos. | `github/codeql-action` con `languages: java-kotlin`, consultas `security-extended` y build con `./mvnw -B -DskipTests package`. | El análisis termina y no deja hallazgos altos o críticos sin triaje. | Pendiente |
| SAST-02 | Dependencias con Trivy | Verificar las vulnerabilidades de las dependencias. | `trivy fs --scanners vuln` sobre `pom.xml` y el repositorio. | Sin vulnerabilidades altas o críticas con corrección disponible; las demás quedan documentadas. | Pendiente |
| SAST-03 | Secretos con Trivy | Verificar que no hay secretos en el árbol de trabajo. | `trivy fs --scanners secret`. | No encuentra `JWT_SECRET`, contraseñas de base ni claves de Cloudinary reales. | Pendiente |
| SAST-04 | Configuración con Trivy | Verificar Dockerfile, workflows y configuración. | `trivy fs --scanners misconfig`. | Los hallazgos altos se corrigen o se documentan con su razón. | Pendiente |
| SAST-05 | Historial con Gitleaks | Verificar que no hay secretos commiteados. | `gitleaks detect --source . --redact`. | No hay secretos reales; las claves de prueba de `application-test.yaml` quedan en la lista permitida. | Pendiente |
| SAST-06 | Publicación de resultados | Verificar que los reportes quedan disponibles para el informe. | Ejecución de `security.yml` en GitHub Actions. | CodeQL, Trivy y Gitleaks publican SARIF o artefactos y el workflow queda en verde o con hallazgos triados. | Pendiente |

## Hallazgos

| ID | Herramienta | Hallazgo | Severidad | Archivo o dependencia | Estado |
|---|---|---|---|---|---|
| | | | | | |
