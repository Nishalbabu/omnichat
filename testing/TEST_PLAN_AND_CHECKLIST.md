# OMNICHAT Test Plan & Verification Checklist (Milestone 11)

## 1. Automated JVM Unit Tests (`app/src/test/java/com/omnichat/app/`)
- **Inbox Filtering, Sorting, Pinning & Unread Formatting (`InboxFilterTest.kt`):**
  - `All`, `Unread`, `Personal`, `Groups`, `Work` filters + counts
  - Case-insensitive contact/message/platform search + whitespace trimming + empty match
  - Platform-specific filtering (`Slack`, etc.)
  - `formatUnreadCount` for `<= 0` (`null`), `1..99`, and `> 99` (`"99+"`)
  - Pinned conversations always sorted first by recency
- **Database Seed, Entity Mappers & Policy Capabilities (`OmniChatModelAndMapperTest.kt`):**
  - `ConversationEntity` ↔ `ConversationItem` round-trip fidelity
  - `SampleDatabaseSeed` referential integrity across conversations, messages, contacts, accounts
  - `PlatformCapabilityCatalog` honest capability verification
- **Notification Filtering & Grouping (`NotificationParserTest.kt`):**
  - Official package mapping & unknown package rejection
  - Ongoing, group-summary, self-package, and blank-body rejection
  - `EXTRA_BIG_TEXT` preference & normalized grouping key generation

## 2. Manual Physical-Device Verification Checklist (Milestone 12.6)
Run on a real Android 8.0+ phone via USB debugging (`adb install` or Android Studio Run):
1. **Persistence:** Pin a chat, archive a chat, send a local test message, star a message, schedule a reminder — force-close the app and reopen to verify Room persistence.
2. **Theme & Accessibility:** Toggle Dark/Light theme in Settings; test landscape rotation while typing in search/composer.
3. **Notification Access:** Enable OMNICHAT in Android Notification Settings, receive a test WhatsApp/Telegram message, verify it appears tagged `Notification`, and test `RemoteInput` quick reply if exposed by the app.
4. **Privacy Controls:** Test **Clear Captured Notification Logs**, **Erase All Local Data**, and **Restore Sample Conversations**.
5. **Release Build:** Generate signed release APK via Android Studio (**Build → Generate Signed Bundle / APK**) and verify install/launch on device.


## 3. Instrumentation & Phase 9 QA Suites (Milestone 27)
- **Room Schema Migration (`RoomMigrationInstrumentedTest.kt`):**
  - Seeds v9 schema (`conversations`, `messages`, `saved_messages` with foreign-key constraints), validates `OmniChatDatabase.MIGRATION_9_10` to `10.json`, and checks `SavedMessageDao` Memory 2.0 metadata/pin sorting + `MessageDao.botButtonsJson` persistence.
- **Compose UI Smoke Suite (`LumaUiSmokeInstrumentedTest.kt`):**
  - Verifies `InboxScreen` (Dark theme, Focus Spaces, chat click), `SavedMessagesScreen` (Light theme, collection filter chips, note search, Organize Memory dialog), `UnifiedSearchScreen` (recent query chips + `Media`/`Files`/`Links` category pills), `ReadingModeDialog` (`A+`/`A-` font scaling, word stats, Copy), and `SettingsScreen` (Dark/Light toggle + scrolling to Quiet Hours).
- **Run On Connected Physical Device (`CPH2341` over USB):**
  1. `.\gradlew.bat connectedDebugAndroidTest --console=plain`
  2. `adb install -r app\build\outputs\apk\preview\app-preview.apk`
  3. Walk Inbox, Chat, Composer (`PhotoEditorDialog`, `ReadingModeDialog`), Search, Message Memory 2.0, Contacts/Calls/Stories, and Settings while inspecting `adb logcat`.
