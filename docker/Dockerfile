# syntax=docker/dockerfile:1
# Multi-stage build: frontend (Vite) → backend (Maven, frontend bundled as static resources) → JRE runtime.

FROM node:22-alpine AS frontend
WORKDIR /src
COPY package.json package-lock.json ./
COPY babylon/babylon-core/package.json babylon/babylon-core/
COPY frontend/package.json frontend/
RUN npm ci --no-audit --no-fund
COPY babylon babylon
COPY frontend frontend
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /src
COPY pom.xml .
COPY backend/pom.xml backend/
RUN mvn -B -q -f backend/pom.xml dependency:go-offline
COPY contracts contracts
COPY backend/src backend/src
COPY --from=frontend /src/frontend/dist backend/src/main/resources/static
RUN mvn -B -q -f backend/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S wallcraft && adduser -S wallcraft -G wallcraft
WORKDIR /app
COPY --from=backend /src/backend/target/wallcraft.jar app.jar
USER wallcraft
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
