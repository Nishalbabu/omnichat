# Learning Journal — Session 01: Development Environment Setup

**Date:** 2026-11-28  
**Milestone:** Inspect PC, configure tools, create workspace, and verify minimal Jetpack Compose build.

---

## 1. What We Inspected on Your PC
- **OS:** Windows 11 Home (64-bit, Build 26300) with ~16 GB RAM.
- **Storage:** `C:\` has ~53.6 GB free; `E:\` has ~1,391.6 GB free (no `D:\` drive exists, so we created the project on `E:\Development\OMNICHAT`).
- **Already Installed:** Android Studio `2026.2.2` (with Kotlin plugin & JBR 25), Android SDK (`android-35`, `android-37.0`, `build-tools 36.0.0`), ADB `37.0.1`, Android Emulator `37.2.12.0`, and AVD `Medium_Phone_API_37.0`.
- **Installed Today:**
  - **Git for Windows `2.56.1`** (official `Git.Git` package)
  - **Eclipse Temurin JDK `21.0.13.1` LTS** (official `EclipseAdoptium.Temurin.21.JDK` package)
- **Configured Today:**
  - User environment variables: `ANDROID_HOME`, `JAVA_HOME`, and User `PATH` entries for JDK 21, `platform-tools` (`adb`), and Git.

---

## 2. Key Concepts Learned

### How the Android Toolchain Works Together
1. **Kotlin** is the programming language we write app code in.
2. **Android Studio** is the IDE (editor + debugger + Compose preview + Device Manager).
3. **JDK (Java Development Kit)** provides the Java Virtual Machine and compiler tools that Gradle and Android build tools run on.
4. **Gradle (via `./gradlew.bat`)** compiles Kotlin, merges Android resources (`strings.xml`, `themes.xml`, `AndroidManifest.xml`), and packages the `.apk`.
5. **Android SDK** supplies the Android platform libraries (`compileSdk`, `targetSdk`) and `adb` / `emulator`.
6. **ADB (Android Debug Bridge)** sends your built `.apk` to a physical phone or emulator and reads logs.

### What Each File in `android-app/` Does
- `settings.gradle.kts` — Tells Gradle where to download libraries (`google()`, `mavenCentral()`) and names the root project (`OmniChat`) with module `:app`.
- `gradle/libs.versions.toml` — The **Version Catalog**: a single central file listing library versions so `build.gradle.kts` stays clean.
- `build.gradle.kts` (root) — Declares Gradle plugins used across the project (`android-application`, `kotlin-compose`).
- `app/build.gradle.kts` — Configures the `:app` module: `applicationId` (`com.omnichat.app`), `minSdk = 26`, `targetSdk = 37`, Compose enabled, and app dependencies.
- `local.properties` — Tells Gradle where your local Android SDK lives (`sdk.dir=...`). Never committed to Git.
- `app/src/main/AndroidManifest.xml` — The app's ID card for Android OS: registers `MainActivity` as the launcher screen (`MAIN` + `LAUNCHER`).
- `app/src/main/java/com/omnichat/app/MainActivity.kt` — The first Kotlin file that runs when you tap the OMNICHAT app icon, hosting our Jetpack Compose screen (`SetupVerificationScreen`).

---

## 3. Common Beginner Mistakes to Avoid
1. **Committing `local.properties` or `build/` folders to Git:** Always use `.gitignore` because paths differ on every PC and build outputs are huge.
2. **Hardcoding API keys or passwords in `MainActivity.kt` or `build.gradle.kts`:** Secrets belong in secure local config or Android Keystore—never in source control.
3. **Mixing up `minSdk` and `targetSdk`:** `minSdk = 26` is the oldest Android version allowed to install OMNICHAT (Android 8.0); `targetSdk = 37` is the Android behavior/API version we design and test against.

---

## 4. Small Exercises & Self-Check Questions
1. If you open OMNICHAT on another computer where the Android SDK is in a different folder, which file updates that path?
2. Which file tells the Android operating system which `Activity` opens when the user taps the app icon?
3. Look at `SetupVerificationScreen` in `MainActivity.kt`: what happens when you tap the button, and which line makes Compose "remember" `tapCount` across screen redraws?
