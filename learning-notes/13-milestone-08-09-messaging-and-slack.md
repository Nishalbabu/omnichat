# Learning Note 13 — Milestone 08 & 09: Unified Messaging Router, Room Migrations & Slack Web API

**Date:** Milestone 08 & Milestone 09  
**Focus Areas:** Unified Transport Abstraction, Honest Delivery States, Room `MIGRATION_1_2`, Offline Error/Retry, Slack OAuth 2.0 & Web API

---

## 1. Unified Reply Transport Pattern (`OutgoingMessageRouter`)

Before Milestone 08, `OmniChatViewModel.sendMessage` checked `Telegram`, `Notification`, and `Local` with inline `if/else` branches. As Slack joined as a second live integration, adding more branches inside the ViewModel would couple UI orchestration directly to network protocols and Android framework details.

We refactored outbound dispatch around `PlatformMessageTransport` + `OutgoingMessageRouter`:

```text
ChatScreen -> ViewModel -> OutgoingMessageRouter
                               ├── TelegramMessageTransport (TDLib SendMessage)
                               ├── SlackMessageTransport    (Slack chat.postMessage)
                               ├── NotificationQuickReplyTransport (Android RemoteInput)
                               └── LocalPreviewTransport    (On-device Room preview)
```

Each transport implements:
- `supports(target: OutgoingTarget): Boolean`
- `suspend fun send(target: OutgoingTarget, text: String): TransportSendResult`

Benefits:
- **Zero ViewModel protocol branching** — adding future Business/Bot integrations (e.g., WhatsApp Business Cloud) only registers a new `PlatformMessageTransport`.
- **100% JVM unit testability** — `OutgoingMessageStore` abstracts Room persistence, so `OutgoingMessageRouterTest` tests `SENDING -> SENT`, `FAILED -> Retry -> SENT`, and `LOCAL_ONLY` transitions in pure Kotlin coroutines without Android instrumentation.

---

## 2. Honest Delivery Statuses & Room `MIGRATION_1_2`

A core design principle in OMNICHAT is **never fabricating read or remote delivery receipts**.

- **`LOCAL_ONLY`**: Sample / local test conversations — clarifies messages stay on device.
- **`SENDING`**: Optimistic row saved immediately (`out_<convId>_<ts>`) while network/IPC runs.
- **`SENT`**: Confirmed handed off to TDLib `SendMessage`, Slack `chat.postMessage`, or Android `RemoteInput` `PendingIntent`.
- **`FAILED` + `errorReason`**: Persisted cleanly when offline (`ConnectivityManager`), API error (`not_in_channel`, `invalid_auth`, `ratelimited`), or expired `RemoteInput` occurs. Tapping the error chip retries dispatch without losing text.

Upgrading `OmniChatDatabase` from `version = 1` to `version = 2` uses an explicit `Migration(1, 2)`:
```sql
ALTER TABLE messages ADD COLUMN deliveryStatusName TEXT NOT NULL DEFAULT 'NONE';
ALTER TABLE messages ADD COLUMN errorReason TEXT;
```
No `fallbackToDestructiveMigration` is used, preserving existing conversations, bookmarks, reminders, and captured notification logs on user phones.

---

## 3. Slack OAuth 2.0 & Pure-Kotlin Web API Client

- **OAuth 2.0 Authorization Flow:** Opens `https://slack.com/oauth/v2/authorize` with random CSRF `state` nonce generated via `SecureRandom` and custom deep link `omnichat://slack/oauth` (`android:launchMode="singleTop"` in `AndroidManifest.xml`), exchanging `code` at `POST https://slack.com/api/oauth.v2.access`.
- **Workspace OAuth Token Option:** Also allows verifying an installed workspace `xoxb-` / `xoxp-` token via `POST https://slack.com/api/auth.test`, encrypting it at rest with Android Keystore AES-256-GCM (`KeystoreCryptoManager`).
- **Pure-Kotlin JSON Codec (`SlackJsonCodec`):** Parsing Slack JSON in `java.net.HttpURLConnection` avoids heavyweight HTTP/serialization libraries and eliminates Android `org.json` stub crashes in local JVM unit tests.
- **Attachments Research (Task 8.3):** Documented Slack's 3-step `files.getUploadURLExternal` -> upload -> `files.completeUploadExternal` flow and Notification `RemoteInput`'s text-only restriction in `integrations/03-attachments-and-slack-research.md`, gating attachment actions honestly in chat UI.
