# Technology Notes

Reference notes for every tool and library actively used in **OMNICHAT**.

## Build & Toolchain
- **Android Studio (`2026.2.2`)** & **Android Gradle Plugin (`9.5.0`)** on **Gradle (`9.6.0`)**
- **JDK:** Eclipse Temurin `21.0.13.1` LTS
- **Kotlin:** `2.2.10` (built-in AGP 9 Kotlin support) + **KSP `2.3.14`** (Kotlin Symbol Processing for Room)

## Android & Jetpack Libraries (`gradle/libs.versions.toml`)
- **Jetpack Compose (BOM `2026.02.01`) + Material 3:** Declarative UI, `LazyColumn`, `ModalBottomSheet`, `NavigationBar`, `Canvas`
- **Navigation Compose (`2.10.2`):** Route-based navigation across Telegram Onboarding/Connect, Inbox, Chat, Unified Search, Saved Messages, Reminders, Archive, and Settings
- **Lifecycle ViewModel Compose (`2.9.4`):** `AndroidViewModel`, `StateFlow`, `LocalLifecycleOwner`
- **Room (`2.8.5`):** SQLite persistence (`@Entity`, `@Dao`, `@Database` `version = 3` with explicit `MIGRATION_1_2` and `MIGRATION_2_3`, `Flow`, `suspend`)
- **Coroutines (`1.10.1`):** Asynchronous database/service operations off the main UI thread
- **Telegram TDLib (`io.github.tdlib-android:core` & `ktx` `0.1.3`):** Official TDLib native client (`libtdjni.so`) with Kotlin Coroutines/Flow wrapper for real Telegram messaging, reply quotes (`InputMessageReplyToMessage`), read states (`ViewMessages` / `UpdateChatReadOutbox`), photo/document uploads (`InputMessagePhoto` / `InputMessageDocument`), and prioritized `DownloadFile` + throttled `UpdateFile` media streaming
- **Media Optimization & Playback:** Bounded 16 MiB `LruCache` + `BitmapFactory` `inSampleSize` decoding (`TelegramMediaDecoder`), `MediaPlayer` voice playback (`TelegramVoicePlayer`), and `FileProvider` content URI sharing
- **Unified Messaging Layer (`OutgoingMessageRouter`):** `PlatformMessageTransport` abstraction routing Telegram text and attachments with offline failure detection (`ConnectivityManager`) and retry persistence
- **Android SDK Platform Services:** `ActivityResultContracts` (`GetContent` / `OpenDocument`), `AlarmManager`, `ConnectivityManager`, `NotificationCompat`, `AndroidKeyStore` (`AES/GCM/NoPadding`)
- **Testing:** `junit:4.13.2`, `kotlinx-coroutines-test:1.10.1`
