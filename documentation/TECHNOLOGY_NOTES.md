# Technology Notes

Reference notes for every tool and library actively used in **OMNICHAT**.

## Build & Toolchain
- **Android Studio (`2026.2.2`)** & **Android Gradle Plugin (`9.5.0`)** on **Gradle (`9.6.0`)**
- **JDK:** Eclipse Temurin `21.0.13.1` LTS
- **Kotlin:** `2.2.10` (built-in AGP 9 Kotlin support) + **KSP `2.3.14`** (Kotlin Symbol Processing for Room)

## Android & Jetpack Libraries (`gradle/libs.versions.toml`)
- **Jetpack Compose (BOM `2026.02.01`) + Material 3:** Declarative UI, `LazyColumn`, `ModalBottomSheet`, `NavigationBar`, `Canvas`
- **Navigation Compose (`2.10.2`):** Route-based navigation across Inbox, Chat, Unified Search, Saved, Reminders, Archive, Notification Access, Capabilities, and Settings
- **Lifecycle ViewModel Compose (`2.9.4`):** `AndroidViewModel`, `StateFlow`, `LocalLifecycleOwner`
- **Room (`2.8.5`):** SQLite persistence (`@Entity`, `@Dao`, `@Database`, `Flow`, `suspend`)
- **Coroutines (`1.10.1`):** Asynchronous database/service operations off the main UI thread
- **Android SDK Platform Services:** `NotificationListenerService`, `RemoteInput`, `AlarmManager`, `NotificationCompat`, `AndroidKeyStore` (`AES/GCM/NoPadding`)
- **Testing:** `junit:4.13.2`, `kotlinx-coroutines-test:1.10.1`
