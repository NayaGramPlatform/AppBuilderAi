# Nova Builder

**Build Your Own Apps** — A modular, extensible Android App Development Platform designed to take creators from HTML/CSS/JS ideas to real, buildable Android projects with live preview, GitHub integration, and an AI-powered Smart Error Assistant.

> **License Notice (Draft — Not Legal Advice):** Nova Builder uses a **Source-Available Custom License** with a Dual-Licensing path ([`LICENSE`](LICENSE) & [`TRADEMARK_AND_COPYRIGHT.md`](TRADEMARK_AND_COPYRIGHT.md)). It is **not** an OSI-approved Open Source license. Commercial use, Play Store publication, rebranding, and AdMob monetization require prior written permission from the Owner. Legal terms should be reviewed by qualified counsel before public commercial launch.

---

## Architecture Overview (Phase 03)

Nova Builder separates responsibilities cleanly so new runtime engines (Flutter, React Native) and dedicated cloud build servers can be plugged in without rewriting the studio UI (official repo: `https://github.com/NayaGramPlatform/NovaBuilder`):

```text
app/src/main/java/com/example/
├── firebase/            # App Check initialization & structured Firestore error logging
├── data/
│   ├── core/            # Extensible FrameworkAdapter interface & FrameworkRegistry
│   ├── editor/          # CodeEditorEngine (syntax highlight, format, auto-close, find/replace, undo/redo)
│   ├── model/           # Firestore-aligned data models & sealed UI states
│   ├── repository/      # User-isolated Firestore CRUD (projects & build logs)
│   ├── assets/          # Path-confined File & Folder Manager + broken reference detector
│   ├── builder/         # ProjectValidator, VisualBuilderEngine & Android Gradle ZIP Exporter
│   ├── github/          # Retrofit GitHub API (repo create, branches, pull/push, history)
│   ├── security/        # Android Keystore AES-256-GCM local token vault
│   ├── templates/       # 11+ ready-made responsive templates, UI blocks & roadmap
│   └── ai/              # Firebase AI Logic (Gemini) streaming error & code assistant
└── ui/
    ├── theme/           # Royal Blue, Cyan, White, Emerald & subtle Purple M3 design system
    ├── auth/            # Google Sign-In via Jetpack Credential Manager
    ├── components/      # VisualBuilderPane, FileManagerPane, New Project, Templates, Roadmap
    ├── screens/         # Dashboard, Code/Visual/Files Editor, Sandboxed Preview, Build Center, AI Help
    └── viewmodel/       # Lifecycle-aware BuilderViewModel with debounced Auto-Save
```

---

## Phase 01, Phase 02 & Phase 03 Capabilities

| Area | Implemented Features |
| :--- | :--- |
| **Advanced Code Editor** | HTML/CSS/JS/JSON syntax highlighting, auto-indentation & formatter, auto-closing brackets/quotes/HTML tags, line numbers, Search & Replace (match case + replace all), Undo/Redo stack, Copy/Cut/Paste, multiple file tabs (including custom project files), Auto-Save toggle (debounced) & Manual Save, quick symbol bar, autocomplete suggestion chips, and live error/warning indicators. |
| **Live Preview System** | Strictly sandboxed `WebView` (`allowFileAccess = false`, `allowContentAccess = false`, mixed content disabled, no JS bridge), **Mobile / Tablet / Desktop / Full** viewports, fullscreen overlay toggle, Auto-Update toggle, manual refresh, and live JS error console. |
| **Visual App Builder** | Component palette (`Navigation`, `Text`, `Button`, `Image`, `Input`, `Card`, `Container`), reorderable canvas (move up/down, duplicate, delete), live styled preview, **Properties Panel** (text, colors, font size, border width, corner radius, shadow, padding, alignment), persisted JSON state, and one-tap **Sync Code** directly into `index.html` & `styles.css`. |
| **Project File Manager** | Create folders & text files, open extra `.html/.css/.js/.json` files directly inside the Code Editor, rename, duplicate, delete **with confirmation dialog**, zero-permission Photo Picker & file upload, JSON backup export/import, and automatic **broken local file reference detection**. |
| **Ready-Made Templates** | All 11 requested templates (+ bonus Daily Task & Focus): Blank HTML Project, Business Website, Portfolio Website, Educational App, Islamic Learning App, News & Blog App, E-commerce UI Template, Calculator App, Notes App, Quiz App, and Dashboard Template — filterable by category. |
| **App Customization** | App Name, Icon Label, Package Name, Version Name/Code, Primary/Secondary/Splash/Status Bar/Navigation Bar hex colors, Screen Orientation (`portrait`/`landscape`/`sensor`), Android permissions selector, and exported `colors.xml` + `themes.xml` + `ng-appbuilder.json`. |
| **GitHub CI/CD & AI** | Encrypted on-device PAT, repo/branch management, commit history, AI debugging assistant (Firebase AI Logic Gemini, Bengali & English), and resilient `.github/workflows/build-ng-appbuilder.yml` that detects `./gradlew` or falls back cleanly to system Gradle `9.3.1` when wrapper binaries are absent. |

---

## Android Build System — Honest Status & Infrastructure Requirements

Native binary compilation (`.apk` / `.aab`) **does not run directly inside the Android client device** because executing arbitrary Gradle/Android SDK builds on-device is unsafe and resource-prohibitive.

- **Working Now:**
  - Real static code & Android manifest validation with detailed error/warning logs.
  - Real export of a complete, Android Studio-compatible Gradle Kotlin DSL project ZIP (`MainActivity.kt`, `AndroidManifest.xml`, `colors.xml`, `themes.xml`, `splash_background.xml`, permissions, assets, and bundled HTML/CSS/JS).
  - Automated `.github/workflows/build-android.yml` generation so pushing to GitHub triggers real `assembleDebug` (APK) and `bundleRelease` (AAB) artifacts on GitHub Actions runners.
- **Required for Dedicated In-Platform Cloud Builds (Future Backend Phase):**
  - Containerized build server (Docker/Kubernetes with strict CPU, memory, network, and timeout isolation per build job).
  - Pre-installed JDK 17/21, Android SDK Command-Line Tools, Build-Tools, and Gradle cache.
  - Authenticated job queue, signed artifact storage (release keystore vault), and webhook streaming back to the mobile studio.

---

## Security Practices
- Zero hardcoded API keys, GitHub tokens, passwords, or secrets in source code.
- Optional user-supplied GitHub tokens are encrypted locally with **Android Keystore (AES-256-GCM)** and are never written to Firestore or logs.
- User data is strictly isolated per Google account via Firestore Security Rules (`users/{userId}/projects/...`).
- Local project file operations enforce canonical path confinement to block directory traversal.
- Live Preview WebView runs in a strict sandbox with zero access to platform secrets, tokens, or private files.
- `android:allowBackup="false"` prevents unintended cloud backup of local app-private files.
- **Important:** Never commit or paste personal access tokens into chat or source files. If a token was ever shared, revoke and rotate it immediately in GitHub Settings.

---

## Verification
- Firestore Security Rules unit tests: `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
- Android Unit Tests: `./gradlew :app:testDebugUnitTest`
- Build Verification: `compile_applet` / `./gradlew :app:assembleDebug`

