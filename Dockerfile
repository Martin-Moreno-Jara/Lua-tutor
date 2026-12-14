# Despliegue en un solo servicio (p. ej. Render): Spring Boot sirve el frontend compilado y la API
# desde el mismo proceso, así que /api no necesita proxy ni CORS.
# Para correr en local con dos contenedores (nginx + backend) se sigue usando docker-compose.yaml.
# Contexto de construcción: la raíz del repo.

# 1) Frontend: `npm run build` comprueba tipos también en las pruebas, que importan shared/fixtures.
FROM node:22-alpine AS frontend
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
COPY shared/ /app/shared/
RUN npm run build

# 2) Backend: ANTLR genera el parser; el frontend compilado se empaqueta en el jar como recurso estático.
FROM maven:3.9-eclipse-temurin-17 AS backend
WORKDIR /build
COPY backend/pom.xml .
COPY backend/src src
COPY --from=frontend /app/frontend/dist src/main/resources/static
# Las pruebas ya las corre el CI; aquí solo se empaqueta.
RUN mvn -B -q -Dmaven.test.skip=true package

# 3) Ejecución.
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --no-create-home lua
COPY --from=backend /build/target/lua-visualizer-backend-*.jar app.jar
USER lua
# El plan gratuito de Render tiene 512 MB: la JVM debe respetar el límite del contenedor.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
