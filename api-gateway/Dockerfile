# =============================================================================
# Multi-stage Dockerfile para api-gateway (Spring Cloud Gateway)
# =============================================================================
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /workspace

# 1. Copiar pom.xml raíz e instalarlo en .m2 interno
COPY pom.xml ./pom.xml
RUN mvn install -N

# 2. Copiar e instalar hospital-common en el repositorio .m2 de la imagen builder
COPY hospital-common/pom.xml ./hospital-common/pom.xml
COPY hospital-common/src ./hospital-common/src
RUN mvn -f ./hospital-common/pom.xml clean install -DskipTests

# 3. Compilar api-gateway
COPY api-gateway/pom.xml ./api-gateway/pom.xml
COPY api-gateway/src ./api-gateway/src
RUN mvn -f ./api-gateway/pom.xml clean package -DskipTests

# 4. Imagen liviana de ejecución
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /workspace/api-gateway/target/*.jar app.jar
EXPOSE 9000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
