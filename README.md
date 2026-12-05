# SIGSU Backend

Backend del Sistema de Gestión de Solicitudes Universitarias (SIGSU). Es una API REST
que permite registrar solicitudes, asignarlas y controlar los plazos de atención (SLA).

## Índice

- [Tecnologías](#tecnologías)
- [Módulos](#módulos)
- [Requisitos](#requisitos)
- [Instalación y Ejecución](#instalación-y-ejecución)
- [Variables de entorno](#variables-de-entorno)
- [Perfiles de Spring](#perfiles-de-spring)
- [Pruebas](#pruebas)
- [Observabilidad](#observabilidad)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Documentación](#documentación)

## Tecnologías

El backend está construido sobre Java 21 y Spring Boot 4.1, con MySQL como base de datos y
Flyway para versionar el esquema. La observabilidad se apoya en un conjunto de herramientas
de código abierto que se levantan con Docker Compose.

| Categoría               | Tecnología                          | Versión / Detalle                  |
|-------------------------|-------------------------------------|------------------------------------|
| Lenguaje                | Java                                | 21                                 |
| Framework               | Spring Boot                         | 4.1                                |
| Base de datos           | MySQL                               | 8.4                                |
| Migraciones             | Flyway                              | Versionado del esquema             |
| Autenticación           | JWT                                 | API REST sin estado                |
| Almacenamiento de archivos | Cloudinary                       | Servicio externo de archivos       |
| Build                   | Maven                               | Maven Wrapper (`./mvnw`)           |
| Documentación de la API | Swagger UI (OpenAPI)                | `/swagger-ui.html`                 |
| Pruebas de integración  | Testcontainers                      | Requiere Docker                    |
| Contenedores            | Docker, Docker Compose              | MySQL local y observabilidad       |
| Métricas y alertas      | Prometheus, Alertmanager            | Métricas del backend y alertas     |
| Visualización           | Grafana                             | Dashboard de observabilidad        |
| Trazas y logs           | OpenTelemetry, Tempo, Loki          | Trazas distribuidas y logs en JSON |

## Módulos

El código sigue una arquitectura de monolito modular organizada en capas. Cada módulo de
negocio agrupa su propia lógica dentro del paquete `com.sigsu.backend`.

| Módulo          | Responsabilidad                                                            |
|-----------------|----------------------------------------------------------------------------|
| `auth`          | Autenticación y autorización de usuarios                                   |
| `solicitudes`   | Registro y gestión del ciclo de vida de las solicitudes                    |
| `asignaciones`  | Asignación de solicitudes a responsables de atención                       |
| `sla`           | Control de los plazos de atención (SLA)                                    |
| `common`        | Seguridad, configuración transversal y manejo de errores                   |
| `observability` | Correlación de peticiones, métricas, health checks y tareas programadas    |

## Requisitos

Para ejecutar el proyecto solo necesitas el JDK y Docker. No hace falta instalar Maven
porque el repositorio incluye el Maven Wrapper.

| Herramienta     | Versión        | Uso                                                    |
|-----------------|----------------|--------------------------------------------------------|
| JDK             | 21             | Compilar y ejecutar el backend                         |
| Docker          | Última estable | Base de datos local y Testcontainers                   |
| Docker Compose  | v2             | Orquestar MySQL y la infraestructura de observabilidad |
| Maven           | No requerido   | Se usa el Maven Wrapper incluido (`./mvnw`)            |

## Instalación y Ejecución

Clona el repositorio, configura las variables de entorno y levanta la base de datos antes
de iniciar la aplicación con el perfil `dev`. Flyway aplica las migraciones al arrancar.

1. Clona el repositorio:

   ```bash
   git clone https://github.com/davguzm20/sigsu-backend.git
   cd sigsu-backend
   ```

2. Crea el archivo de variables de entorno a partir de la plantilla y completa los valores (ver [Variables de entorno](#variables-de-entorno)):

   ```bash
   cp .env.example .env
   ```

3. Levanta MySQL:

   ```bash
   docker compose up -d mysql
   ```

4. Inicia la aplicación:

   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
   ```

| Recurso    | URL                                     |
|------------|-----------------------------------------|
| API        | <http://localhost:8080>                 |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |

## Variables de entorno

La aplicación lee su configuración desde variables de entorno, que se definen en el archivo
`.env` (copia de `.env.example`). Este archivo contiene credenciales, por lo que **no debe
subirse al repositorio**. Los valores de la columna *Ejemplo* son solo orientativos para
desarrollo local; en cualquier otro entorno usa valores propios y seguros.

| Variable | Descripción | Ejemplo |
|----------|-------------|---------|
| `SPRING_PROFILES_ACTIVE` | Perfil de Spring que se activa al iniciar. Ver [Perfiles de Spring](#perfiles-de-spring) | `dev` |
| `MYSQL_HOST` | Dirección del servidor MySQL | `localhost` |
| `MYSQL_PORT` | Puerto del servidor MySQL | `3306` |
| `MYSQL_DATABASE` | Nombre de la base de datos que usa la aplicación | `sigsu_db` |
| `MYSQL_USERNAME` | Usuario con el que la aplicación se conecta a MySQL | `sigsu_user` |
| `MYSQL_PASSWORD` | Contraseña de ese usuario | — |
| `MYSQL_ROOT_PASSWORD` | Contraseña del usuario `root` del contenedor de MySQL (Docker Compose) | — |
| `JWT_SECRET` | Clave secreta con la que se firman los tokens JWT. Debe ser larga y aleatoria; quien la conozca puede generar tokens válidos | — |
| `JWT_EXPIRATION_MS` | Tiempo de vida del token, en milisegundos | `3600000` (1 hora) |
| `SIGSU_ADMIN_CORREO` | Correo del usuario administrador inicial | `admin@ejemplo.com` |
| `SIGSU_ADMIN_CONTRASENA` | Contraseña del usuario administrador inicial | — |
| `CORS_ALLOWED_ORIGINS` | Orígenes (URL del frontend) autorizados a consumir la API desde el navegador | `http://localhost:5173` |
| `CLOUDINARY_CLOUD_NAME` | Nombre de la cuenta (*cloud*) de Cloudinary donde se guardan los archivos | — |
| `CLOUDINARY_API_KEY` | Clave pública de la API de Cloudinary | — |
| `CLOUDINARY_API_SECRET` | Clave secreta de la API de Cloudinary | — |

Para generar un `JWT_SECRET` aleatorio puedes usar:

```bash
openssl rand -base64 48
```

## Perfiles de Spring

La aplicación se configura mediante perfiles de Spring. El perfil `observability` se activa
junto con `dev` cuando se necesitan trazas y logs en JSON.

| Perfil          | Descripción                                                            |
|-----------------|------------------------------------------------------------------------|
| `dev`           | Configuración para desarrollo local                                    |
| `observability` | Habilita trazas con OpenTelemetry y logs en JSON. Se combina con `dev` |

## Pruebas

La suite completa incluye pruebas de integración con Testcontainers, por lo que necesita
Docker. También se pueden ejecutar solo las pruebas unitarias. El plan de pruebas y sus
resultados están en [`docs/test/Plan_Pruebas.md`](docs/test/Plan_Pruebas.md) y las pruebas de
observabilidad en [`docs/test/Pruebas_Observabilidad.md`](docs/test/Pruebas_Observabilidad.md).

| Alcance                          | Comando                                     | Requiere Docker |
|----------------------------------|---------------------------------------------|:---------------:|
| Suite completa (con integración) | `./mvnw -B clean verify`                    | Sí              |
| Solo pruebas unitarias           | `./mvnw -B -Dtest='!*IntegrationTest' test` | No              |

## Observabilidad

El backend incorpora logs estructurados, métricas para Prometheus, trazas distribuidas con
OpenTelemetry, health checks, un dashboard de Grafana y reglas de alerta. Para usarlos, levanta
primero la infraestructura de apoyo y luego inicia el backend con el perfil `observability`;
la guía completa está en [`docs/observability/README.md`](docs/observability/README.md).

```bash
docker compose -f docker-compose.observability.yml up -d
SPRING_PROFILES_ACTIVE=dev,observability ./mvnw spring-boot:run
```

| Servicio     | URL                     | Credenciales                |
|--------------|-------------------------|-----------------------------|
| Grafana      | <http://localhost:3000> | `admin` / `admin` (solo local) |
| Prometheus   | <http://localhost:9090> | No aplica                   |
| Alertmanager | <http://localhost:9093> | No aplica                   |

## Estructura del proyecto

El código fuente se organiza por módulos de negocio, con paquetes transversales para
seguridad y observabilidad. Fuera de `src` se encuentran la configuración de la
infraestructura de observabilidad, la documentación y los scripts de diagnóstico.

```text
src/main/java/com/sigsu/backend
├── auth, solicitudes, asignaciones, sla, ...   # módulos de negocio
├── common                                      # seguridad, configuración y manejo de errores
└── observability                               # correlación, métricas, salud y scheduler

observability/   # configuración de Prometheus, Alertmanager, Grafana, Tempo, Loki y OTel
docs/            # API, pruebas y observabilidad
scripts/         # scripts de diagnóstico rápido
```

## Documentación

La documentación del proyecto está en la carpeta `docs/`, separada por área. Las pruebas
tienen dos documentos porque el plan general y las pruebas de observabilidad cubren
aspectos distintos.

| Área           | Documento                                                                    | Contenido                                                   |
|----------------|------------------------------------------------------------------------------|-------------------------------------------------------------|
| API            | [`docs/api/Endpoints.md`](docs/api/Endpoints.md)                             | Contrato de la API (endpoints, parámetros y respuestas)     |
| Pruebas        | [`docs/test/Plan_Pruebas.md`](docs/test/Plan_Pruebas.md)                     | Plan general de pruebas del backend y sus resultados        |
| Pruebas        | [`docs/test/Pruebas_Observabilidad.md`](docs/test/Pruebas_Observabilidad.md) | Pruebas de logs, métricas, trazas, health checks y alertas  |
| Observabilidad | [`docs/observability/README.md`](docs/observability/README.md)               | Configuración y uso de la infraestructura de observabilidad |
