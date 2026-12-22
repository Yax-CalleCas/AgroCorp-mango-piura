# ============================================================================
# Backend AgroCorp · imagen de producción para Render
# Java 25 + Spring Boot 4 (jar ejecutable)
# ============================================================================
FROM eclipse-temurin:25-jdk AS build

WORKDIR /build

# El wrapper de Maven no se versiona (maven-wrapper.jar está en .gitignore),
# así que se instala Maven en la imagen de compilación.
ARG MAVEN_VERSION=3.9.9
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl ca-certificates \
    && curl -fsSL "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz" \
       | tar -xz -C /opt \
    && ln -s "/opt/apache-maven-${MAVEN_VERSION}/bin/mvn" /usr/local/bin/mvn \
    && rm -rf /var/lib/apt/lists/*

COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# H25: la imagen ejecuta las pruebas unitarias (surefire excluye las
# Testcontainers, que no pueden correr dentro del build de Docker).
RUN mvn -B package

# ---------------------------------------------------------------------------
FROM eclipse-temurin:25-jre

WORKDIR /app
COPY --from=build /build/target/*.jar app.jar

# H30: hora de Perú también dentro de la JVM.
ENV SERVER_PORT=8080
ENV TZ=America/Lima
EXPOSE 8080

ENTRYPOINT ["java", "-Duser.timezone=America/Lima", "-XX:MaxRAMPercentage=70", "-jar", "/app/app.jar"]
