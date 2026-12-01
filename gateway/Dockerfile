# ---------- Etapa 1: build (imagem oficial do Maven: o gateway nao precisa de wrapper proprio) ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------- Etapa 2: runtime ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar gateway.jar
EXPOSE 8088
ENTRYPOINT ["java", "-jar", "gateway.jar"]
