# Tuestune Project Context

## Project and stack

Tuestune is a Java 21 music streaming web application for a school project. It uses Spring Boot 3, Maven Wrapper, Spring Data JPA with Hibernate, PostgreSQL, Flyway, JUnit 5, Mockito, Testcontainers, Docker, Kubernetes, Git, and GitHub Actions. The plain HTML, CSS, and JavaScript frontend is served from `src/main/resources/static` and communicates only with the REST API.

## Packages and dependencies

Packages under `bg.tues.music` are `web`, `service`, `repository`, `model`, and `config`.

Dependencies point one way: `web -> service -> repository -> model`. Controllers contain no business rules; services do not import `web` or Spring MVC types; entities are never returned directly from controllers. Use constructor injection only.

## Domain and persistence

The model consists of abstract `Track` with `Song` and `Podcast` subclasses, `Playlist`, and `HistoryEntry`.

The schema is managed only by Flyway migrations. Hibernate uses `ddl-auto: validate`. Tables are:

- `tracks` (`id`, `type`, `title`, `creator`, `duration_seconds`, `audio_path`)
- `playlists`
- `playlist_tracks` (`playlist_id`, `track_id`, `position`)
- `history` (`id`, `track_id`, `played_at`)

## Design and quality rules

- Apply encapsulation, abstraction, inheritance, and polymorphism, and follow SOLID.
- Use Strategy for sequential, shuffle, and repeat playback ordering.
- Use Observer to notify a listener that saves playback history.
- Validate input and report errors as clear RFC 7807 problem responses.
- Avoid magic numbers, empty catch blocks, compiler warnings, and silent error handling.
- Add tests for normal and edge cases with every behavior change.
- Configure secrets and application settings through environment variables; never commit secrets, `.env` files, media files, or build output.
- Run `./mvnw test` before finishing every step.
