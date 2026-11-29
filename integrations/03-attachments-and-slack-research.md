# Milestone 08 & 09 Research — Attachments & Slack Web API

**Last Updated:** Milestone 08 (Task 8.3) & Milestone 09 (Tasks 9.5 & 9.7)

## 1. Attachment Upload Capabilities & Honest Gating (Task 8.3)

| Platform / Thread Origin | Official API Mechanism | OMNICHAT Current Support & UI Gate |
|---|---|---|
| **Telegram (TDLib)** | `TdApi.SendMessage` with `TdApi.InputMessagePhoto`, `TdApi.InputMessageDocument`, `TdApi.InputMessageAudio` referencing local `TdApi.InputFileLocal`. | **Text send active.** Attachment upload sheet explicitly states upload support is not enabled in this build (preventing silent failures). |
| **Slack (Web API)** | Official 3-step external upload flow (deprecated `files.upload` replaced since March 2025):<br>1. `POST files.getUploadURLExternal` (`filename`, `length`)<br>2. `POST` file bytes to returned `upload_url`<br>3. `POST files.completeUploadExternal` (`files`, `channel_id`)<br>Requires scope `files:write`. | **Text send active via `chat.postMessage`.** Attachment upload requires the 3-step upload pipeline + file picker URI streaming, so attachment options are gated honestly in chat UI. |
| **Notification Threads (`RemoteInput`)** | Android `RemoteInput` / `Notification.Action` supports **text reply strings only** (`Bundle.putCharSequence`). Binary file/media upload cannot be sent via third-party notification actions. | **Unavailable by OS design.** Attachment triggers clearly disable/explain Android Notification `RemoteInput` text-only limits. |
| **Sample / Local Test Threads** | On-device Room preview only; no external network upload target. | **Preview / Unavailable externally.** Shown honestly in the thread's attachment sheet without pretending a file was uploaded. |

---

## 2. Official Slack Web API & OAuth 2.0 Architecture (Tasks 9.5 & 9.7)

- **Authorization Endpoint:** `https://slack.com/oauth/v2/authorize`
  - Custom app redirect URI registered on Slack App Dashboard: `omnichat://slack/oauth`
  - CSRF protection: random `Base64URL` `state` nonce generated via `SecureRandom` and verified when `MainActivity` receives the OAuth redirect `Intent`.
  - Bot scopes: `channels:read`, `groups:read`, `im:read`, `mpim:read`, `channels:history`, `groups:history`, `im:history`, `mpim:history`, `chat:write`, `users:read`.
- **Token Exchange:** `POST https://slack.com/api/oauth.v2.access` (`client_id`, `client_secret`, `code`, `redirect_uri`).
- **Workspace Token Verification:** `POST https://slack.com/api/auth.test` (validates `xoxb-` / `xoxp-` tokens encrypted at rest using Android Keystore AES-256-GCM).
- **Conversation & Message Endpoints:**
  - `GET https://slack.com/api/conversations.list?types=public_channel,private_channel,im,mpim&exclude_archived=true`
  - `GET https://slack.com/api/conversations.history?channel=...&limit=...`
  - `GET https://slack.com/api/users.list` (best-effort author & DM handle resolution)
  - `POST https://slack.com/api/chat.postMessage` (`{"channel": "...", "text": "..."}`)
- **Rate Limits & Security:**
  - Handles HTTP `429` `Retry-After` headers and Slack `ok: false` error codes (`not_in_channel`, `invalid_auth`, `token_revoked`, `missing_scope`, `ratelimited`).
  - Zero client secrets or workspace tokens are committed to Git; `secrets.properties` is ignored via `.gitignore` and runtime tokens are AES-256-GCM encrypted in Android Keystore.
