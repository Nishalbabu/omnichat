# Architecture Decisions

## ADR-001: Workspace Location (`E:\Development\OMNICHAT`)
- **Date:** 2026-11-28
- **Decision:** Place the OMNICHAT workspace at `E:\Development\OMNICHAT` instead of `D:\Development\OMNICHAT` because no `D:\` drive exists and `E:\` has 1,391.6 GB free.

## ADR-002: Keep Existing Android Studio & SDK; Add Git and Temurin JDK 21 LTS
- **Date:** 2026-11-28
- **Decision:** Keep existing Android Studio `2026.2.2` and Android SDK intact; install Git `2.56.1` and Eclipse Temurin JDK `21.0.13.1` LTS for clean CLI Gradle builds.

## ADR-003: Zero-Cost, Official-API-Only, Privacy-First Constraints
- **Date:** 2026-11-28
- **Decision:** Strictly separate `SAMPLE`, `LOCAL_TEST`, `NOTIFICATION`, and future `INTEGRATION` records; never implement scraping, self-bots, AI assistants, or unauthorized APIs.

## ADR-004: KSP `2.3.14` for Room `2.8.5` with AGP `9.5.0` Built-In Kotlin
- **Date:** 2026-11-28
- **Decision:** Use KSP2 (`2.3.14`) instead of KSP `2.2.10-2.0.2`.
- **Reason:** KSP `2.2.10-2.0.2` triggered AGP `9.5.0`'s built-in Kotlin `kotlin.sourceSets` restriction; KSP `2.3.14` supports AGP 9 natively without suppressing safety checks.

## ADR-005: TDLib Integration via `io.github.tdlib-android:0.1.3` + Keystore-Protected Credentials
- **Date:** 2026-11-28
- **Decision:** Integrate Telegram TDLib via Maven Central prebuilt AAR (`io.github.tdlib-android:core:0.1.3` & `ktx:0.1.3`) for initial prototyping on Windows, loading `api_id`/`api_hash` from gitignored `secrets.properties` or Android Keystore-encrypted runtime storage.
- **Reason:** User selected Option B to avoid heavy Windows WSL/Docker/NDK compilation during learning; before public Play Store release, binaries should be evaluated against a self-compiled build from `github.com/tdlib/td`. Live Slack OAuth 2.0 & Web API integration is now implemented under ADR-006.

## ADR-006: Zero-Dependency Slack Web API Client & `SlackJsonCodec` (Milestone 09)
- **Date:** 2026-11-28
- **Decision:** Implement official Slack OAuth 2.0 (`omnichat://slack/oauth` deep link + CSRF `state` check) and Slack Web API (`auth.test`, `conversations.list`, `conversations.history`, `users.list`, `chat.postMessage`) using `java.net.HttpURLConnection` behind an injectable `SlackHttpTransport` interface and a minimal pure-Kotlin RFC-8259 parser (`SlackJsonCodec`).
- **Reason:** Avoids adding external HTTP/reflection libraries (minimal APK footprint, zero R8 reflection rules needed) and avoids Android's unmocked `org.json` stub crashes in pure JVM unit tests. *(Superseded on 2026-11-28 by ADR-008 when focusing exclusively on Telegram.)*

## ADR-007: Unified `OutgoingMessageRouter` & Explicit Room `MIGRATION_1_2` (Milestone 08)
- **Date:** 2026-11-28
- **Decision:** Route all replies through `PlatformMessageTransport` implementations in `OutgoingMessageRouter`, persist explicit `MessageDeliveryStatus` (`NONE`, `LOCAL_ONLY`, `SENDING`, `SENT`, `FAILED`, `READ`) and `errorReason` in Room `version = 2` via `MIGRATION_1_2` (never using destructive fallback).

