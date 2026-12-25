# Nova Builder

> **Language:** **English (Current)** | [বাংলা README](README.bn.md)

**Explore:** [About Nova Builder](ABOUT.md) · [Privacy Policy](PRIVACY_POLICY.md) · [License](LICENSE) · [Copyright & Trademark](TRADEMARK_AND_COPYRIGHT.md) · [Report an Issue](https://github.com/NayaGramPlatform/NovaBuilder/issues)

[![License: Proprietary - All Rights Reserved](https://img.shields.io/badge/License-All%20Rights%20Reserved-1D4ED8?style=for-the-badge)](LICENSE)
[![Commercial & Ads: Owner Only](https://img.shields.io/badge/Play%20Store%20%26%20Ads-Owner%20Only-059669?style=for-the-badge)](TRADEMARK_AND_COPYRIGHT.md)
[![Version](https://img.shields.io/badge/Version-5.4.15%20NB-0062FF?style=for-the-badge)](https://github.com/NayaGramPlatform/NovaBuilder)

**Build Your Own Apps** — A modular, extensible Android App Development Platform taking creators from HTML/CSS/JS ideas or visual blocks to real, buildable Android Gradle projects with live sandboxed preview, isolated remote build service architecture, secure signing vault, GitHub CI/CD integration, and an AI-powered Smart Error Assistant.

> **License Notice (Not Legal Advice):** Nova Builder uses a **Proprietary Source-Available Custom License** ([`LICENSE`](LICENSE) & [`TRADEMARK_AND_COPYRIGHT.md`](TRADEMARK_AND_COPYRIGHT.md)). It is **not** an OSI-approved Open Source license. The Owner retains full rights to publish on Google Play and run ads (including AdMob). Any third-party copying, redistribution, Play Store publishing, rebranding, or monetization requires **prior written permission** from the Owner.

---

## About Nova Builder

Nova Builder is a mobile-first Android app creation workspace by NayaGramPlatform. It brings code editing, visual composition, live preview, project configuration, and build workflows into one place. The goal is to make the path from a web idea to a structured Android project clearer and more approachable—while keeping build status, signing boundaries, and platform limitations transparent.

Read the [full project overview](ABOUT.md), review the [Privacy Policy](PRIVACY_POLICY.md), or visit the [GitHub repository](https://github.com/NayaGramPlatform/NovaBuilder).

## Architecture Overview (Phase 04 & Release 05 — `v5.4.16 NB`)

Official repository: `https://github.com/NayaGramPlatform/NovaBuilder`

```text
├── backend-build-service/   # Isolated Node.js APK/AAB build API, FIFO queue, worker, Dockerfile & tests
└── app/src/main/java/com/example/
    ├── firebase/            # App Check initialization & structured Firestore error logging
    ├── data/
    │   ├── core/            # Extensible FrameworkAdapter interface & FrameworkRegistry
    │   ├── editor/          # CodeEditorEngine (syntax highlight, format, auto-close, find/replace, undo/redo)
    │   ├── model/           # Firestore-aligned models (AppProject, ActiveBuildJob, BuildLog, DisplayMode)
    │   ├── repository/      # User-isolated Firestore CRUD (projects & append-only build logs)
    │   ├── assets/          # Path-confined File & Folder Manager + broken reference detector + cleanup
    │   ├── builder/         # ProjectValidator, BuildEngine, ProjectZipImporter, VisualBuilderEngine & AndroidProjectExporter
    │   ├── build/           # RemoteBuildClient (HTTPS-enforced client for backend-build-service)
    │   ├── github/          # Retrofit GitHub API (repo create, branches, pull/push, history)
    │   ├── security/        # Android Keystore AES-256-GCM vault (SecureTokenStore, SigningCredentialStore)
    │   ├── templates/       # 11+ ready-made responsive templates, UI blocks & roadmap
    │   └── ai/              # Firebase AI Logic (Gemini) streaming error & code assistant
    └── ui/
        ├── theme/           # Royal Blue, Cyan, White, Emerald & subtle Purple M3 design system
        ├── auth/            # Google Sign-In via Jetpack Credential Manager
        ├── components/      # VisualBuilderPane, FileManagerPane, New Project, Templates, Roadmap
        ├── screens/         # Dashboard, Code/Visual/Files Editor, Sandboxed Preview, Build Center, AI Help
        └── viewmodel/       # Lifecycle-aware BuilderViewModel with debounced Auto-Save & job polling
```

---

## Capability Status Matrix (Honest Implementation Status)

| Capability | Status | Details |
| :--- | :--- | :--- |
| **Advanced Code Editor & Visual Builder** | **Implemented** | Multi-tab HTML/CSS/JS/JSON editor, syntax highlighting, find/replace, undo/redo, auto-save, visual block canvas, properties panel, and synced code preview reload. |
| **Sandboxed Live Preview** | **Implemented** | Isolated `WebView` (`allowFileAccess = false`, `allowContentAccess = false`, no JS bridge), Mobile/Tablet/Desktop/Full viewports, JS console capture. |
| **App Configuration Studio** | **Implemented** | App name, icon badge & Photo Picker app icon asset upload, package ID (reserves `org.nayagram.novabuilder` for the platform itself), version name/code, `minSdk` (API 24–35), `displayMode` (`standard`/`fullscreen`/`immersive`/`edge_to_edge`), `lightStatusBarIcons`, all 5 hex colors validated, orientation, and least-privilege permissions. |
| **Core Build Engine & Dashboard** | **Implemented** | `BuildEngine` orchestrating full config/manifest/code validation, per-stage status accuracy, APK/AAB target selector, SHA-256 archive checksums, live job status (`Queued`, `Preparing`, `Building`, `Completed`, `Failed`, `Cancelled`), cancellation, build duration, and artifact history. |
| **Project ZIP Export & Import** | **Implemented** | Exports full Android Gradle Kotlin DSL project (`nova-builder.json`, `themes.xml`, `MainActivity.kt` with `WindowInsetsControllerCompat`, env-var `signingConfigs`, SDK 35 `.github/workflows/build-android.yml`). Imports ZIP safely with zip-slip protection, entry/size limits, and signing-file exclusion (supports legacy `ng-appbuilder.json`). |
| **Secure App Signing Vault** | **Implemented** | Per-project keystore stored inside `noBackupFilesDir/nova_signing/` (excluded from backups & Firestore) with store/key passwords encrypted via Android Keystore AES-256-GCM. Explicit overwrite confirmation prevents silently replacing an existing signing identity. |
| **Backend Build Service Blueprint** | **Implemented (Self-Hosted)** | Complete `/backend-build-service/` service with timing-safe Bearer auth, FIFO queue, timeout/abort handling, `spawn(..., { shell: false })`, zip-slip checks, minimal allowlisted worker env, mandatory temp workspace cleanup, `Dockerfile`, `docker-compose.yml`, and automated tests. |
| **In-App Binary APK/AAB Compilation** | **Requires External Server / CI** | Does **not** compile locally on the phone. Real APK/AAB binaries are produced either by pushing the exported project to **GitHub Actions** or deploying `/backend-build-service/` on a Linux/Docker host with Android SDK 35 + Gradle + HTTPS TLS. When unconfigured, the app reports honest status and never fakes APK/AAB builds. |

---

## Release Diagnostics\n\nThe signed release workflow inspects the AAB for embedded native debug-symbol metadata, records any pre-stripped dependency diagnostics, and publishes the native-symbols report. When Android Gradle Plugin generates `native-debug-symbols.zip`, the workflow also attaches it to the GitHub Release and Actions artifacts. Third-party libraries that were already stripped upstream cannot have their original symbols reconstructed by this project.\n\n## Backend Build Service Environment Variables

See [`backend-build-service/.env.example`](backend-build-service/.env.example):
- `BUILD_API_TOKEN` — Required strong secret used as `Authorization: Bearer <token>`.
- `ALLOWED_ORIGINS` — Optional comma-separated CORS allowlist (empty for mobile-only).
- `PORT` — Default `8787`.
- `MAX_CONCURRENT_BUILDS`, `MAX_QUEUE_SIZE`, `BUILD_TIMEOUT_MS`, `ARTIFACT_DIR`.
- Optional runtime signing secrets (never commit keystores): `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

---

## Host App Versioning

The Nova Builder host app uses `gradle.properties` as the single source of truth: `NOVA_VERSION_NAME=5.4.16 NB` and `NOVA_VERSION_CODE=11`. The Android app module and signed-release workflow read these values from that file. Generated apps keep their own per-project `versionName` and `versionCode` from App Configuration; they are intentionally independent of Nova Builder's host-app version.

## Important Note on Platform Package ID (`org.nayagram.novabuilder`)

- **Generated user apps:** `ProjectValidator` reserves `org.nayagram.novabuilder` so user-built apps cannot collide with Nova Builder itself.
- **Nova Builder host app (`v5.4.16 NB`, `versionCode = 11`):** Default preview builds keep the package ID bound to the provisioned Firebase project (`app/google-services.json`) so Google Sign-In and Firestore work out of the box. Production releases use `-PNOVA_APPLICATION_ID=org.nayagram.novabuilder` via `.github/workflows/release-nova-builder.yml` with your registered `GOOGLE_SERVICES_JSON_BASE64` and release keystore secrets.

---

## Verification Commands
- Backend queue & path-safety tests: `node --test backend-build-service/test/queue.test.js`
- Firestore Security Rules tests: `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
- Android Unit & Robolectric tests: `./gradlew :app:testDebugUnitTest --no-daemon`
- Build check: `compile_applet`
