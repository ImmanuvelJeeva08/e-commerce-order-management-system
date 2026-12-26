
# Stage 1: Build using Maven and Java 21
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline

COPY src ./src

RUN mvn clean package -DskipTests \
    && JAR_FILE=$(find target -maxdepth 1 -name '*.jar' ! -name '*.original' | head -n 1) \
    && test -n "$JAR_FILE" \
    && cp "$JAR_FILE" /app/app.jar

# Stage 2: Lightweight Java 21 runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

RUN useradd --system --uid 10002 appuser

COPY --from=builder /app/app.jar app.jar

USER 10002

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]