## ADR-008: Focus Pivot to Pure Telegram (TDLib) Client
- **Date:** 2026-11-28
- **Decision:** Transition **OMNICHAT** into a focused **100% Telegram (TDLib)** client after verifying that Meta strictly prohibits official personal-account APIs for WhatsApp and Instagram. Remove Slack Web API, Android `NotificationListenerService` capture/`RemoteInput`, multi-platform UI filters, and fake multi-platform sample rows; make Telegram sign-in (`TelegramConnectScreen`) the onboarding entry point; and enable TDLib quote replies, `Sent`/`Read` outbox tracking, and Photo/Document attachment uploads via Android system pickers while retaining Room-backed Pin, Archive, Saved Messages, Follow-up Reminders, Unified Search, and Dark/Light themes.
- **Reason:** Aligns the product cleanly around official, unrestricted personal messaging (`TDLib`) without policy-blocked half-integrations or noisy notification workarounds, while preserving `omnichat.db` Room `version = 2` (`MIGRATION_1_2`) compatibility via a one-time legacy row purge (`purgeLegacyNonTelegram`).

## ADR-009: Bounded LRU Media Decoder, Throttled `UpdateFile`, & Room `MIGRATION_2_3`
- **Date:** 2026-11-29
- **Decision:** Implement Telegram media downloading and rendering without heavyweight image/network libraries using `TelegramMediaDecoder` (16 MiB `LruCache` + `inSampleSize` off-thread decoding on `Dispatchers.IO`), throttled `TdApi.UpdateFile` progress emissions (`180 ms` / `>=4%` delta), deduplicated prioritized `TdApi.DownloadFile` calls (`12` avatars, `16` small voice notes, `18` WebP stickers, `20` thumbnails, `32` tap-to-open HD photos/files), `TelegramVoicePlayer` (`MediaPlayer`), Android `FileProvider` document launching, and non-destructive Room `version = 3` (`MIGRATION_2_3`).

## ADR-010: Multi-Page TDLib History Paging & iOS-Inspired Motion Design
- **Date:** 2026-11-29
- **Decision:** Fix truncated TDLib chat histories by iterating `TdApi.GetChatHistory` backward using `oldestMessageId` (`limit = 100`, up to `15` pages / `500` initial messages + `LoadChats` loop up to 100 main chats), deduplicating per-chat initial syncs, retrying empty server chunks, auto-resyncing the active chat on `ConnectionStateReady`, and exposing infinite scroll-to-top + explicit pill backward pagination (`loadOlderChatHistory` / `loadingHistoryChatIds` up to 400 messages/trigger) with Room tie-break ordering (`sortTimestampMillis ASC, LENGTH(id) ASC, id ASC`) and scroll-anchor preservation in `ChatScreen`. Pair with an iOS-inspired obsidian/light UI (`Color.kt`, `Theme.kt`), `Motion.kt` GPU `graphicsLayer` spring press feedback, slide-with-parallax `NavHost` transitions, animated bottom tab badges, grouped chat bubbles with day separators, Jump-to-Bottom pill, and pinch-to-zoom photo dialog.

## ADR-011: Luma Rebrand, Dark-Mode Tinted Icon, & Pure iOS 18 UI Architecture
- **Date:** 2026-11-29
- **Decision:** Rebrand the user-facing app identity from OMNICHAT to **Luma** (`strings.xml`, notifications, Settings, Onboarding, and original obsidian/cyan-blue `ic_launcher` + monochrome adaptive icon + Compose `LumaBrandMark`) while preserving the `com.omnichat.app` `applicationId` and `omnichat.db` Room schema so active Telegram TDLib sessions upgrade seamlessly. Unify all UI under reusable `Ios18Ui.kt` primitives: `Ios18FloatingTabBar`, `Ios18CollapsingHeader`, `Ios18SearchField`, `Ios18SegmentedControl`, `Ios18ActionSheet`, `Ios18AlertDialog`, `IosBubbleShape` curved message tails, and horizontal swipe-to-reply + long-press haptic context menus.

