FROM eclipse-temurin:17-jre

WORKDIR /app

# Build the JAR first: ./mvnw package
COPY target/kotlin-maven-docker-sample-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
