# Nova Builder — Backend Build Service

Self-hosted, isolated Android APK/AAB compilation service designed for **Nova Builder** (`https://github.com/NayaGramPlatform/NovaBuilder`).

## Endpoints
- `GET /health` — Reports server reachability, Android SDK presence, Gradle availability, and queue depth.
- `GET /v1/builds` — Lists recent build jobs (requires `Authorization: Bearer <BUILD_API_TOKEN>`).
- `POST /v1/builds` — Submits an APK/AAB build job (`{ projectName, packageName, target, archiveBase64 }`).
- `GET /v1/builds/:id` — Returns job status (`queued`, `preparing`, `building`, `completed`, `failed`, `cancelled`), progress, duration, and artifact metadata.
- `POST /v1/builds/:id/cancel` — Cancels a queued or active job.
- `GET /v1/builds/:id/logs` — Returns structured build logs.
- `GET /v1/builds/:id/artifact` — Streams the compiled `.apk` or `.aab` with `X-Artifact-SHA256`.

## Deployment (Docker)
1. Copy `.env.example` to `.env` and set a strong `BUILD_API_TOKEN`.
2. Run `docker compose up --build -d` behind a TLS reverse proxy (HTTPS is required by Nova Builder's Android client).
3. Enter your HTTPS server URL and Bearer token inside **Nova Builder → Build Center → Remote Build Server**.

## Security Model
- Timing-safe Bearer token validation (`BUILD_API_TOKEN`); refuses requests if unconfigured.
- No shell invocation (`child_process.spawn(..., { shell: false })`).
- Zip-slip path validation and decompression caps before unpacking user archives.
- Minimal allowlisted environment passed to Gradle (API token never leaks into user builds).
- Mandatory temporary workspace cleanup inside `finally`.
- Honest `TOOLCHAIN_UNAVAILABLE` error when Android SDK or Gradle is absent.

## Run Unit Tests
```bash
npm test
```
