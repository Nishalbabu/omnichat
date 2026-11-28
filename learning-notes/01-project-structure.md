# OMNICHAT Project Structure Guide

This guide explains how the files inside `E:\Development\OMNICHAT\android-app\` are organized and how they connect together when Android builds and launches **OMNICHAT**.

---

## Big Picture: Folder Map

```text
android-app/
├── settings.gradle.kts                 # Project name, module list, library servers
├── build.gradle.kts                    # Top-level plugin declarations
├── gradle.properties                   # Gradle JVM & Kotlin build settings
├── local.properties                    # Local path to your Android SDK (not in Git)
├── gradle/
│   ├── libs.versions.toml              # Central version catalog for plugins & libraries
│   └── wrapper/                        # Locks the exact Gradle version (9.6.0)
└── app/
    ├── build.gradle.kts                # Build rules & dependencies for the :app module
    └── src/main/
        ├── AndroidManifest.xml         # App ID card for the Android OS
        ├── res/
        │   └── values/
        │       ├── strings.xml         # Text strings (app_name = "OMNICHAT")
        │       └── themes.xml          # Base window theme before Compose renders
        └── java/com/omnichat/app/
            ├── MainActivity.kt         # Entry Activity + root Compose screen
            └── ui/theme/Theme.kt       # Material 3 light/dark/dynamic color theme
```

---

## 1. `settings.gradle.kts` — The Project Map

**What it is:** The first file Gradle reads when opening `android-app/`.  
**Why we need it:** Gradle needs to know:
1. **Where to download plugins and libraries** (`pluginManagement` and `dependencyResolutionManagement` point to `google()` and `mavenCentral()`).
2. **What the project is named** (`rootProject.name = "OmniChat"`).
3. **Which modules exist** (`include(":app")`). Right now OMNICHAT has one module (`:app`); larger apps can add more modules later.

**Key rule inside it:** `RepositoriesMode.FAIL_ON_PROJECT_REPOS` forces all library servers to be declared in one central place (`settings.gradle.kts`), keeping builds predictable.

---

## 2. `build.gradle.kts` (Root vs. `app/build.gradle.kts`)

Android projects have **two** `build.gradle.kts` files (written in Kotlin DSL—`.kts` stands for *Kotlin Script*):

### A. Root `build.gradle.kts` (`android-app/build.gradle.kts`)
- Lists plugins available to the whole project using `apply false` (`android-application` and `kotlin-compose`).
- `apply false` means: *"Download and prepare these plugins, but let individual modules decide whether to turn them on."*

### B. Module `app/build.gradle.kts` (`android-app/app/build.gradle.kts`)
- Turns on the plugins for `:app` (`alias(libs.plugins.android.application)` and `alias(libs.plugins.kotlin.compose)`).
- **`android { ... }`** configures Android-specific settings:
  - `namespace = "com.omnichat.app"` — The Kotlin package used for generated Android `R` resource classes.
  - `compileSdk { version = release(37) }` — The Android SDK version used to compile our code.
  - `applicationId = "com.omnichat.app"` — The unique identity of OMNICHAT on Android phones and the Google Play Store.
  - `minSdk = 26` — Oldest Android version allowed to install OMNICHAT (Android 8.0 Oreo).
  - `targetSdk = 37` — Android behavior level OMNICHAT is tested against.
  - `versionCode = 1` / `versionName = "0.1.0"` — Internal integer version vs. human-readable version.
  - `compileOptions` — Targets Java 17 bytecode compatibility.
  - `buildFeatures { compose = true }` — Enables Jetpack Compose support.

### C. Companion File: `gradle/libs.versions.toml`
Instead of scattering version numbers everywhere, the **Version Catalog** stores versions in `[versions]`, libraries in `[libraries]`, and plugins in `[plugins]` (AGP `9.5.0`, Kotlin `2.2.10`, Compose BOM `2026.02.01`).

---

## 3. Gradle Dependencies (`dependencies { ... }` in `app/build.gradle.kts`)

Dependencies are pre-built libraries written by Google's Android team so we don't reinvent buttons, themes, or lifecycle handling:

| Dependency | What It Gives OMNICHAT |
| :--- | :--- |
| `implementation(platform(libs.androidx.compose.bom))` | **BOM (*Bill of Materials*)**: guarantees all Compose libraries below use matching, tested versions together. |
| `androidx-core-ktx` | Kotlin-friendly shortcuts for core Android APIs. |
| `androidx-lifecycle-runtime-ktx` | Tracks Activity/screen lifecycle safely with Kotlin. |
| `androidx-activity-compose` | Bridges Android's `ComponentActivity` with Compose's `setContent { ... }`. |
| `androidx-compose-ui` & `ui-graphics` | Core Compose layout, drawing, and color primitives. |
| `androidx-compose-ui-tooling-preview` | Enables the `@Preview` annotation so Android Studio shows live UI previews. |
| `androidx-compose-material3` | Material Design 3 components (`Scaffold`, `Surface`, `Text`, `MaterialTheme`, `lightColorScheme`, `darkColorScheme`). |
| `debugImplementation(libs.androidx.compose.ui.tooling)` | Preview/inspection tools included **only** in debug builds, automatically left out of release builds to keep the final APK small. |

**Configuration keywords:**
- `implementation(...)` — Needed when building and running the app.
- `debugImplementation(...)` — Only included during debug builds.

---

## 4. `AndroidManifest.xml` — The App's Official ID Card

Located at `app/src/main/AndroidManifest.xml`. Before Android even runs a single line of Kotlin code, the operating system reads this XML file.

In OMNICHAT right now, it declares:
- `<application>`:
  - `android:allowBackup="false"` — Prevents Android cloud auto-backup from copying private app data off the device without explicit handling (part of our privacy-first design).
  - `android:label="@string/app_name"` — Tells the launcher to display `"OMNICHAT"` (read from `res/values/strings.xml`).
  - `android:supportsRtl="true"` — Allows right-to-left layout mirroring for languages like Arabic/Hebrew.
  - `android:theme="@style/Theme.OmniChat"` — Points to the base window style in `res/values/themes.xml`.
- `<activity android:name=".MainActivity" android:exported="true">`:
  - `.MainActivity` is shorthand for `com.omnichat.app.MainActivity` (combining `namespace` + `.MainActivity`).
  - `android:exported="true"` is required on Android 12+ for any Activity that external apps (including the phone's Home screen launcher) are allowed to open.
  - `<intent-filter>` with `MAIN` + `LAUNCHER` marks `MainActivity` as the app's home-screen entry point.

Later in Phase 5, we will also declare permissions and `NotificationListenerService` in this file.

---

## 5. `res/` — Android Resources Folder

`app/src/main/res/` stores non-code assets (text, themes, icons, images) separated into typed folders:
- `res/values/strings.xml` — Holds `<string name="app_name">OMNICHAT</string>`. Keeping text here makes translation and updates easy without touching Kotlin code.
- `res/values/themes.xml` — Holds `<style name="Theme.OmniChat" parent="android:Theme.Material.Light.NoActionBar" />`, removing the old XML top bar so Jetpack Compose controls the entire screen.

*(Tip: Android resource filenames inside `res/` must be lowercase letters, numbers, or underscores only.)*

---

## 6. Kotlin Source Folders (`app/src/main/java/...`)

Even though our code is written in **Kotlin**, Android projects traditionally store Kotlin files under `app/src/main/java/` (Gradle compiles `.kt` files from there automatically):

```text
app/src/main/java/
└── com/
    └── omnichat/
        └── app/
            ├── MainActivity.kt
            └── ui/
                └── theme/
                    └── Theme.kt
