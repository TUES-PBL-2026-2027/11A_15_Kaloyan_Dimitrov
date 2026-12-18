# Tuestune Project Context

## Project

Tuestune is a Java 21 console music application built with Maven. It uses Hibernate/JPA and SQLite through `sqlite-jdbc`, JUnit 5 for tests, Git for version control, and GitHub Actions for CI.

## Packages and dependencies

Packages are `ui`, `service`, `repository`, `repository.orm`, and `model`.

Dependencies point one way: `ui -> service -> repository <- repository.orm`; all layers may depend on `model`. Services depend on repository interfaces and never on Hibernate. The `Main` class creates the implementations and injects dependencies through constructors.

## Domain and persistence

The model consists of abstract `Track` with `Song` and `Podcast` subclasses, `Playlist`, and `HistoryEntry`.

The database schema uses:

- `tracks` (`id`, `type`, `title`, `creator`, `duration`, `audio_path`)
- `playlists`
- `playlist_tracks` (`playlist_id`, `track_id`, `position`)
- `history` (`id`, `track_id`, `played_at`)

## Design and quality rules

- Apply encapsulation, abstraction, inheritance, and polymorphism, and follow SOLID.
- Use Strategy for sequential, shuffle, and repeat playback ordering.
- Use Observer to notify a listener that records playback history.
- Validate input and report invalid or missing values with clear exceptions.
- Avoid magic numbers, empty catch blocks, compiler warnings, and silent error handling.
- Add JUnit 5 tests for normal and edge cases with every behavior change.
- Do not commit secrets, database files, or build output.
- Do not add Docker, PostgreSQL, or `.env` files unless explicitly requested.
- Run `./mvnw test` before finishing every step.
