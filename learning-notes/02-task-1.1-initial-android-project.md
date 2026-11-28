# Learning Journal — Task 1.1: Initial Android Project

**Date:** 2026-11-28  
**Milestone:** Create the clean initial Android project (`com.omnichat.app`) with Kotlin, Jetpack Compose, and Material 3.

---

## 1. What We Built
- A clean, single-Activity Android project in `android-app/`:
  - **Package / Application ID:** `com.omnichat.app`
  - **App Name:** `OMNICHAT`
  - **Minimum SDK:** `26` (Android 8.0)
  - **Compile & Target SDK:** `37`
  - **AGP / Gradle / Kotlin:** AGP `9.5.0`, Gradle `9.6.0`, Kotlin `2.2.10` (built into AGP 9.5.0), Compose BOM `2026.02.01`

---

## 2. Important Concepts Explained

### Why Every File Exists
1. **Gradle Configuration (`settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`)**
   - `libs.versions.toml` acts as a single inventory list of library versions.
   - `app/build.gradle.kts` controls how the `:app` module is built (`minSdk`, `targetSdk`, `applicationId`, Compose compiler plugin, and only the minimal core/Compose/Material 3 dependencies).
2. **Android Manifest (`app/src/main/AndroidManifest.xml`)**
   - Tells the Android OS what components exist in the app. Right now it declares one `<activity>` (`MainActivity`) with `MAIN` + `LAUNCHER`, meaning Android shows OMNICHAT in the app drawer and opens `MainActivity` when tapped.
3. **Resources (`res/values/strings.xml`, `res/values/themes.xml`)**
   - `strings.xml` stores human-readable text (`app_name` = `OMNICHAT`) separately from Kotlin code.
   - `themes.xml` configures the system window theme before Compose draws its first frame.
4. **Material 3 Theme (`ui/theme/Theme.kt`)**
   - Defines `OmniChatTheme`, switching automatically between light/dark Material 3 color schemes (and dynamic wallpaper-based colors on Android 12+).
5. **Single Entry Screen (`MainActivity.kt`)**
   - `MainActivity` inherits from `ComponentActivity`, enables edge-to-edge layout, and calls `setContent { OmniChatTheme { ... } }` to render `OmniChatShellScreen`.

---

## 3. Self-Check Questions
1. Why is `com.omnichat.app` written in reverse-domain style, and where is it configured?
2. What happens if we delete the `<intent-filter>` (`MAIN` + `LAUNCHER`) from `MainActivity` in `AndroidManifest.xml`?
3. Why did we put `OmniChatTheme` in its own `ui/theme/Theme.kt` file instead of hardcoding colors on every `Text`?
