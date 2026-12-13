# Backend: compila con Maven (ANTLR genera el parser) y ejecuta el jar en un JRE ligero.
# Contexto de construcción: backend/ (lo hace docker-compose.yaml).

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
# Las pruebas ya las corre el CI; aquí solo se empaqueta.
RUN mvn -B -q -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --no-create-home lua
COPY --from=build /build/target/lua-visualizer-backend-*.jar app.jar
USER lua
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
