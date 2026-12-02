FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml .
COPY shared-kernel shared-kernel
COPY core-service core-service
COPY platform-tests/pom.xml platform-tests/pom.xml

RUN mvn -B -pl core-service -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

RUN addgroup -S electrocorp && adduser -S electrocorp -G electrocorp

COPY --from=build /workspace/core-service/target/core-service-*-exec.jar /app/electrocorp-platform.jar

USER electrocorp

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/electrocorp-platform.jar"]