## ADR-012: Room v4 Group Sender Profiles, UX Streamlining, & Luma Customization Studio
- **Date:** 2026-11-29
- **Decision:** Streamline Inbox chrome to match user iOS 18 ergonomics (single search entry with inline past-message search trigger, Material 3 `PullToRefreshBox` swipe-down refresh, single bottom floating Settings tab, clean `"Connecting..."` connection labels without TDLib jargon, and removal of header unread counters). Invert chat reply gesture to left-to-right (`0f..+maxSwipePx`) with start-aligned `IosReplyIcon`, fix instant Jump-to-Bottom (`scrollToItem(messages.size)` accounting for header item `0`), and persist sender attribution (`senderName`, `senderAvatarFileId`, `senderAvatarLocalPath`) in Room `version = 4` (`MIGRATION_3_4`) resolved via `TelegramIntegrationManager.resolveGroupSenderProfiles` strictly for incoming group chat messages (`groupChatIds`). Introduce `LumaCustomization` persisted in `AppPreferences` (`StateFlow` -> `LocalLumaCustomization` + dynamic `OmniChatTheme`) and `CustomizeScreen` with live wallpaper preview, 6 accents, 4 wallpapers, 3 bubble shapes, 3 message text sizes, compact rows, timestamps-in-bubbles toggle, swipe-to-reply toggle, and haptics toggle.

## ADR-013: Startup Unblocking, Room v5 Indexes, Batched TDLib Sync, & 120fps Compose Scrolling
- **Date:** 2026-11-29
- **Decision:** Pre-warm Room/SharedPreferences/Keystore off the main thread in `LumaApplication` (`Dispatchers.IO`), upgrade `OmniChatDatabase` to `version = 5` (`MIGRATION_4_5` SQLite indexes on `conversations` & `messages` + explicit `WRITE_AHEAD_LOGGING`), and consolidate TDLib chat/file updates via `upsertTelegramChatsBatch` and coalesced `onTelegramFilesDownloaded` / `_fileStates` flush windows (`90–160ms`). Move `OmniChatUiState` filtering/sorting and `ChatDisplayRow` grouping/date precomputation off Main via `.flowOn(Dispatchers.Default)` with `@Immutable` UI models and `ThreadLocal` `Calendar`/`SimpleDateFormat` formatters. Replace `Modifier.composed` (`springClickable`) with zero-allocation `ModifierNodeElement` (`SpringScaleElement`/`SpringScaleNode`), isolate `fileStates`/`voicePlaybackState` collection inside `ChatRouteContent`, remove synchronous `File.exists()` disk checks and `.animateItem()` wrappers from scrolling lists, keep `InboxTopBar` fixed-height above `LazyColumn`, cache `DOTTED` wallpaper points via `drawWithCache`, bound bitmap decodes to `limitedParallelism(3)` with 32 MiB LRU cache, deduplicate `syncChatHistory` (`syncedSessionChats`), and add an installable R8-minified `preview` buildType.

## ADR-014: Room `@Upsert` Cascade Integrity, WindowInsets Keyboard Alignment, Unread Sort, System Clock Format, & Header/Refresh Polish
- **Date:** 2026-11-29
- **Decision:** Replace `@Insert(onConflict = OnConflictStrategy.REPLACE)` with Room `@Upsert` across all DAOs (`ConversationDao`, `MessageDao`, etc.) because `REPLACE` triggers `DELETE + INSERT` and invoked `ForeignKey.CASCADE` to wipe cached `messages`/`saved_messages` whenever conversations updated; pair with automatic initial history paging in `syncChatHistory` / `ChatScreen` when `cachedCount < 25` and fix `nearTop`/`showJumpToBottom` `derivedStateOf` closures via `rememberUpdatedState`. Set `android:windowSoftInputMode="adjustResize"` in `AndroidManifest.xml`, clear inner `Scaffold` insets in `ChatScreen`, and unify `MessageComposer` / `TelegramConnectScreen` bottom padding via `WindowInsets.navigationBars.union(WindowInsets.ime)` to eliminate double-stacked keyboard space. Sort active inbox threads by `isPinned DESC, (unreadCount > 0) DESC, sortTimestampMillis DESC`, introduce `LumaTimeFormatter` synced with `DateFormat.is24HourFormat` across `LumaApplication`/`MainActivity`/`OmniChatMappers`, render `"Chats"` and `"Connected"` inline on a single row (`InboxTopBar`), and move pull-to-refresh to a small circular indicator cleanly above `Ios18SearchField` (`Modifier.pullToRefresh`).

