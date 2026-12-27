FROM eclipse-temurin:17-jre
WORKDIR /app
COPY build/libs/notification-service-1.0.0.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java","-jar","app.jar"]
