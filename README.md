# SIGSU Backend

Backend del Sistema de Gestión de Solicitudes Universitarias (SIGSU). API REST en
Spring Boot 4.1, Java 21, MySQL 8.4 y Flyway.

## Requisitos

- JDK 21
- Docker (MySQL y Testcontainers)
- Maven Wrapper incluido (`./mvnw`)

## Arranque local

```bash
cp .env.example .env          # completar credenciales
docker compose up -d mysql
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

La API queda en <http://localhost:8080> y la documentación en
<http://localhost:8080/swagger-ui.html>.

## Observabilidad

El proyecto incluye logs estructurados, métricas Prometheus, trazas OpenTelemetry,
health checks, dashboard de Grafana y alertas.

```bash
# Infraestructura de observabilidad
docker compose -f docker-compose.observability.yml up -d

# Backend con trazas y logs JSON
SPRING_PROFILES_ACTIVE=dev,observability ./mvnw spring-boot:run
```

- Grafana: <http://localhost:3000> (`admin` / `admin`)
- Prometheus: <http://localhost:9090>
- Alertmanager: <http://localhost:9093>

Documentación completa: [`docs/observability/README.md`](docs/observability/README.md).

## Pruebas

```bash
# Suite completa (necesita Docker para Testcontainers)
./mvnw -B clean verify

# Sin Docker
./mvnw -B -Dtest='!*IntegrationTest' test
```

- Casos y resultados: [`docs/test/Casos_Prueba.md`](docs/test/Casos_Prueba.md)
- Pruebas de observabilidad: [`docs/test/Pruebas_Observabilidad.md`](docs/test/Pruebas_Observabilidad.md)
- Contrato de API: [`docs/api/Endpoints.md`](docs/api/Endpoints.md)

## Estructura

```text
src/main/java/com/sigsu/backend
├── auth, solicitudes, asignaciones, sla, ...
├── common          # seguridad, configuración, errores
└── observability   # correlación, métricas, salud, scheduler

observability/      # Prometheus, Alertmanager, Grafana, Tempo, Loki, OTel
docs/               # API, pruebas y observabilidad
scripts/            # diagnóstico rápido
```
