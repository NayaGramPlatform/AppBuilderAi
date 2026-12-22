# NG AppBuilder

**Build Your Own Apps** — A modular, extensible Android App Development Platform designed to take creators from HTML/CSS/JS ideas to real, buildable Android projects with live preview, GitHub integration, and an AI-powered Smart Error Assistant.

> **License Notice (Draft — Not Legal Advice):** NG AppBuilder uses a **Source-Available Custom License** with a Dual-Licensing path ([`LICENSE`](LICENSE) & [`TRADEMARK_AND_COPYRIGHT.md`](TRADEMARK_AND_COPYRIGHT.md)). It is **not** an OSI-approved Open Source license. Commercial use, Play Store publication, rebranding, and AdMob monetization require prior written permission from the Owner. Legal terms should be reviewed by qualified counsel before public commercial launch.

---

## Architecture Overview (Phase 02)

NG AppBuilder separates responsibilities cleanly so new runtime engines (Flutter, React Native) and dedicated cloud build servers can be plugged in without rewriting the studio UI:

```text
app/src/main/java/com/example/
├── firebase/            # App Check initialization & structured Firestore error logging
├── data/
│   ├── core/            # Extensible FrameworkAdapter interface & FrameworkRegistry
│   ├── model/           # Firestore-aligned data models & sealed UI states
│   ├── repository/      # User-isolated Firestore CRUD (projects & build logs)
│   ├── assets/          # Zero-permission app-private File & Folder Manager (path-confined)
│   ├── builder/         # ProjectValidator & Android Gradle + GitHub Actions ZIP Exporter
│   ├── github/          # Retrofit GitHub API (repo create, branches, pull/push, history)
│   ├── security/        # Android Keystore AES-256-GCM local token vault
│   ├── templates/       # Starter app templates, UI blocks & roadmap definitions
│   └── ai/              # Firebase AI Logic (Gemini) streaming error & code assistant
└── ui/
    ├── theme/           # Royal Blue, White, Cyan & Emerald M3 design system + bundled fonts
    ├── auth/            # Google Sign-In via Jetpack Credential Manager
    ├── components/      # Reusable modal sheets (New Project, Templates, Roadmap, GitHub)
    ├── screens/         # Dashboard, Editor/File Manager, Sandboxed Preview, Build Center, AI Help
    └── viewmodel/       # Lifecycle-aware BuilderViewModel scoped per authenticated UID
```

---

## Phase 01 & Phase 02 Capabilities

| Area | Implemented Features |
| :--- | :--- |
| **Core Architecture** | Pluggable `FrameworkAdapter` registry (`HTML_WEB` active; `FLUTTER_PLANNED` & `REACT_NATIVE_PLANNED` adapters ready for future engines). |
| **Project Management** | Create, edit, duplicate, delete, cloud sync (Firestore), standalone `.json` project export/import, app name, package name, version name/code, splash color, orientation, and theme accent. |
| **File & Folder Manager** | App-private project folders (`pages`, `css`, `js`, `assets`, `components`), create/delete custom files & folders, zero-permission Photo Picker & SAF document import. |
| **Live Preview** | Hardened sandboxed `WebView` (`allowFileAccess = false`, `allowContentAccess = false`, URL filtering), Mobile/Tablet/Full viewport switcher, real JS console capture. |
| **GitHub Integration** | Connect with encrypted on-device PAT (or AI Studio's official GitHub panel), create repositories, list/create branches, import/pull by branch, commit & push with custom commit messages, and inspect commit history. |
| **Android Build Config** | App Icon label & color, Splash Screen theme XML generation, Android Permissions selector (with Play Policy warnings on sensitive permissions), multi-step static validation & audit report, and real Gradle Kotlin DSL ZIP + `.github/workflows/build-android.yml` generator. |
| **AI Smart Assistant** | Project-aware Gemini streaming assistant via Firebase AI Logic with automatic failover (no client-side API key required), supporting Bengali and English error explanations. |

---

## Android Build System — Honest Status & Infrastructure Requirements

Native binary compilation (`.apk` / `.aab`) **does not run directly inside the Android client device** because executing arbitrary Gradle/Android SDK builds on-device is unsafe and resource-prohibitive.

- **Working Now:**
  - Real static code & Android manifest validation with detailed error/warning logs.
  - Real export of a complete, Android Studio-compatible Gradle Kotlin DSL project ZIP (`MainActivity.kt`, `AndroidManifest.xml`, `themes.xml`, `splash_background.xml`, permissions, assets, and bundled HTML/CSS/JS).
  - Automated `.github/workflows/build-android.yml` generation so pushing to GitHub triggers real `assembleDebug` (APK) and `bundleRelease` (AAB) artifacts on GitHub Actions runners.
- **Required for Dedicated In-Platform Cloud Builds (Future Backend Phase):**
  - Containerized build server (Docker/Kubernetes with strict CPU, memory, network, and timeout isolation per build job).
  - Pre-installed JDK 17, Android SDK Command-Line Tools, Build-Tools, and Gradle cache.
  - Authenticated job queue, signed artifact storage (release keystore vault), and webhook streaming back to the mobile studio.

---

## Security Practices
- Zero hardcoded API keys, GitHub tokens, passwords, or secrets in source code.
- Optional user-supplied GitHub tokens are encrypted locally with **Android Keystore (AES-256-GCM)** and are never written to Firestore or logs.
- User data is strictly isolated per Google account via Firestore Security Rules (`users/{userId}/projects/...`).
- Local project file operations enforce canonical path confinement to block directory traversal.
- `android:allowBackup="false"` prevents unintended cloud backup of local app-private files.
- **Important:** Never commit or paste personal access tokens into chat or source files. If a token was ever shared, revoke and rotate it immediately in GitHub Settings.

---

## Verification
- Firestore Security Rules unit tests: `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
- Android Unit Tests: `./gradlew :app:testDebugUnitTest`
- Build Verification: `compile_applet` / `./gradlew :app:assembleDebug`
