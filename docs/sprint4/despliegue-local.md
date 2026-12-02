# Sprint 4 · Despliegue local con Docker Compose (T-16)

El despliegue del trabajo final es local, con Docker Desktop. No usa servicios de nube.

## Arquitectura desplegada

| Contenedor | Imagen | Puerto interno | Publicado | Depende de |
|---|---|---|---|---|
| api-gateway | electrocorp/api-gateway:sprint4 | 8080 | **8080** | los cuatro servicios (healthy) |
| iam-service | electrocorp/iam-service:sprint4 | 8081 | no | postgres (iam_db), rabbitmq |
| energy-monitoring-service | electrocorp/energy-monitoring-service:sprint4 | 8082 | no | postgres (energy_monitoring_db), redis, rabbitmq |
| notifications-service | electrocorp/notifications-service:sprint4 | 8083 | no | postgres (notifications_db), rabbitmq |
| core-service | electrocorp/core-service:sprint4 | 8084 | no | postgres (core_db), rabbitmq |
| postgres | postgres:16-alpine | 5432 | no | — |
| redis | redis:7-alpine | 6379 | no | — |
| rabbitmq | rabbitmq:3.13-management-alpine | 5672 | no | — |

Todos los contenedores están en la red `electrocorp-net`. Solo el gateway publica un puerto en la máquina.

Comunicación entre servicios:

- **Síncrona (HTTP):** API interna `/internal/v1/**` de cada servicio, con los adaptadores de `shared-kernel/.../integration`.
  El gateway no la enruta, así que desde fuera responde 404.
- **Asíncrona (RabbitMQ):** exchange `electrocorp.integration-events` (topic).
  - Cada servicio consumidor tiene su cola y su DLQ. `notifications-service` recibe los nueve eventos de integración y `core-service` recibe UserRegistered y EnergyThresholdExceeded.
  - Cada mensaje lleva un sobre versionado con las cabeceras `event-type`, `event-version` y `source-service`.

## Requisitos

- Docker Desktop 4.x con Docker Compose v2.
- Para la primera construcción, conexión a internet: las imágenes descargan las dependencias de Maven.

## Pasos

```bash
cp .env.example .env          # en PowerShell: Copy-Item .env.example .env
# editar .env y reemplazar todas las claves de ejemplo
docker compose up --build -d
docker compose ps             # esperar a que los 8 contenedores esten "healthy" (1 a 2 minutos)
```

| Qué | Dirección |
|---|---|
| API | http://localhost:8080/api/v1/... |
| Swagger UI (los cuatro servicios) | http://localhost:8080/swagger-ui.html |
| Salud del gateway | http://localhost:8080/actuator/health |
| Colección de Postman | `docs/postman/ElectroCorp-Sprint4.postman_collection.json` |

Para detener el despliegue:

```bash
docker compose down        # detiene y conserva los datos
docker compose down -v     # detiene y borra las bases y las colas
```

Las bases de datos se crean una sola vez, cuando el volumen `electrocorp-postgres-data` está vacío. Si se cambian las claves de `.env`, hay que borrar el volumen con `docker compose down -v`.

## Verificación

1. Ejecutar la colección de Postman del Sprint 4 en orden. Las 18 peticiones deben pasar.
2. Medir QA-02 y QA-03 con `bash docs/sprint4/qa/medir-qa02-qa03.sh`.
   - El resultado queda en `docs/sprint4/qa/resultados-qa02-qa03.md`.
   - El script detiene y vuelve a iniciar `redis` y `notifications-service`.
3. Revisar las colas de RabbitMQ:

   ```bash
   docker compose exec rabbitmq rabbitmqctl list_queues name messages consumers
   ```

4. Comprobar que cada servicio solo puede abrir su propia base:

   ```bash
   docker compose exec postgres psql -U core_user -d iam_db -c "select 1"
   # FATAL: permission denied for database "iam_db" / User does not have CONNECT privilege.
   ```

## Pruebas automatizadas

```bash
./mvnw verify
```

| Módulo | Qué prueba |
|---|---|
| shared-kernel | Adaptadores HTTP contra un servidor real, traducción de errores, degradación y puente RabbitMQ |
| iam-service, energy-monitoring-service, notifications-service, core-service | Pruebas unitarias de cada contexto |
| api-gateway | Validación del JWT y bloqueo de `/internal/**` |
| platform-tests | Aceptación (Cucumber), latencia de QA-02, PostgreSQL y Redis reales, y flujo de eventos con RabbitMQ real (Testcontainers) |

## Problemas frecuentes

| Síntoma | Causa | Solución |
|---|---|---|
| `password authentication failed for user "iam_user"` | El volumen de PostgreSQL ya existía con otras claves | `docker compose down -v` y volver a levantar |
| `/bin/sh^M: bad interpreter` en postgres | El script `.sh` se descargó con fin de línea CRLF | `git config core.autocrlf input`, borrar el archivo y `git checkout -- docker/postgres` |
| `Filename too long` al cambiar de rama en Windows | Rutas de más de 260 caracteres | `git config core.longpaths true` |
| Un servicio queda `unhealthy` | Ver el log con `docker compose logs <servicio>` | Revisar que `.env` tenga todas las variables |
