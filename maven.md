# Build and package a Ktor application with Maven

This guide shows how to build a Ktor web server in an empty Kotlin Maven project. It shows how to package the server as one JAR file, and how to run it in a Docker container.

The start is the empty project in `initial/`. The result is the project in `complete/`.

Do all steps in the `initial/` directory. All paths in this guide are relative to it. You need Java 17 or higher.

## Step 1: Add the Ktor dependencies

**File:** `pom.xml`

First, change the project name. The name of the built JAR file comes from the `artifactId`, and the later steps of this guide use the `kotlin-maven-docker-sample` name:

```xml
<groupId>org.jetbrains.kotlin.docker</groupId>
<artifactId>kotlin-maven-docker-sample</artifactId>
<version>1.0-SNAPSHOT</version>

<name>kotlin-maven-docker-sample</name>
```

Add the Ktor version property:

```xml
<properties>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <maven.compiler.release>17</maven.compiler.release>
    <kotlin.version>2.4.21</kotlin.version>
    <ktor.version>3.6.1</ktor.version>
</properties>
```

Add the Ktor BOM to `<dependencyManagement>`. It sets the versions of all Ktor artifacts:

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>io.ktor</groupId>
            <artifactId>ktor-bom</artifactId>
            <version>${ktor.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

Add the server dependencies:

```xml
<dependencies>
    <dependency>
        <groupId>io.ktor</groupId>
        <artifactId>ktor-server-netty-jvm</artifactId>
    </dependency>
    <dependency>
        <groupId>io.ktor</groupId>
        <artifactId>ktor-server-content-negotiation-jvm</artifactId>
    </dependency>
    <dependency>
        <groupId>io.ktor</groupId>
        <artifactId>ktor-serialization-kotlinx-json-jvm</artifactId>
    </dependency>
</dependencies>
```

**Why the `-jvm` suffix?**

Ktor publishes each library as a Kotlin Multiplatform project: one artifact for each platform. Gradle selects the JVM artifact by itself. Maven can't do this, so you must add the `-jvm` suffix yourself. Without the suffix, Maven resolves an artifact with no classes, and the build fails with `Unresolved reference 'io'`.

## Step 2: Enable serialization

**File:** `pom.xml`

The server returns the todo items as JSON. For this, the `TodoItem` class needs the `@Serializable` annotation, and the Kotlin compiler needs the serialization compiler plugin. The initial pom already has the `kotlin-maven-plugin` block. Add the `<configuration>` and `<dependencies>` elements to it. The block now looks like this:

```xml
<build>
    <!-- ... the pluginManagement block ... -->
    <plugins>
        <plugin>
            <groupId>org.jetbrains.kotlin</groupId>
            <artifactId>kotlin-maven-plugin</artifactId>
            <version>${kotlin.version}</version>
            <extensions>true</extensions>
            <configuration>
                <compilerPlugins>
                    <plugin>kotlinx-serialization</plugin>
                </compilerPlugins>
            </configuration>
            <dependencies>
                <dependency>
                    <groupId>org.jetbrains.kotlin</groupId>
                    <artifactId>kotlin-maven-serialization</artifactId>
                    <version>${kotlin.version}</version>
                </dependency>
            </dependencies>
        </plugin>
    </plugins>
</build>
```

## Step 3: Add logging

**File:** `pom.xml` and `src/main/resources/logback.xml` (new)

Ktor logs through SLF4J. With no SLF4J provider on the classpath, the server starts silent: it prints a `No SLF4J providers were found` warning, no startup line, and no request log. Add the `logback.version` property with the value `1.6.6`. In `<dependencies>`, add the provider:

```xml
<properties>
    <!-- ... -->
    <logback.version>1.6.6</logback.version>
</properties>
```

```xml
<dependencies>
    <!-- ... the Ktor dependencies from Step 1 ... -->
    <dependency>
        <groupId>ch.qos.logback</groupId>
        <artifactId>logback-classic</artifactId>
        <version>${logback.version}</version>
    </dependency>
</dependencies>
```

Make the file `src/main/resources/logback.xml` with this content. An empty file here doesn't fail the build. The server fails at startup with a parsing error:

```xml
<configuration>
    <appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>
    <root level="INFO">
        <appender-ref ref="STDOUT"/>
    </root>
</configuration>
```

## Step 4: Write the server

**Files:** `src/main/kotlin/org/jetbrains/kotlin/docker/TodoItem.kt`, `TodoRepository.kt`, `Main.kt` (new), and `pom.xml`

Make the data class and the repository:

```kotlin
package org.jetbrains.kotlin.docker

import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
data class TodoItem(
    val title: String,
    val description: String,
    val completed: Boolean = false,
    val id: String = UUID.randomUUID().toString(),
)
```

```kotlin
package org.jetbrains.kotlin.docker

class TodoRepository {
    private val todos = mutableListOf<TodoItem>()

    fun add(item: TodoItem) {
        todos.add(item)
    }

    fun getAll(): List<TodoItem> = todos.toList()
}
```

Make the server. `Main.kt` starts Netty on port 8080 and serves `GET /todos`:

```kotlin
package org.jetbrains.kotlin.docker

import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        module()
    }.start(wait = true)
}

fun Application.module() {
    install(ContentNegotiation) { json() }

    val repository = TodoRepository().apply {
        add(TodoItem("Buy milk", "2 liters"))
        add(TodoItem("Write docs", "Docker guide"))
        add(TodoItem("Deploy app", "docker compose up"))
    }

    routing {
        get("/todos") {
            call.respond(repository.getAll())
        }
    }
}
```

**Why `host = "0.0.0.0"`?**

The server must accept connections from outside its container. With the default `127.0.0.1`, the server accepts connections from the container itself only. Docker maps the port, but the mapped port doesn't answer.

Add the exec plugin to `pom.xml`. It runs the server, and you don't need to package the server first. First add the `exec-maven-plugin.version` property to `<properties>`:

```xml
<properties>
    <!-- ... -->
    <exec-maven-plugin.version>3.6.4</exec-maven-plugin.version>
</properties>
```

Then add the plugin to `<pluginManagement>`:

```xml
<build>
    <pluginManagement>
        <plugins>
            <!-- ... the lifecycle plugins from the initial pom ... -->
            <!-- Runs the application with `./mvnw exec:java` -->
            <plugin>
                <groupId>org.codehaus.mojo</groupId>
                <artifactId>exec-maven-plugin</artifactId>
                <version>${exec-maven-plugin.version}</version>
            </plugin>
        </plugins>
    </pluginManagement>
    <!-- ... the plugins block ... -->
</build>
```

In `<build><plugins>`, after the `kotlin-maven-plugin` block:

```xml
<build>
    <!-- ... the pluginManagement block ... -->
    <plugins>
        <!-- ... the kotlin-maven-plugin block from Step 2 ... -->
        <plugin>
            <groupId>org.codehaus.mojo</groupId>
            <artifactId>exec-maven-plugin</artifactId>
            <configuration>
                <mainClass>org.jetbrains.kotlin.docker.MainKt</mainClass>
            </configuration>
        </plugin>
    </plugins>
</build>
```

Run the server:

```bash
./mvnw compile exec:java
```

Expected output:

```
INFO  io.ktor.server.Application - Responding at http://0.0.0.0:8080
```

If the build fails with `must be a valid version but is '${exec-maven-plugin.version}'`, the property is missing from `<properties>`.

If the server fails with `Problem parsing XML document` or `Premature end of file` for `target/classes/logback.xml`, the `logback.xml` file in `src/main/resources` is empty. Paste the Step 3 configuration into it.

In a second terminal, call the endpoint:

```bash
curl http://localhost:8080/todos
```

The endpoint returns the todo items as JSON. Stop the server with Ctrl+C.

## Step 5: Add the test

**File:** `pom.xml` and `src/test/kotlin/org/jetbrains/kotlin/docker/TodosRouteTest.kt` (new)

Add the `junit.version` property to `<properties>`:

```xml
<properties>
    <!-- ... -->
    <junit.version>6.1.3</junit.version>
</properties>
```

Add the JUnit BOM to the `<dependencyManagement>` block from Step 1, right after the `ktor-bom` dependency:

```xml
<dependencyManagement>
    <dependencies>
        <!-- ... the ktor-bom dependency from Step 1 ... -->
        <dependency>
            <groupId>org.junit</groupId>
            <artifactId>junit-bom</artifactId>
            <version>${junit.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

The JUnit BOM doesn't manage Kotlin artifacts, so pin `kotlin-test-junit5` yourself. Add it to the same `<dependencyManagement>` block, right after the JUnit BOM:

```xml
<dependencyManagement>
    <dependencies>
        <!-- ... the junit-bom dependency ... -->
        <dependency>
            <groupId>org.jetbrains.kotlin</groupId>
            <artifactId>kotlin-test-junit5</artifactId>
            <version>${kotlin.version}</version>
        </dependency>
    </dependencies>
</dependencyManagement>
```

The `<dependencyManagement>` block sets versions. It doesn't add the dependencies to the project. The test list below declares the actual dependencies:

Add the test dependencies to `<dependencies>`:

```xml
<dependencies>
    <!-- ... the dependencies from the steps above ... -->
    <dependency>
        <groupId>io.ktor</groupId>
        <artifactId>ktor-server-test-host-jvm</artifactId>
        <scope>test</scope>
    </dependency>
    <!-- The test client deserializes JSON with it -->
    <dependency>
        <groupId>io.ktor</groupId>
        <artifactId>ktor-client-content-negotiation-jvm</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.jetbrains.kotlin</groupId>
        <artifactId>kotlin-test-junit5</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.junit.jupiter</groupId>
        <artifactId>junit-jupiter-engine</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

Make the file `TodosRouteTest.kt` with this content:

```kotlin
package org.jetbrains.kotlin.docker

import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.call.body
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class TodosRouteTest {

    @Test
    fun `GET todos returns the todo list`() = testApplication {
        application { module() }

        client = createClient {
            install(ContentNegotiation) { json() }
        }

        val response = client.get("/todos")
        assertEquals(HttpStatusCode.OK, response.status)

        val items: List<TodoItem> = response.body()
        assertEquals(3, items.size)
        assertEquals("Buy milk", items.first().title)
    }
}
```

Three details of this test:

- `client = createClient { ... }` sets the test client. The client needs its own `ContentNegotiation` plugin to deserialize the JSON.
- `createClient` and `application` are members of the `testApplication` block. Don't import them.
- The typed `body()` function is in `io.ktor.client.call`, not in `io.ktor.client.statement`.

Run the test:

```bash
./mvnw verify
```

If the build fails with `'dependencies.dependency.version' ... is missing` or `must be unique` for `kotlin-test-junit5`, the pin with `<version>` is in `<dependencies>`. Move it to `<dependencyManagement>`.

## Step 6: Build the fat JAR

**File:** `pom.xml`

A fat JAR is one JAR file with your application and all its dependencies. Docker copies this one file into the image. Add the `maven-shade-plugin.version` property to `<properties>`:

```xml
<properties>
    <!-- ... -->
    <maven-shade-plugin.version>3.6.2</maven-shade-plugin.version>
</properties>
```

Then add the plugin to `<pluginManagement>`:

```xml
<build>
    <pluginManagement>
        <plugins>
            <!-- ... the lifecycle plugins and the exec-maven-plugin entry ... -->
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-shade-plugin</artifactId>
                <version>${maven-shade-plugin.version}</version>
            </plugin>
        </plugins>
    </pluginManagement>
    <!-- ... the plugins block ... -->
</build>
```

In `<plugins>`:

```xml
<build>
    <!-- ... the pluginManagement block ... -->
    <plugins>
        <!-- ... the kotlin-maven-plugin and exec-maven-plugin blocks ... -->
        <!-- Build a fat JAR: the app and all dependencies in one file -->
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-shade-plugin</artifactId>
            <executions>
                <execution>
                    <phase>package</phase>
                    <goals>
                        <goal>shade</goal>
                    </goals>
                    <configuration>
                        <createDependencyReducedPom>false</createDependencyReducedPom>
                        <transformers>
                            <transformer implementation="org.apache.maven.plugins.shade.resource.ManifestResourceTransformer">
                                <mainClass>org.jetbrains.kotlin.docker.MainKt</mainClass>
                            </transformer>
                            <!-- Merge META-INF/services files from all dependencies -->
                            <transformer implementation="org.apache.maven.plugins.shade.resource.ServicesResourceTransformer"/>
                        </transformers>
                    </configuration>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

The `ManifestResourceTransformer` writes `Main-Class` into the JAR manifest, so `java -jar` finds the entry point. The `ServicesResourceTransformer` merges the `META-INF/services` files of all dependencies into one file for each service. Without it, only one dependency's file stays, and service loading can break.

Build the JAR:

```bash
./mvnw package
```

The build prints `[WARNING] ... overlapping resources` lines. They are expected: several dependencies contain files with the same name, and the shade plugin keeps one copy of each.

`target/` now has two JAR files:

| File | What it is |
|---|---|
| `target/kotlin-maven-docker-sample-1.0-SNAPSHOT.jar` | The fat JAR. This is the file to run and to copy into Docker. |
| `target/original-kotlin-maven-docker-sample-1.0-SNAPSHOT.jar` | Your application without dependencies. The shade plugin keeps it as a copy. |

Run the fat JAR:

```bash
java -jar target/kotlin-maven-docker-sample-1.0-SNAPSHOT.jar
```

Another way to build a fat JAR is the assembly plugin. The [Ktor documentation](https://ktor.io/docs/maven-assembly-plugin.html) shows how to configure it. This guide uses the shade plugin, because it merges the `META-INF/services` files and replaces the main artifact, so the JAR name stays short.

## Step 7: Build the Docker image

**File:** `Dockerfile` (new)

The image runs the fat JAR in a slim JRE image. Build the JAR first, because the next step copies it into the image.

Make the file `Dockerfile`:

```dockerfile
FROM eclipse-temurin:17-jre

WORKDIR /app

# Build the JAR first: ./mvnw package
COPY target/kotlin-maven-docker-sample-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

`COPY target/kotlin-maven-docker-sample-*.jar app.jar` copies the fat JAR only. The pattern doesn't match the `original-*.jar` file from Step 6, because that file name starts with `original-`.

Build the image:

```bash
docker build -t kotlin-maven-docker-sample .
```

Run the container:

```bash
docker run -d -p 8080:8080 --name todos-app kotlin-maven-docker-sample
```

`-p 8080:8080` maps port 8080 of the container to port 8080 on your machine. Check the server:

```bash
curl http://localhost:8080/todos
docker logs todos-app
```

`docker logs` shows the `Responding at http://0.0.0.0:8080` line from Step 4. Stop the container:

```bash
docker rm -f todos-app
```

## Step 8: Run the container with Docker Compose

**File:** `docker-compose.yml` (new)

Make the file `docker-compose.yml`:

```yaml
services:
  app:
    build: .
    ports:
      - "8080:8080"
```

`build: .` builds the `Dockerfile` from Step 7. Run the container in the background:

```bash
docker compose up -d --build
```

Check the server:

```bash
curl http://localhost:8080/todos
```

Stop the container:

```bash
docker compose down
```

## Step 9 (optional): Build the JAR inside Docker

**File:** `Dockerfile.multistage` (new)

Step 7 needs Java and Maven on your machine. A multi-stage build doesn't: the first stage of the build runs Maven inside a Docker image, and the second stage runs the JAR. Make the file `Dockerfile.multistage`:

```dockerfile
# Stage 1: build the JAR with Maven
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /project

COPY pom.xml .
COPY src ./src

RUN mvn -B package

# Stage 2: run the JAR
FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /project/target/kotlin-maven-docker-sample-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

Build and run it the same way as in Step 7, with `-f Dockerfile.multistage`:

```bash
docker build -f Dockerfile.multistage -t kotlin-maven-docker-sample-multistage .
docker run -d -p 8080:8080 --name todos-app kotlin-maven-docker-sample-multistage
```

Which Dockerfile to use:

| Dockerfile | Build needs Java and Maven on your machine | Build speed | Use when |
|---|---|---|---|
| `Dockerfile` | Yes: run `./mvnw package` first | Fast: it copies one JAR | You develop and build on the same machine |
| `Dockerfile.multistage` | No | Slow: every build downloads all dependencies inside Docker | The build machine has no Java, for example a CI agent with Docker only |
