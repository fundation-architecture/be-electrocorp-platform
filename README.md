# ElectroCorp Platform (backend)

Plataforma de monitoreo y control de energía para hogares y negocios. Proyecto del curso Fundamentos de Arquitectura de Software (1ASI0657), UPC.

A partir del Sprint 4 el backend está separado en microservicios detrás de un API Gateway:

| Módulo | Responsabilidad | Puerto |
|---|---|---|
| `api-gateway` | Único punto de entrada: enrutamiento, validación del JWT y Swagger UI | 8080 |
| `iam-service` | Registro, inicio de sesión, perfiles de acceso y emisión del JWT | 8081 |
| `energy-monitoring-service` | Lecturas de consumo, resumen del panel con caché Redis y consumo elevado | 8082 |
| `notifications-service` | Reglas de alerta, centro de notificaciones y correo | 8083 |
| `core-service` | Device Control, Workplace, Reporting, Billing, Service Management y Marketing | 8084 |
| `shared-kernel` | Contratos entre servicios, seguridad, adaptadores HTTP y puente RabbitMQ | — |
| `platform-tests` | Pruebas de aceptación e integración con todos los contextos | — |

Cada servicio tiene su propia base de datos en PostgreSQL. Los servicios se comunican por HTTP con la API interna `/internal/v1/**` y por eventos en RabbitMQ.

## Ejecutar

```bash
cp .env.example .env    # y reemplazar las claves de ejemplo
docker compose up --build -d
```

- API: http://localhost:8080/api/v1
- Swagger UI: http://localhost:8080/swagger-ui.html

La guía completa está en [docs/sprint4/despliegue-local.md](docs/sprint4/despliegue-local.md). El plan de extracción está en [docs/sprint4/plan-extraccion.md](docs/sprint4/plan-extraccion.md).

## Pruebas

```bash
./mvnw verify
```

Las pruebas de integración usan Testcontainers y necesitan Docker en ejecución. Sin Docker, esas pruebas se omiten.