```

**Why are there nested folders (`com/omnichat/app`)?**  
In Kotlin and Java, folder paths mirror the **`package` declaration** at the top of each file (`package com.omnichat.app` → `com/omnichat/app/`). This keeps code organized cleanly as the app grows into `data/`, `domain/`, `ui/`, and `notifications/` packages later.

---

## 7. `MainActivity.kt` and `ui/theme/Theme.kt`

### `MainActivity.kt`
1. `class MainActivity : ComponentActivity()` — Inherits Android's modern Activity base class with Jetpack Compose support.
2. `override fun onCreate(savedInstanceState: Bundle?)` — Runs when Android creates the screen.
3. `enableEdgeToEdge()` — Allows OMNICHAT to draw cleanly behind system status/navigation bars (using `Scaffold`'s `innerPadding` so text doesn't collide with notches or bars).
4. `setContent { ... }` — Hands control from the Android OS Activity to Jetpack Compose.
5. `OmniChatShellScreen()` — A `@Composable` function describing the UI declaratively (`Scaffold` → `Column` → `Text`).
6. `@Preview` (`OmniChatShellScreenPreview`) — Renders the screen inside Android Studio's preview pane without running on a phone.

### `ui/theme/Theme.kt`
Defines `OmniChatTheme(...)`, which checks `isSystemInDarkTheme()` and `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S` (Android 12+) to pick dynamic wallpaper colors or OMNICHAT's fallback `LightColors` / `DarkColors`.

---

## 8. How All These Files Work Together

When you tap the **OMNICHAT** icon on an Android phone:

```text
1. User taps "OMNICHAT" icon
      │  (Phone launcher reads label from strings.xml via AndroidManifest.xml)
      ▼
2. Android OS checks AndroidManifest.xml
      │  Finds <activity android:name=".MainActivity"> with MAIN + LAUNCHER
      ▼
3. Android OS creates window with Theme.OmniChat (res/values/themes.xml)
      │  and instantiates com.omnichat.app.MainActivity
      ▼
4. MainActivity.onCreate() runs
      │  Calls enableEdgeToEdge() and setContent { ... }
      ▼
5. OmniChatTheme (ui/theme/Theme.kt) supplies Material 3 colors
      │
      ▼
6. OmniChatShellScreen() draws the UI using Material 3 & Compose libraries
   (versions managed by libs.versions.toml + app/build.gradle.kts)
```

---

## 9. Common Beginner Mistakes

1. **Renaming a folder without updating `package ...`** at the top of the `.kt` file (or vice versa) — causes imports and manifest resolution to break.
2. **Putting `applicationId` changes in `AndroidManifest.xml`** — in modern Gradle builds, `applicationId` belongs in `app/build.gradle.kts`.
3. **Forgetting `android:exported="true"` on the launcher `Activity`** — causes installation/build errors on Android 12+.
4. **Adding libraries directly with hardcoded version strings everywhere** instead of adding them cleanly to `gradle/libs.versions.toml`.

---

## 10. Official Documentation

- [App Manifest Overview](https://developer.android.com/guide/topics/manifest/manifest-intro)
- [Configure Your Build (Gradle)](https://developer.android.com/build)
- [App Resources Overview](https://developer.android.com/guide/topics/resources/providing-resources)
- [Jetpack Compose Setup & Basics](https://developer.android.com/develop/ui/compose/mental-model)

---

## 11. Self-Check Questions

1. Which file tells the Android operating system which Kotlin class is the first screen to launch?
2. What is the difference between `android-app/build.gradle.kts` and `android-app/app/build.gradle.kts`?
3. Why is `androidx-compose-ui-tooling` declared with `debugImplementation` instead of `implementation`?
4. If you wanted to change the app icon name shown under the icon on the phone's home screen, which file would you edit?
