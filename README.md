# TuesTune

[![CI](https://github.com/TUES-PBL-2026-2027/11A_15_Kaloyan_Dimitrov/actions/workflows/ci.yml/badge.svg)](https://github.com/TUES-PBL-2026-2027/11A_15_Kaloyan_Dimitrov/actions/workflows/ci.yml)

TuesTune is a Java 21 web application for streaming and managing a personal music library.  
It provides a REST API for songs, podcasts, playlists, and playback.  
The application uses Spring Boot, PostgreSQL, and Flyway for persistence and schema migrations.

## Build

Requires Java 21; the Maven Wrapper downloads and runs Maven.

```shell
./mvnw spring-boot:run
```

## Tests

```shell
./mvnw test
```
