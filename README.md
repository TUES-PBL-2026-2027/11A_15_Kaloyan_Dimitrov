# TuesTune

[![CI](https://github.com/TUES-PBL-2026-2027/11A_15_Kaloyan_Dimitrov/actions/workflows/ci.yml/badge.svg)](https://github.com/TUES-PBL-2026-2027/11A_15_Kaloyan_Dimitrov/actions/workflows/ci.yml)

TuesTune is a Java 21 web app for listening to a shared catalogue of songs and podcasts. Create an account to search the library, play and seek through audio, manage personal playlists, and view your playback history. The player supports sequential, shuffle, and repeat playback. The browser handles audio playback; the server maintains each session's playback queue and order.

The app uses Spring Boot, PostgreSQL, and Flyway. On an empty database it seeds a sample catalogue; when the media directory contains no audio, it generates 30-second WAV preview tones for those sample entries. The catalogue's listed durations do not change to match the previews.

## Run locally

Prerequisites: Java 21, Docker with Compose, and a running Docker engine. Commands below use Windows PowerShell; run them from the repository root.

Create a private `.env` file in the repository root containing these five settings. Choose your own database password; do not commit the file. The database name in `DB_URL` must match `POSTGRES_DB`:

```text
POSTGRES_DB=tuestune
DB_USERNAME=tuestune
DB_PASSWORD=<choose-a-local-password>
DB_URL=jdbc:postgresql://localhost:5432/tuestune
MEDIA_DIR=media
```

Replace `<choose-a-local-password>` with the actual password. Use simple unquoted `KEY=value` lines; the PowerShell loader below does not interpret shell quoting. Start PostgreSQL, load the settings into the current terminal, and run the app with the Maven Wrapper:

```powershell
docker compose up -d postgres
Get-Content .env | ForEach-Object {
  if ($_ -match '^([^#=]+)=(.*)$') {
    [Environment]::SetEnvironmentVariable($matches[1], $matches[2], 'Process')
  }
}
.\mvnw.cmd spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080), create an account, and log in. Stop the app with Ctrl+C and stop the database with `docker compose stop postgres`.

The local media directory defaults to `media` relative to the app's working directory. To use your own files, the track records' `audio_path` values must point to files relative to `MEDIA_DIR`; placing files in the folder alone does not add catalogue entries. Audio streaming supports HTTP byte-range requests for seeking.

## Run with Docker Compose

Prerequisites: Docker with Compose and a running Docker engine. Create the private `.env` file described above, then run:

```powershell
docker compose up --build -d
docker compose logs -f app
```

Open [http://localhost:8080](http://localhost:8080) and create an account. Press Ctrl+C to leave the logs. Compose waits for PostgreSQL to become healthy before starting the app, overrides `DB_URL` to use the `postgres` service, and mounts the `media_data` named volume at `/media`. PostgreSQL data is stored in the `postgres_data` named volume.

```powershell
docker compose down
```

This stops and removes the containers but preserves the named volumes. Compose, a local run, and Kubernetes may use different databases and media directories; data is not automatically copied between them.

## Run on Kubernetes

Prerequisites: a running cluster, `kubectl`, Docker to build the image, and a cluster storage provisioner for the PostgreSQL and media persistent volume claims. The manifests use one app replica and the local image name `tuestune:latest`.

1. Build the image and make it available to the cluster:

   ```powershell
   docker build -t tuestune:latest .
   ```

   Load it into your cluster using your cluster's image-loading method. For a regular kind cluster, use `kind load docker-image tuestune:latest --name <cluster-name>`. A remote cluster needs a registry-accessible image: push the image and update `image` in `k8s/app.yaml`.

2. Create a private file **outside the repository** containing `DB_USERNAME` and `DB_PASSWORD` as unquoted `KEY=value` lines. Choose a database password and do not commit the file. Create the namespace and Secret, then apply the manifests:

   ```powershell
   kubectl apply -f k8s/namespace.yaml
   kubectl create secret generic tuestune-db-credentials --namespace tuestune --from-env-file="C:\secure-path\tuestune-db-credentials.env"
   kubectl apply -k k8s/
   kubectl rollout status statefulset/postgres -n tuestune
   kubectl rollout status deployment/tuestune -n tuestune
   kubectl get pods -n tuestune
   ```

   Replace the Secret file path with your own. The placeholder-only `k8s/secret.example.yaml` is intentionally excluded from the Kustomize resources; it is not the real Secret. If a database volume already exists, use its existing credentials.

3. Access the app without an Ingress controller:

   ```powershell
   kubectl port-forward -n tuestune service/tuestune 8080:80
   ```

   Open [http://localhost:8080](http://localhost:8080). Press Ctrl+C to stop the port-forward. Alternatively, the included Ingress requires an NGINX Ingress controller and a `tuestune.local` host mapping to that controller.

Kubernetes uses its own database and media volumes, separate from Compose. On a new cluster, the sample catalogue and preview audio are seeded again; your local tracks will not appear unless you transfer their database records and media files.

## Tests

With Java 21 and Docker running, execute the test suite with one command from the repository root:

```powershell
.\mvnw.cmd test
```

On macOS or Linux use `./mvnw test`. Integration tests use Testcontainers and are skipped if Docker is unavailable.

## Architecture

The static browser UI calls the REST controllers. Controllers delegate to services; services use repositories and model objects. Spring Data repositories persist the model in PostgreSQL, while audio files live in the configured media directory.

```mermaid
flowchart TD
    Browser["Browser UI"] --> Web["Web: REST controllers"]
    Web --> Service["Service: player, library, playlists, history, authentication"]
    Service --> Repository["Repository: Spring Data"]
    Repository --> Database[("PostgreSQL")]
    Service --> Model["Model: user, track, playlist, history"]
    Repository --> Model
    Service --> Media[("Media files")]
```

See the [E/R diagram](docs/er-model.md) for the database tables and relationships.

## Design patterns

### Strategy: playback order

- **Problem:** Choosing the next or previous track needs to behave differently for sequential, shuffle, and repeat modes.
- **Pattern:** `Player` delegates navigation to a `PlaybackOrder` strategy that can be changed at runtime.
- **Why it fits:** The player does not need separate navigation logic for each mode, and another order can implement the same interface.
- **Where:** `bg.tues.music.service.PlaybackOrder`, `SequentialOrder`, `ShuffleOrder`, `RepeatOrder`, and `Player`; `bg.tues.music.web.PlayerController` selects the strategy.

### Observer: playback history

- **Problem:** Starting a track should record listening history without making the player responsible for persistence.
- **Pattern:** `Player` notifies registered `PlaybackListener` observers when a track starts; `HistoryService` listens and saves an entry.
- **Why it fits:** The player can publish playback events without depending directly on the history repository.
- **Where:** `bg.tues.music.service.Player`, `PlaybackListener`, and `HistoryService`; `bg.tues.music.config.PlaybackConfiguration` registers the listener.

## REST endpoints

Except for registration, login, and CSRF token retrieval, `/api/**` requires an authenticated session. State-changing requests require a CSRF token: call `GET /api/auth/csrf`, then send the `XSRF-TOKEN` cookie value in the `X-XSRF-TOKEN` header. The browser UI handles this.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/auth/csrf` | Obtain the CSRF cookie. |
| POST | `/api/auth/register` | Register a user with username and password. |
| POST | `/api/auth/login` | Log in and create a session. |
| POST | `/api/auth/logout` | Log out and invalidate the session. |
| GET | `/api/auth/me` | Get the current user. |
| GET | `/api/tracks` | List tracks; optional `search` query parameter filters the catalogue. |
| GET | `/api/tracks/{id}` | Get a track by ID. |
| GET | `/api/tracks/{id}/audio` | Stream audio, including byte-range requests. |
| GET | `/api/playlists` | List the current user's playlists. |
| POST | `/api/playlists` | Create a playlist with `name`. |
| GET | `/api/playlists/{id}` | Get a playlist. |
| DELETE | `/api/playlists/{id}` | Delete a playlist. |
| POST | `/api/playlists/{id}/tracks` | Add a track using `trackId`; rejects a track already in that playlist. |
| DELETE | `/api/playlists/{id}/tracks/{position}` | Remove the track at a zero-based playlist position. |
| GET | `/api/player` | Get the session's player state. |
| POST | `/api/player/play-track/{trackId}` | Start a track using the library as the queue. |
| POST | `/api/player/play-playlist/{playlistId}` | Start a playlist. |
| POST | `/api/player/next` | Advance according to the playback order. |
| POST | `/api/player/previous` | Move to the previous track according to the playback order. |
| PUT | `/api/player/order` | Set `order` to `SEQUENTIAL`, `SHUFFLE`, or `REPEAT`. |
| GET | `/api/history` | List the current user's playback history. |
| GET | `/actuator/health` | Check application health. |

Player state responses include `trackStarted`, which indicates whether that request started a track. A `false` value on next or previous means the playback order had no track to move to.

## CI/CD

GitHub Actions runs Maven verification, ArchUnit layer and package-cycle checks, coverage reporting, and Kubernetes manifest validation on pull requests and pushes to `main`. A push of a `v*` tag runs the release workflow: it verifies the app, attaches the runnable JAR to a GitHub Release, and publishes version-tagged and `latest` Docker images to GitHub Container Registry using `GITHUB_TOKEN`.
