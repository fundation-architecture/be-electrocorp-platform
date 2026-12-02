# Resultados QA-02 y QA-03 (Sprint 4, T-12)

Medido el 02/12/2026 16:27 contra Docker Compose en la maquina local, siempre a traves del API Gateway
(`http://localhost:8080`). 50 peticiones medidas por escenario, despues de 5 de calentamiento.

## QA-02: resumen del panel en menos de 5 s

| Escenario | Promedio (ms) | p95 (ms) | Maximo (ms) | Limite | Cumple |
|-----------|---------------|----------|-------------|--------|--------|
| Con Redis (cache 30 s) | 12.5 | 14.6 | 19.4 | < 5000 ms | Si |
| Redis detenido (sin cache) | 28.1 | 35.9 | 38.4 | < 5000 ms | Si |

## QA-03: el fallo de un servicio queda aislado

| Fallo provocado | Operacion | HTTP | Resultado esperado |
|-----------------|-----------|------|--------------------|
| Redis detenido | GET /api/v1/energy-readings/dashboard-summary | 200 | 200: el resumen se calcula sin cache |
| notifications-service detenido | GET /api/v1/energy-readings/dashboard-summary | 200 | 200: el panel responde sin el bloque de alertas |
| notifications-service detenido | POST /api/v1/devices | 200 | 200: core-service registra el dispositivo |
| notifications-service detenido | POST /api/v1/energy-readings (2600 W) | 200 | 200: energy-monitoring-service registra la lectura |
| notifications-service detenido | GET /api/v1/alerts | 504 | 503 o 504: solo falla la funcion del servicio caido |

Eventos retenidos en la cola `notifications-service.integration-events` mientras el servicio estuvo detenido: 2.
Alertas del usuario antes del fallo: 2; despues de reiniciar notifications-service: 4
(los eventos de dispositivo creado y consumo elevado se procesaron al volver el servicio, sin perderse).
