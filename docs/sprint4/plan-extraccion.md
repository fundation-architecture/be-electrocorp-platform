# Sprint 4 · Plan de extracción a microservicios (T-01)

## Punto de partida

`develop` al cierre del Sprint 3 es un monolito modular Spring Boot (4.0.6, Java 17) con nueve paquetes de contexto: `iam`, `energymonitoring`, `notifications`, `devicecontrol`, `workplace`, `reporting`, `billing`, `servicemanagement` y `marketing`, más `shared`. Las 164 pruebas pasan (43 escenarios de Cucumber quedan omitidos por diseño).

## Servicios objetivo

| Servicio | Puerto interno | Contextos | Base de datos |
|---|---|---|---|
| api-gateway | 8080 (único publicado) | Enrutamiento `/api/v1/*` y validación del JWT | — |
| iam-service | 8081 | `iam` | `iam_db` |
| energy-monitoring-service | 8082 | `energymonitoring` (Redis, TTL 30 s) | `energy_monitoring_db` |
| notifications-service | 8083 | `notifications` | `notifications_db` |
| core-service | 8084 | `devicecontrol`, `workplace`, `reporting`, `billing`, `servicemanagement`, `marketing` | `core_db` |

`billing`, `servicemanagement` y `marketing` no estaban en la tabla del informe; quedan en core-service porque comparten datos con Device Control y Reporting y no tienen drivers propios en el Capítulo IV.

## Dependencias directas encontradas

Antes del Sprint 4 los contextos se llamaban así (sin contar `shared`):

| Desde | Hacia | Qué usaba | Cómo se reemplaza |
|---|---|---|---|
| Todos los controladores | iam | `AccessAuthorizationService` y `UserRepository` | `AccessAuthorizationService` pasa a `shared` y consulta `IamContextFacade` |
| shared | iam | `JwtAuthenticationFilter` | El filtro y `JwtTokenValidator` pasan a `shared`; IAM solo emite el token |
| energymonitoring | devicecontrol | `DeviceControlContextFacade`, `DeviceSnapshot` | Contrato en `shared.contracts.devicecontrol` |
| energymonitoring | notifications | `NotificationsContextFacade` | Contrato en `shared.contracts.notifications` |
| devicecontrol | energymonitoring | `EnergyReadingRecorderService` | `EnergyMonitoringContextFacade` |
| devicecontrol | notifications | `AlertRuleProfileRepository`, `NotificationPreferenceRepository` | `NotificationsContextFacade.ruleProfileBelongsToUser` y `preferenceBelongsToUser` |
| notifications | devicecontrol, workplace, reporting | Repositorios de dispositivos, grupos, rutinas, locales, ambientes y metas | `CoreOwnershipFacade` |
| notifications | iam | `UserRepository` (correo del usuario) | `IamContextFacade.findUserEmail` |
| reporting | energymonitoring | `EnergyReadingRepository` | `EnergyMonitoringContextFacade.findReadings` |
| reporting | notifications | `AlertRepository`, `AlertRuleRepository`, `NotificationPreferenceRepository`, `NotificationCommandService` | `getNotificationsOverview`, `monthlyReportEmailEnabled`, `createAlert` |
| reporting | iam | `UserRepository` | `IamContextFacade.findActiveUserIds` |
| notifications, reporting | todos | Eventos de integración (`*IntegrationEvent`) | Los eventos pasan a `shared.contracts.events` (lenguaje publicado) |

## Contratos (lenguaje publicado)

Paquete `com.electrocorp.electrocorpplatform.shared.contracts`:

- `iam`: `IamContextFacade`, `UserAccessSnapshot`, `AccessPermission`.
- `devicecontrol`: `DeviceControlContextFacade`, `DeviceSnapshot`.
- `energymonitoring`: `EnergyMonitoringContextFacade`, `EnergyReadingSnapshot`.
- `notifications`: `NotificationsContextFacade`, `ActiveAlertsOverview`, `NotificationsOverview`, `AlertNotificationRequest`.
- `core`: `CoreOwnershipFacade`.
- `events`: los nueve eventos de integración.

Cada contrato tiene una implementación local en el contexto dueño (`*ContextFacadeImpl`). Cuando un servicio no tiene esa implementación, porque el contexto vive en otro servicio, usa un adaptador HTTP contra la API interna del servicio dueño (T-02 a T-05).

## Orden de extracción

1. T-01: contratos dentro del monolito; las pruebas siguen en verde.
2. T-03: proyecto multi-módulo (`shared-kernel`, `core-service`, `platform-tests`).
3. T-02, T-04, T-05: extraer `iam-service`, `energy-monitoring-service` y `notifications-service`.
4. T-07: eventos por RabbitMQ entre servicios.
5. T-06, T-08, T-09: gateway, una base por servicio y Docker Compose.
6. T-10 a T-16: pruebas, CI, OpenAPI, Postman y evidencia.

## Riesgos

| Riesgo | Mitigación |
|---|---|
| Romper flujos que cruzan contextos | Las pruebas de aceptación se ejecutan en `platform-tests` con todos los contextos en un mismo proceso |
| Llamadas HTTP que fallan entre servicios | Errores 4xx se traducen a las mismas excepciones del monolito; el resumen de energía sigue sirviéndose sin Redis (QA-03) |
| Datos de un servicio leídos por otro | Una base y un usuario por servicio (T-08); el acceso a datos ajenos solo es posible por contrato |

## Alcance acordado

Alcance completo: gateway y los cuatro servicios. Device Adapter Service, Schema Registry, circuit breaker y MQTT siguen siendo diseño del Capítulo IV y no se implementan en este Sprint.
