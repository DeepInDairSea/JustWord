FROM openjdk:17-jdk-slim

WORKDIR /app

COPY target/justword-gateway-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]




















