# TuesTune

[![CI](https://github.com/TUES-PBL-2026-2027/11A_15_Kaloyan_Dimitrov/actions/workflows/ci.yml/badge.svg)](https://github.com/TUES-PBL-2026-2027/11A_15_Kaloyan_Dimitrov/actions/workflows/ci.yml)

TuesTune is a Java 21 web application for streaming and managing a personal music library.  
It provides a REST API for songs, podcasts, playlists, and playback.  
The application uses Spring Boot, PostgreSQL, and Flyway for persistence and schema migrations.

## Run with Docker

Requires Docker Compose. Create an untracked `.env` file in the repository root with `POSTGRES_DB`, `DB_USERNAME`, `DB_PASSWORD`, `DB_URL`, and `MEDIA_DIR`. Choose a strong local database password. Set `DB_URL` to the PostgreSQL JDBC URL for local development; Compose overrides it so the app connects to the `postgres` service. Then build and start the database and application:

```powershell
docker compose up --build -d
docker compose logs -f app
```

Open [http://localhost:8080](http://localhost:8080). The generated preview audio is stored in the `media_data` named volume and survives container recreation. Stop the services with:

```powershell
docker compose down
```

## Run locally

Requires Docker Compose and Java 21. Create the untracked `.env` file described above, then start only the database:

```shell
docker compose up -d postgres
Get-Content .env | ForEach-Object {
  if ($_ -match '^([^#=]+)=(.*)$') {
    [Environment]::SetEnvironmentVariable($matches[1], $matches[2], 'Process')
  }
}
.\mvnw.cmd spring-boot:run
```

The database service uses the values in `.env`; the PowerShell commands also load the application connection settings into the current shell.

The sample catalogue generates 30-second WAV preview clips in the media directory at startup when it contains no audio files; the catalogue durations remain unchanged. To use your own audio instead, set `MEDIA_DIR` to a directory containing files at the relative paths in `sample-tracks.csv` before starting the application. The audio endpoint supports byte-range requests for seeking.

## Run on Kubernetes

The manifests use the `tuestune:latest` image. Build it and make it available to your cluster before applying the manifests; for a remote cluster, push it to a registry and update `image` in `k8s/app.yaml`. The Ingress expects an NGINX Ingress controller and the host `tuestune.local`.

Create a private file outside the repository containing only `DB_USERNAME` and `DB_PASSWORD`, one `KEY=value` entry per line. Do not commit this file. Create the namespace and credential Secret, then apply the Kustomize resources:

```shell
docker build -t tuestune:latest .
kubectl apply -f k8s/namespace.yaml
kubectl create secret generic tuestune-db-credentials --namespace tuestune --from-env-file="C:\secure-path\tuestune-db-credentials.env"
kubectl apply -k k8s/
```

`k8s/secret.example.yaml` contains placeholders only and is deliberately excluded from `kustomization.yaml`; do not apply it. The app Deployment uses one replica because its player state is session-scoped, and its media directory is backed by one persistent volume claim.

## Tests

```shell
.\mvnw.cmd test
```
