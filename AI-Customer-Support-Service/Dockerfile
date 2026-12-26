FROM eclipse-temurin:17-jdk AS builder

WORKDIR /app

COPY gradlew .
COPY gradle ./gradle
COPY build.gradle settings.gradle ./

RUN chmod +x gradlew

COPY src ./src

RUN ./gradlew --no-daemon clean bootJar -x test \
    && JAR_FILE=$(find build/libs -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' | head -n 1) \
    && test -n "$JAR_FILE" \
    && cp "$JAR_FILE" /app/app.jar

FROM eclipse-temurin:17-jre

WORKDIR /app

RUN useradd --system --uid 10003 appuser

COPY --from=builder /app/app.jar app.jar

USER 10003

EXPOSE 8085

ENTRYPOINT ["java", "-jar", "app.jar"]