## ADR-015: Home Pager Pill Navigation, iOS Background Swipe-Back, & Public `Downloads/Telegram` Downloader
- **Date:** 2026-11-29
- **Decision:** Replace separate bottom-tab NavHost destinations with a single `Routes.HOME` `HorizontalPager` (Chats, Saved, Reminders, Settings) synchronized sub-pixel 1:1 with `Ios18FloatingTabBar`'s capsule thumb (`selectedFraction`) and system Back handling returning non-inbox tabs to Chats first. Scope `MessageBubble`'s swipe-to-reply `pointerInput` strictly to bubble bounds while adding a root `ChatScreen` left-to-right drag gesture (`PointerEventPass.Initial` on `<= 24.dp` left bezel edge + `PointerEventPass.Main` on empty chat background outside bubbles) with sliding edge shadow, dimmed scrim, velocity-aware interactive pop, and suppressed duplicate `NavHost` exit animation. Implement Telegram-style circular download/progress/`CancelDownloadFile` controls in `MessageMediaContent`, `FullScreenPhotoDialog`, and long-press `Ios18ActionSheet`, exporting completed Documents, Videos, and explicitly saved Photos/Audio directly into public `Download/Telegram` via `MediaStore.Downloads` on API 29+ and `Environment.DIRECTORY_DOWNLOADS/Telegram` (`WRITE_EXTERNAL_STORAGE` `maxSdkVersion="28"`) on API 26–28 with deduplicated size matching and persisted exported `fileId` state.

## ADR-016: Direct-to-Device Downloads Tab, Groups & Channels Tab, HD DP Preview, Scroll-Animated Chat Bar, & In-App/System Notifications
- **Date:** 2026-12-03
- **Decision:** Replace the bottom pill `Saved` and `Reminders` tabs (keeping both accessible under `Settings`) with **Groups** (`GroupsChannelsScreen`, `All`/`Unread`/`Groups`/`Channels` filter pills) and **Downloads** (`DownloadsScreen`, inspecting `Downloads/Telegram` via `MediaStore.Downloads`, highlighting large 5MB+ files with Largest/Newest sort, Open, and Delete). After exporting explicit user downloads straight to `Downloads/Telegram`, immediately call `TdApi.DeleteFile(fileId)` and clear `mediaLocalPath` so files are not duplicated inside internal app cache, opening directly from the persisted device `Uri`. Filter unstarted empty chats and `MessageContactRegistered` notices out of synced/visible conversations, remove `Groups`/`Channels` filter chips from the main `Chats` tab by default, animate `ChatTopBar`'s DP left with straight-aligned contact name on chat scroll (navigation icon only, no `"Chats"` label by default), add clickable HD profile photo preview (`ProfileAvatarPreviewDialog` fetching `chat.photo.big` + `GetUserFullInfo`/`GetSupergroupFullInfo`/`GetBasicGroupFullInfo`) with Personal Call/Video/Info and Group/Channel Info + Mute toggles, and introduce `LumaNotificationCenter` (separate `luma_personal_messages`, `luma_group_messages`, `luma_channel_messages` notification channels with `EXTRA_OPEN_CONVERSATION_ID` deep links + synthesized `AudioTrack` WhatsApp-style in-app tones), exposing every layout, header, download, and notification toggle in `SettingsScreen` and `CustomizeScreen`.
