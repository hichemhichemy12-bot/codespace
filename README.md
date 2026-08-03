# Android Projects Builder

A native Android application that lets you **generate complete Gradle Android projects on-device**, **push them straight to GitHub**, **open a Codespace**, and **export the project as a ready-to-import ZIP**.

The app is written entirely in **Kotlin + Jetpack Compose + Material 3**, uses **Hilt** for DI, **Retrofit/OkHttp** for the GitHub REST API, **DataStore + EncryptedSharedPreferences** for secure token storage, and follows a single-activity MVVM-by-feature architecture with a clear `core → data → domain → ui` layering.

---

## Features

| Area | What's included |
|---|---|
| Project generation | 4 templates: Basic Activity, Compose Empty, Compose + Navigation, Android Library. Generates `settings.gradle.kts`, root `build.gradle.kts`, version catalog, `app/build.gradle.kts`, manifest, resources, MainActivity source, proguard rules, wrapper props, README, .gitignore |
| Export | Bundles generated files into a `.zip` in the device cache and shares via the system share sheet (FileProvider) |
| GitHub OAuth | Device Flow (no client secret needed in the APK), PKCE-friendly. Code shown inside the app, user types it into github.com/login/device |
| Secure storage | EncryptedSharedPreferences with an AES-256 master key in the Android Keystore |
| Codespace lifecycle | List / create / start / stop on the GitHub Codespaces REST API |
| File CRUD | Read, edit, commit changes, and upload binary files via `PUT /repos/{owner}/{repo}/contents/{path}` with base64 encoding |
| UX | Material 3, edge-to-edge, dark mode, snackbar host, optimistic progress for every transfer via `OkHttp` Interceptors |
| Reliability | Connect / read / write timeouts on OkHttp, error types mapped to user-readable messages, retry buttons everywhere |

---

## Open in Android Studio

1. Open **Android Studio Hedgehog** (2023.1.1) or newer.
2. Choose **Open** → select this generated ZIP after extracting → open the `AndroidStudioProjectsBuilder/` project folder.
3. Wait for Gradle sync; the wrapper will be downloaded automatically.
4. Create a `local.properties` file (template included) and fill in:
   - `GITHUB_OAUTH_CLIENT_ID` — from your GitHub OAuth app registration
   - `GITHUB_REDIRECT_URI` — matches the registered callback (`com.genspark.androidbuilder://oauth2callback` by default)
5. Run the `app` configuration on any emulator / device running API 24+.

---

## GitHub OAuth setup

1. Create a new **OAuth App** at https://github.com/settings/applications/new (use **Device Flow** if you stick with the bundled `_auth/Device` flow — GitHub will not require a secret).
2. Set the **Device callback URL** to anything you like — GitHub uses the user code instead.
3. For web-based flows via AppAuth, set the **Authorization callback URL** to `com.genspark.androidbuilder://oauth2callback`.
4. Required scopes: `repo`, `codespace`, `user`, `workflow` (read + write to repositories and create / stop Codespaces).

---

## Architecture

```
app/
├── build.gradle.kts
├── src/main/AndroidManifest.xml
├── src/main/java/com/genspark/androidbuilder
│   ├── app/                   Application + single Activity
│   ├── core/
│   │   ├── network/          OkHttp interceptors (auth + progress) + Retrofit module
│   │   ├── storage/          SecureTokenStorage (EncryptedSharedPreferences), UserPreferences (DataStore)
│   │   └── util/             Base64, AppResult/AppError
│   ├── data/
│   │   ├── auth/             GitHubDeviceAuthManager, AuthApi
│   │   ├── repo/             RepoApi, RepoContentsApi, GitHubRepository façade
│   │   ├── codespace/        CodespaceApi
│   │   └── template/         AndroidProjectBuilder (templates + ZIP archiver)
│   ├── domain/model/         Pure Kotlin data classes
│   ├── di/                   Hilt modules + entry points
│   └── ui/
│       ├── theme/            Material 3 colors + typography
│       ├── nav/              AppNavHost, Routes
│       ├── login/            LoginViewModel + LoginScreen
│       ├── repos/            Repositories browse + create
│       ├── codespace/        List / create / stop + file listing
│       ├── editor/           Read + edit + commit text + upload binary
│       ├── creator/          Template selection + spec + ZIP + push to GitHub
│       ├── export/           Share the produced ZIP
│       └── components/       Reusable LoadingState, ErrorState, ProgressOverlay
└── src/main/res/             Themes, colors, icons, network security config, FileProvider paths
```

---

## Security notes

* Tokens are encrypted with **AES-256 GCM** in EncryptedSharedPreferences, backed by a **non-exportable Keystore key**.
* No client secret is embedded. GitHub OAuth Device Flow is used so the public client ID can be openly included.
* Network security config disallows cleartext traffic (`http://`) — the app only talks to `api.github.com` / `github.com`.
* Backup rules exclude shared preferences so the OS cannot leak tokens via cloud backup or device transfer.

---

## Compatibility

| Component | Target |
|---|---|
| `compileSdk` | 35 |
| `targetSdk` | 35 |
| `minSdk` | 24 (Android 7.0 Nougat) |
| JDK | 17 |
| AGP | 8.5.2 |
| Kotlin | 2.0.21 |
| Compose BOM | 2024.10.00 |
| Modern Material 3 APIs | ✔ |
| GitHub REST API version | `2022-11-28` |

---

## Known limitations at delivery

* This archive does **not** include a compiled APK — Gradle / Android Studio must build it on first sync.
* A few template wrappers (`gradlew`, `gradlew.bat`) are stubs; Android Studio regenerates them on the first sync.
* `signingConfigs` are not generated; configure your own release key.

For a complete walk-through see `docs/` (empty placeholder for future handbooks).
# codespace
