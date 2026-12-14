# syntax=docker/dockerfile:1

# Etapa 1: Build con Maven y Java 21
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

# Descarga de dependencias en una capa aparte (se reutiliza mientras no cambie
# el pom.xml). El cache mount conserva ~/.m2 entre builds y el "|| true" evita
# que un fallo transitorio de Maven Central (429/timeout) rompa el build: el
# paso siguiente vuelve a intentar la descarga y es el que realmente valida.
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B dependency:go-offline || true

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B clean package -DskipTests

# Etapa 2: Imagen liviana de ejecución
FROM amazoncorretto:21-alpine-jdk
WORKDIR /app

COPY --from=builder /build/target/*.war /app/api-v1.war

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/api-v1.war"]
