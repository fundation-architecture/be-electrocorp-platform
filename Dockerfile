# Imagen de cada microservicio de ElectroCorp (T-09).
# La etapa de compilacion es la misma para todos los servicios, asi Docker la construye una sola vez y la
# reutiliza; la etapa final copia solo el jar del servicio indicado en el argumento SERVICE.
#   docker build --build-arg SERVICE=iam-service -t electrocorp/iam-service .

FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml .
COPY shared-kernel shared-kernel
COPY iam-service iam-service
COPY energy-monitoring-service energy-monitoring-service
COPY notifications-service notifications-service
COPY core-service core-service
COPY api-gateway api-gateway
COPY platform-tests/pom.xml platform-tests/pom.xml

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -pl iam-service,energy-monitoring-service,notifications-service,core-service,api-gateway -am \
    clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine

ARG SERVICE

WORKDIR /app

RUN addgroup -S electrocorp && adduser -S electrocorp -G electrocorp

COPY --from=build /workspace/${SERVICE}/target/${SERVICE}-*-exec.jar /app/service.jar

USER electrocorp

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -XX:TieredStopAtLevel=1"

ENTRYPOINT ["java", "-jar", "/app/service.jar"]
