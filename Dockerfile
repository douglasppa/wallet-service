# ---------- Build stage ----------
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Copy only POMs first to leverage Docker layer cache for dependency download
COPY pom.xml .
COPY wallet-core/pom.xml wallet-core/pom.xml
COPY wallet-persistence/pom.xml wallet-persistence/pom.xml
COPY wallet-application/pom.xml wallet-application/pom.xml
COPY wallet-api/pom.xml wallet-api/pom.xml

# Go offline (download deps)
RUN mvn -B -q -e -DskipTests dependency:go-offline

# Copy the whole source tree and build
COPY . .
RUN mvn -B -DskipTests clean package

# ---------- Runtime stage ----------
FROM eclipse-temurin:21-jre-alpine
# Create non-root user
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app

# Copy only the API fat-jar
COPY --from=build /workspace/wallet-api/target/wallet-api-*.jar /app/app.jar

EXPOSE 8080
ENV SERVER_PORT=8080
# Conservative defaults; tune in production
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -Djava.security.egd=file:/dev/./urandom"

# Simple HTTP healthcheck against Spring Actuator
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=3 \
  CMD wget -qO- http://localhost:${SERVER_PORT}/actuator/health | grep -q '\"status\":\"UP\"' || exit 1

USER app
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
