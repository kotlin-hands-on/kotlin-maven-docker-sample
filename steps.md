# From initial to complete: the steps

Do these steps in `initial/` to get the project in `complete/`. [Maven](maven.md) explains each step.

## Rename the project

1. In `pom.xml`, change `<artifactId>` and `<name>` to `kotlin-maven-docker-sample`. The built JAR file takes this name.

## Add the dependencies

2. In `pom.xml`, add the `ktor.version` property.
3. In `pom.xml`, add `ktor-bom` to `<dependencyManagement>`.
4. In `pom.xml`, add the `ktor-server-netty-jvm`, `ktor-server-content-negotiation-jvm`, and `ktor-serialization-kotlinx-json-jvm` dependencies. The `-jvm` suffix is required, because Maven doesn't resolve Kotlin platform variants itself.

## Enable serialization

5. In the `kotlin-maven-plugin` block, add the `kotlinx-serialization` compiler plugin and the `kotlin-maven-serialization` dependency.

## Add logging

6. In `pom.xml`, add the `logback.version` property and the `logback-classic` dependency.
7. Make `src/main/resources/logback.xml`.

## Write the server

8. Make `src/main/kotlin/org/jetbrains/kotlin/docker/TodoItem.kt` with the `@Serializable` annotation.
9. Make `src/main/kotlin/org/jetbrains/kotlin/docker/TodoRepository.kt`.
10. Make `src/main/kotlin/org/jetbrains/kotlin/docker/Main.kt`.
11. In `pom.xml`, add the `exec-maven-plugin.version` property with the value `3.6.4`. Add `exec-maven-plugin` to `<pluginManagement>` and `<plugins>`, with `<mainClass>org.jetbrains.kotlin.docker.MainKt</mainClass>`.
12. Run `./mvnw compile exec:java`. The log prints `Responding at http://0.0.0.0:8080`.
13. Run `curl http://localhost:8080/todos`. The endpoint returns the todo items as JSON.
14. Stop the server with Ctrl+C.

## Add the test

15. In `pom.xml`, add the `junit.version` property. Add `junit-bom` and `kotlin-test-junit5` with `<version>${kotlin.version}</version>` to `<dependencyManagement>`.
16. In `pom.xml`, add the test dependencies: `ktor-server-test-host-jvm`, `ktor-client-content-negotiation-jvm`, `kotlin-test-junit5`, and `junit-jupiter-engine`.
17. Make `src/test/kotlin/org/jetbrains/kotlin/docker/TodosRouteTest.kt`.
18. Run `./mvnw verify`. The test passes.

## Build the fat JAR

19. In `pom.xml`, add the `maven-shade-plugin.version` property and `maven-shade-plugin` to `<pluginManagement>` and `<plugins>`.
20. Run `./mvnw package`. The fat JAR is `target/kotlin-maven-docker-sample-1.0-SNAPSHOT.jar`.
21. Run `java -jar target/kotlin-maven-docker-sample-1.0-SNAPSHOT.jar` and `curl http://localhost:8080/todos`. Stop the server with Ctrl+C.

## Docker

22. Make `Dockerfile`.
23. Run `docker build -t kotlin-maven-docker-sample .`.
24. Run `docker run -d -p 8080:8080 --name todos-app kotlin-maven-docker-sample` and `curl http://localhost:8080/todos`.
25. Run `docker rm -f todos-app`.
26. Make `docker-compose.yml`.
27. Run `docker compose up -d --build` and `curl http://localhost:8080/todos`.
28. Run `docker compose down`.
29. Optional: make `Dockerfile.multistage` and run `docker build -f Dockerfile.multistage -t kotlin-maven-docker-sample-multistage .`.
