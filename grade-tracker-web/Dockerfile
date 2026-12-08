# ============================================================
# Stage 1: build the app (Maven + Java 17)
# ============================================================
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Copy the whole web project (see .dockerignore for what is skipped)
COPY . .

# -Pproduction makes Vaadin build the optimized frontend bundle
RUN mvn -B -DskipTests -Pproduction clean package

# ============================================================
# Stage 2: run the app (small Java 17 runtime, no Maven, no Node)
# ============================================================
FROM eclipse-temurin:17-jre
WORKDIR /app

# Run as a normal user, not root
RUN useradd --system --create-home appuser
USER appuser

COPY --from=build /app/target/grade-tracker-web-1.0.0.jar app.jar

# Live profile (PostgreSQL). Render sets PORT, application.properties reads it.
ENV SPRING_PROFILES_ACTIVE=prod
# Free plans have ~512 MB RAM, so keep the JVM inside that limit
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC"

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
