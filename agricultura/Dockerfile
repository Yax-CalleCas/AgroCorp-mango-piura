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
RUN mvn -B -DskipTests package

# ---------------------------------------------------------------------------
FROM eclipse-temurin:25-jre

WORKDIR /app
COPY --from=build /build/target/*.jar app.jar

# Render inyecta PORT; Spring lee SERVER_PORT.
ENV SERVER_PORT=8080
EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/app/app.jar"]
