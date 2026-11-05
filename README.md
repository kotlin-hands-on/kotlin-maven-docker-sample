# Kotlin Maven Docker Sample

Tutorial: TBD

Configuration guide: [Maven](maven.md) | [Steps from initial to complete](steps.md)

A sample project that shows how to build and package a Ktor web server with Maven, and how to run it in a Docker container. The server has one endpoint: `GET /todos` returns the todo items as JSON.

## Getting started

### Prerequisites

- Java 17 or higher
- Docker, for the Docker part. The Compose plugin must work: `docker compose version` prints a version.

### Build and test

```bash
cd initial  # or cd complete
./mvnw verify
```

### Run

The `initial/` project has no code, so run all commands in this section from `complete/`.

Run the server:

```bash
cd complete
./mvnw compile exec:java
```

Run the packaged application:

```bash
cd complete
./mvnw package
java -jar target/kotlin-maven-docker-sample-1.0-SNAPSHOT.jar
```

Run the Docker container:

```bash
cd complete
./mvnw package
docker compose up -d --build
```

In all three cases, the server answers on port 8080:

```bash
curl http://localhost:8080/todos
```

## Project structure

This repository has two versions of the same project:

```
kotlin-maven-docker-sample/
├── initial/                  # Empty Kotlin Maven project
│   └── pom.xml
│
└── complete/                 # Ktor server, packaged and containerized
    ├── pom.xml               # Ktor, shade, and exec plugins
    ├── src/
    ├── Dockerfile            # Copies the fat JAR into a JRE image
    ├── Dockerfile.multistage # Builds the JAR inside Docker (optional)
    └── docker-compose.yml
```

### Application code

`complete/` contains a Ktor server with one endpoint:

- **`GET /todos`**: returns the todo items as JSON.

## Technologies

- **Java**: 17
- **Kotlin**: 2.4.21
- **Ktor**: 3.6.1
- **JUnit**: 6.1.3
- **Maven**: 3.9.16 (with the Maven Wrapper)
- **Docker** and Docker Compose
