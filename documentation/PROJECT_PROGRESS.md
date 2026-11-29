# Project Progress

## Milestones

| Milestone | Status | Notes |
| :--- | :--- | :--- |
| **Session 01 & Milestone 01–02** | ✅ Completed | Workspace at `E:\Development\OMNICHAT`, Git `2.56.1`, JDK `21.0.13.1`, design system (`Color.kt`, `Theme.kt`). Verified cold launch & Logcat on physical Android 13 phone (`CPH2341`). |
| **Milestone 03: Inbox Development (3.1–3.8)** | ✅ Completed | Reusable `ConversationCard` components, original Canvas platform glyphs, `0`/`1..99`/`99+` unread badges, pin/unpin sorting, filter chips with derived counts, search (`rememberSaveable` + `ImeAction.Search`), and empty states. |
| **Milestone 04: Chat Interface (4.1–4.6)** | ✅ Completed | Navigation Compose `Inbox ↔ Chat`, `ChatTopBar`, incoming/outgoing `MessageBubble`, keyboard-aware `MessageComposer`, local test sending (`LOCAL_TEST`), attachment UI placeholders, responsive tablet widths. |
| **Milestone 05: Room Database & Repository (5.1–5.8)** | ✅ Completed | Room `2.8.5` + KSP `2.3.14` (`ConversationEntity`, `MessageEntity`, `ContactEntity`, `PlatformAccountEntity`, `SavedMessageEntity`, `FollowUpReminderEntity`), DAOs with `Flow`/`suspend`, `OmniChatRepository`, `OmniChatViewModel`. |
| **Milestone 06: Android Notification Engine (6.1–6.8)** | ✅ Completed & Live Verified | `NotificationAccessScreen`, `OmniChatNotificationListenerService`, `SupportedMessagingApps`, `NotificationParser` grouping/deduplication, `NOTIFICATION` storage, in-memory `RemoteInput` quick-reply registry. Verified live on **CPH2341 (Android 13)**: listener connected and captured real Instagram notifications with `remoteReply=true`. |
| **Milestone 07–09 (Pivot): Pure Telegram (TDLib) Client** | ✅ Completed & Unit Tested | Pivoted **OMNICHAT** per user request into a focused **100% Telegram (TDLib)** client. Removed Slack integration, Android Notification Listener capture, multi-platform UI tabs, and fake sample chats. Added Telegram-first login onboarding, quote replies (`InputMessageReplyToMessage`), live TDLib Sent/Read status sync (`UpdateChatReadOutbox` & `ViewMessages`), Photo/Document attachments (`InputMessagePhoto` / `InputMessageDocument` via system picker), and legacy non-Telegram cache cleanup on launch. |
| **Milestone 10: Productivity Features (10.1–10.7)** | ✅ Completed | Unified local search (`UnifiedSearchScreen`), Saved Messages, Follow-up Reminders (`AlarmManager` + local notifications), Archive/Restore, Direct/Groups/Channels Telegram filters, Dark/Light theme toggle, Settings. |
| **Milestone 11: Security, Privacy & Testing** | ✅ Core Completed / ⏳ Device & Legal Review Pending | `KeystoreCryptoManager` (`AES/GCM/NoPadding`), Privacy wipe/clear controls, `PRIVACY_AND_LEGAL_REVIEW.md` (DPDP Act 2023), 22 JVM unit tests passing. Instrumented UI/performance profiling awaits live Android device. |
| **Milestone 12: Release Preparation** | 🔄 Build Ready / ⏳ Signing & Device QA Pending | Original adaptive vector icon (`ic_launcher`), R8 + resource shrinking + `lintVitalRelease` verified (`assembleRelease` passing), `RELEASE_CHECKLIST.md`. Keystore signing & legal sign-off remain pre-release. |

## Verified Build & Test Status
- `.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon`: **PASSED** (`96 actionable tasks`, `0` errors).
- **JVM Unit Tests:** `22` tests run (`InboxFilterTest`: 9, `OutgoingMessageRouterTest`: 5, `TelegramMapperTest`: 5, `OmniChatModelAndMapperTest`: 3) — `0` skipped, `0` failures, `0` errors.
- **Physical Device Launch:** Telegram-only `app-debug.apk` upgrade-installed (`Performing Streamed Install -> Success`) and cold-launched on **CPH2341 (Android 13 / SDK 33)** (`LaunchState: COLD`, `Status: ok`, `TotalTime: 2525 ms`, `PID: 23893`, zero crashes or Room/TDLib errors).
